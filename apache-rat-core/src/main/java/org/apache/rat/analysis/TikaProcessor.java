/*
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   http://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 */
package org.apache.rat.analysis;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.UnsupportedCharsetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.rat.api.Document;
import org.apache.rat.document.DocumentName;
import org.apache.rat.document.RatDocumentAnalysisException;
import org.apache.rat.document.guesser.NoteGuesser;
import org.apache.rat.utils.DefaultLog;
import org.apache.tika.Tika;
import org.apache.tika.detect.DefaultEncodingDetector;
import org.apache.tika.detect.EncodingDetector;
import org.apache.tika.detect.EncodingResult;
import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.mime.MediaType;
import org.apache.tika.parser.ParseContext;
import org.codehaus.plexus.util.SelectorUtils;

/**
 * A wrapping around the Tika processor.
 */
public final class TikaProcessor {

    /** The Tika parser. */
    private static final Tika TIKA = new Tika();

    /** The Tika encoding detector. */
    private static final EncodingDetector ENCODING_DETECTOR = new DefaultEncodingDetector();

    /** Due to performance reasons we do not read the whole file for charset detection (RAT-494). */
    private static final int BYTES_FOR_CHARSET_DETECTION = 256;

    /**
     * MediaType to DocumentType map.  The index of the map is the media type pattern major part from the definition list.
     * In the value list each {@code Pair} comprises a {@code char[]} created by converting the media subtype, and
     * the document type for that subtype.
     */
    private static final Map<String, List<Pair<char[], Document.Type>>>  TYPE_MAPPING;

    static {
        TYPE_MAPPING = new HashMap<>();
        try (InputStream in = TikaProcessor.class.getClassLoader().getResourceAsStream("org/apache/rat/analysis/documentTypeMap.txt");
             BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
            String line = reader.readLine();
            while (line != null) {
                line = line.trim();
                if (!line.startsWith("#") && !line.isEmpty()) {
                    String[] parts = line.split("\\s");
                    String[] mediaTypeParts = parts[0].split("/");
                    String mediaType = mediaTypeParts[0];
                    char[] subTypePattern = mediaTypeParts[1].toCharArray();
                    Document.Type type = Document.Type.valueOf(parts[1]);
                    TYPE_MAPPING.compute(mediaType,  (k, v) -> {
                        if (v == null) {
                            v = new ArrayList<>();
                        }
                        v.add(Pair.of(subTypePattern, type));
                        return v;
                    });
                }
                line = reader.readLine();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private TikaProcessor() {
        // do not instantiate
    }

    /**
     * Ensures that the input stream supports {@code mark}.
     * @param stream the stream to test.
     * @return a stream that supports {@code mark}.
     */
    public static InputStream markSupportedInputStream(final InputStream stream) {
        return stream.markSupported() ? stream : new BufferedInputStream(stream);
    }

    /**
     * Process the input document.
     * @param document the Document to process.
     * @return the mediaType as a string.
     * @throws RatDocumentAnalysisException on error.
     */
    public static String process(final Document document) throws RatDocumentAnalysisException {
        try (InputStream stream = markSupportedInputStream(document.inputStream())) {
            Metadata metadata = new Metadata();
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, document.getName().getShortName());
            String result = TIKA.detect(stream, metadata);
            MediaType mediaType = MediaType.parse(result);
            document.getMetaData().setMediaType(mediaType);
            if (!document.isIgnored()) {
                document.getMetaData()
                        .setDocumentType(fromMediaType(mediaType));
            }
            if (Document.Type.STANDARD == document.getMetaData().getDocumentType()) {
                try {
                    document.getMetaData().setCharset(detectCharset(stream, document.getName()));
                    if (NoteGuesser.isNote(document)) {
                        document.getMetaData().setDocumentType(Document.Type.NOTICE);
                    }
                } catch (UnsupportedCharsetException e) {
                    document.getMetaData().setDocumentType(Document.Type.UNKNOWN);
                }
            }
            return result;
        } catch (IOException e) {
            throw new RatDocumentAnalysisException(e);
        }
    }

    /**
     * Determine the character set for the input stream. Input stream must implement {@code mark}.
     * @param stream the stream to check.
     * @param documentName the name of the document being processed.
     * @return the detected character set or {@code null} if not detectable.
     * @throws IOException on IO error.
     * @throws UnsupportedCharsetException on unsupported charset.
     */
    static Charset detectCharset(final InputStream stream, final DocumentName documentName) throws IOException, UnsupportedCharsetException {
        stream.mark(BYTES_FOR_CHARSET_DETECTION);
        try {
            byte[] sample = stream.readNBytes(BYTES_FOR_CHARSET_DETECTION);
            if (sample.length == 0) {
              DefaultLog.getInstance().debug(String.format("No contents in file '%s'", documentName));
              return null;
            }

            Metadata metadata = new Metadata();
            ParseContext parseContext = new ParseContext();

            try (TikaInputStream tis = TikaInputStream.get(sample, metadata)) {
                List<EncodingResult> results = ENCODING_DETECTOR.detect(tis, metadata, parseContext);

                if (results.isEmpty()) {
                    DefaultLog.getInstance().warn(String.format("No encoding found for file '%s'", documentName));
                    return null;
                }

                return results.get(0).getCharset();
            }
        } finally {
          stream.reset();
        }
    }

    /**
     * We have already matches the major media type so just check the subtype.
     * @param patterns the list of patterns to check./
     * @param mediaType the media type.
     * @return the Document.Type or {@ocde null} if not found.
     */
    private static Document.Type processPatterns(final List<Pair<char[], Document.Type>> patterns, final MediaType mediaType) {
        final char[] mediaSubType = mediaType.getSubtype().toCharArray();
        if (patterns != null) {
            for (Pair<char[], Document.Type> pair : patterns) {
                if (SelectorUtils.match(pair.getLeft(), mediaSubType, false)) {
                    return pair.getRight();
                }
            }
        }
        return null;
    }

    // Visible for testing
    /**
     * Determines if the explicit media type is in the map.
     * @param mediaType the media type to check
     * @return {@code true} if the media type is explicitly set in the map.
     */
    static boolean hasMap(final String mediaType) {
        String[] parts = mediaType.split("/");
        List<Pair<char[], Document.Type>> lst = TYPE_MAPPING.get(parts[0]);
        if (lst != null) {
            char[] subMediaType = parts[1].toCharArray();
            for (Pair<char[], Document.Type> pair : lst) {
                if (Arrays.equals(pair.getLeft(), subMediaType)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Visible for testing
    /**
     * Gets a list of all explicitly mapped media types.
     * @return The list of explicitly mapped media types.
     */
    static List<String> getRegisteredMediaTypes() {
        List<String> result = new ArrayList<>();

        for (Map.Entry<String, List<Pair<char[], Document.Type>>> entry : TYPE_MAPPING.entrySet()) {
            if (!entry.getKey().equals("*")) {
                entry.getValue().stream().map(Pair::getKey)
                        .map(c -> entry.getKey() + "/" + new String(c))
                        .forEach(result::add);
            }
        }
        return result;
    }

    /**
     * Gets the Document.Type based on the MediaType.
     * @param mediaType the media type to check.
     * @return the document type, or an empty Optional if no mapping or rule applies.
     */
    public static Document.Type fromMediaType(final MediaType mediaType) {
        return Objects.requireNonNullElseGet(processPatterns(TYPE_MAPPING.get(mediaType.getType()), mediaType),
                () -> Objects.requireNonNullElse(processPatterns(TYPE_MAPPING.get("*"), mediaType), Document.Type.BINARY));
    }
}
