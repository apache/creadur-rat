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

package org.apache.rat.walker;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.SortedSet;
import java.util.zip.GZIPInputStream;

import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.ArchiveException;
import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipMethod;
import org.apache.commons.compress.compressors.CompressorException;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.io.IOUtils;
import org.apache.rat.api.Document;
import org.apache.rat.api.RatException;
import org.apache.rat.document.ArchiveEntryName;
import org.apache.rat.document.DocumentName;
import org.apache.rat.document.DocumentNameMatcher;
import org.apache.rat.report.RatReport;
import org.apache.rat.utils.DefaultLog;

import static java.lang.String.format;

/**
 * Walks various kinds of archives files.
 */
public class ArchiveWalker extends Walker {

    /**
     * Constructs a walker.
     * @param document the document to process.
     */
    public ArchiveWalker(final Document document) {
        super(document);
    }

    /**
     * Run a report over all files and directories in the archive
     * ignoring any files/directories set to be ignored.
     *
     * @param report the defined RatReport to run on this GZIP walker.
     *
     */
    public void run(final RatReport report) throws RatException {
        for (Document document : getDocuments()) {
            report.report(document);
        }
    }

    /**
     * Creates an input stream from the directory being walked.
     * @return A buffered input stream reading the archive data.
     * @throws RatException if the file cannot be opened.
     */
    private InputStream createInputStream() throws RatException {
        try {
            return new BufferedInputStream(getDocument().inputStream());
        } catch (IOException e) {
            throw RatException.makeRatException(e);
        }
    }

    /**
     * Decompresses an archive compressed with gzip or bzip2, such as a {@code tar.gz} file.
     * @param stream the stream of the file, which must support {@code mark}.
     * @return the decompressed stream, or the {@code stream} argument if the file is not compressed that way.
     * @throws IOException on error.
     */
    private InputStream decompress(final InputStream stream) throws IOException {
        try {
            ArchiveStreamFactory.detect(stream);
            // already an archive, whose first bytes may look like a compression signature
            return stream;
        } catch (ArchiveException e) {
            DefaultLog.getInstance().debug(format("%s may be compressed: %s", getDocument().getName(), e.getMessage()));
        }
        try {
            return switch (CompressorStreamFactory.detect(stream)) {
                // the JDK reader accepts the zero padding that some tools append to a gzip file
                case CompressorStreamFactory.GZIP -> new BufferedInputStream(new GZIPInputStream(stream));
                // unlike gzip, padding or other bytes after the last bzip2 stream are an error, which drops the whole archive
                case CompressorStreamFactory.BZIP2 -> new BufferedInputStream(new BZip2CompressorInputStream(stream, true));
                default -> stream;
            };
        } catch (CompressorException e) {
            // not compressed: leave it to the archive factory to report the file
            DefaultLog.getInstance().debug(format("Unable to decompress %s: %s", getDocument().getName(), e.getMessage()));
            return stream;
        }
    }

    /**
     * Checks for a link in a tar archive. Its content is that of its target, which is another entry or not in the archive.
     * @param entry the entry to check.
     * @return {@code true} if the entry is a symbolic or a hard link.
     */
    private static boolean isLink(final ArchiveEntry entry) {
        return entry instanceof TarArchiveEntry tarEntry && (tarEntry.isSymbolicLink() || tarEntry.isLink());
    }

    /**
     * Creates the document for an archive entry.
     * @param entryName the name of the entry.
     * @param nameMatcher the matcher of the archive.
     * @param content the content of the entry.
     * @return the document for the entry.
     */
    private static Document createDocument(final ArchiveEntryName entryName, final DocumentNameMatcher nameMatcher,
                                           final byte[] content) {
        return new Document(entryName, nameMatcher) {
            @Override
            public InputStream inputStream() {
                return new ByteArrayInputStream(content);
            }

            @Override
            public boolean isDirectory() {
                return false;
            }

            @Override
            public SortedSet<Document> listChildren() {
                return Collections.emptySortedSet();
            }
        };
    }

    /**
     * Retrieves the documents from the archive. A file that is damaged, is not an archive or needs a decompression
     * library that RAT does not ship is logged as a warning and its document type is set to unknown.
     * A link in a tar archive is returned as an ignored document without content.
     * A link whose name is above the root of the archive is logged as a warning and left out.
     * @return A collection of documents that pass the file filter, empty if the content of the archive cannot be read.
     * @throws RatException if the file cannot be opened.
     */
    public Collection<Document> getDocuments() throws RatException {
        List<Document> result = new ArrayList<>();
        try (InputStream raw = createInputStream();
             InputStream stream = decompress(raw);
             ArchiveInputStream<? extends ArchiveEntry> input = new ArchiveStreamFactory().createArchiveInputStream(stream)) {
            ArchiveEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                if (!entry.isDirectory() && input.canReadEntryData(entry)) {
                    final DocumentName innerName;
                    try {
                        innerName = DocumentName.builder().setName(entry.getName()).setBaseName(".").build();
                    } catch (IllegalStateException e) {
                        if (!isLink(entry)) {
                            // the content of a file must not go unchecked
                            throw e;
                        }
                        DefaultLog.getInstance().warn(format("Ignoring link %s in %s: %s", entry.getName(),
                                getDocument().getName(), e.getMessage()));
                        continue;
                    }
                    final DocumentNameMatcher documentNameMatcher = getDocument().getNameMatcher();
                    if (documentNameMatcher.matches(innerName)) {
                        if (entry instanceof ZipArchiveEntry zipEntry && zipEntry.getMethod() == ZipMethod.XZ.getCode()) {
                            // the archive reader claims to support xz, but then fails with a NullPointerException
                            throw new IOException("zip entries compressed with xz are not supported");
                        }
                        ArchiveEntryName entryName = new ArchiveEntryName(getDocument().getName(), entry.getName());
                        if (isLink(entry)) {
                            Document link = createDocument(entryName, documentNameMatcher, new byte[0]);
                            link.getMetaData().setDocumentType(Document.Type.IGNORED);
                            result.add(link);
                        } else {
                            ByteArrayOutputStream baos = new ByteArrayOutputStream();
                            IOUtils.copy(input, baos);
                            result.add(createDocument(entryName, documentNameMatcher, baos.toByteArray()));
                        }
                    }
                }
            }
            // the archive reader may stop early; the checksum of a compressed file is at its end
            IOUtils.consume(stream);
        } catch (IOException e) {
            // a damaged archive is reported, without stopping the walk of the files around it;
            // log the exception with its type, as an EOFException may have no message
            DefaultLog.getInstance().warn(format("Unable to process %s: %s", getDocument().getName(), e));
            getDocument().getMetaData().setDocumentType(Document.Type.UNKNOWN);
            result.clear();
        } catch (NoClassDefFoundError e) {
            // the libraries for some compression methods of zip entries, such as zstd, are optional
            DefaultLog.getInstance().warn(format("Unable to process %s: no library to decompress an entry: %s",
                    getDocument().getName(), e));
            getDocument().getMetaData().setDocumentType(Document.Type.UNKNOWN);
            result.clear();
        }
        return result;
    }
}
