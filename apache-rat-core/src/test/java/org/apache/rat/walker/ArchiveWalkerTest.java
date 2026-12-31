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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;
import org.apache.commons.compress.archivers.zip.ZipMethod;
import org.apache.commons.compress.compressors.CompressorException;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.rat.analysis.TikaProcessor;
import org.apache.rat.api.Document;
import org.apache.rat.api.RatException;
import org.apache.rat.document.DocumentName;
import org.apache.rat.document.DocumentNameMatcher;
import org.apache.rat.document.FileDocument;
import org.apache.rat.testhelpers.TestingLog;
import org.apache.rat.utils.DefaultLog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArchiveWalkerTest {

    @TempDir
    private Path directory;

    private TestingLog log;

    @BeforeEach
    void captureLog() {
        log = new TestingLog();
        DefaultLog.setInstance(log);
    }

    @AfterEach
    void restoreLog() {
        DefaultLog.setInstance(null);
    }

    private static void writeTar(final OutputStream out) throws IOException {
        byte[] content = "class A {}".getBytes(StandardCharsets.UTF_8);
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(out)) {
            TarArchiveEntry entry = new TarArchiveEntry("dir/A.java");
            entry.setSize(content.length);
            tar.putArchiveEntry(entry);
            tar.write(content);
            tar.closeArchiveEntry();
        }
    }

    private Path compressedTar(final String compression) throws IOException, CompressorException {
        Path file = directory.resolve("test.tar." + compression);
        try (OutputStream out = new CompressorStreamFactory().createCompressorOutputStream(compression,
                Files.newOutputStream(file))) {
            writeTar(out);
        }
        return file;
    }

    private ArchiveWalker walker(final Path file) {
        return new ArchiveWalker(new FileDocument(file.toFile(), DocumentNameMatcher.MATCHES_ALL));
    }

    private void assertReportsNothingButAWarning(final Path file) throws RatException {
        ArchiveWalker underTest = walker(file);

        assertThat(underTest.getDocuments()).isEmpty();
        assertThat(underTest.getDocument().getMetaData().getDocumentType()).isEqualTo(Document.Type.UNKNOWN);
        assertThat(log.getCaptured()).contains("WARN: Unable to process").contains(file.getFileName().toString())
                .doesNotContain(": null");
    }

    @Test
    void failsForFileThatCannotBeOpened() {
        ArchiveWalker underTest = walker(directory.resolve("missing.zip"));

        assertThatThrownBy(underTest::getDocuments).isInstanceOf(RatException.class)
                .hasCauseInstanceOf(NoSuchFileException.class);
        assertThat(log.isEmpty()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {CompressorStreamFactory.GZIP, CompressorStreamFactory.BZIP2})
    void readsEntriesOfCompressedTar(final String compression) throws IOException, CompressorException, RatException {
        Path file = compressedTar(compression);

        assertThat(walker(file).getDocuments()).extracting((Document d) -> d.getName().getShortName())
                .containsExactly("A.java");
    }

    @ParameterizedTest
    @ValueSource(strings = {CompressorStreamFactory.GZIP, CompressorStreamFactory.BZIP2})
    void skipsCompressedFileThatIsNotAnArchive(final String compression)
            throws IOException, CompressorException, RatException {
        Path file = directory.resolve("test.txt." + compression);
        try (OutputStream out = new CompressorStreamFactory().createCompressorOutputStream(compression,
                Files.newOutputStream(file))) {
            out.write("just text".getBytes(StandardCharsets.UTF_8));
        }

        assertReportsNothingButAWarning(file);
    }

    @ParameterizedTest
    @ValueSource(strings = {CompressorStreamFactory.GZIP, CompressorStreamFactory.BZIP2})
    void reportsNothingForTruncatedCompressedTar(final String compression)
            throws IOException, CompressorException, RatException {
        Path file = compressedTar(compression);
        byte[] bytes = Files.readAllBytes(file);
        Files.write(file, Arrays.copyOf(bytes, bytes.length / 2));

        assertReportsNothingButAWarning(file);
    }

    @Test
    void readsGzipWithZeroPadding() throws IOException, CompressorException, RatException {
        Path file = compressedTar(CompressorStreamFactory.GZIP);
        Files.write(file, new byte[1024], StandardOpenOption.APPEND);

        assertThat(walker(file).getDocuments()).hasSize(1);
    }

    @Test
    void readsEntriesOfGnuTar_RAT622() throws IOException, RatException {
        Collection<Document> documents = walker(Path.of("src/test/resources/tikaFiles/archive/gnu.tar")).getDocuments();

        assertThat(documents).extracting((Document d) -> d.getName().getShortName()).containsExactly("readme.txt");
        try (InputStream content = documents.iterator().next().inputStream()) {
            assertThat(content).hasContent("SPDX-License-Identifier: Apache-2.0");
        }
    }

    @Test
    void readsPlainTarThatStartsLikeACompressedFile() throws IOException, RatException {
        Path file = directory.resolve("test.tar");
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(Files.newOutputStream(file))) {
            tar.putArchiveEntry(new TarArchiveEntry("BZh9.java"));
            tar.closeArchiveEntry();
        }

        assertThat(walker(file).getDocuments()).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(bytes = {TarConstants.LF_SYMLINK, TarConstants.LF_LINK})
    void reportsLinksInTarAsIgnored_RAT633(final byte linkFlag) throws IOException, RatException {
        Path file = directory.resolve("test.tar");
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(Files.newOutputStream(file))) {
            tar.putArchiveEntry(new TarArchiveEntry("A.java"));
            tar.closeArchiveEntry();
            TarArchiveEntry link = new TarArchiveEntry("link.java", linkFlag);
            link.setLinkName("A.java");
            tar.putArchiveEntry(link);
            tar.closeArchiveEntry();
        }

        Collection<Document> documents = walker(file).getDocuments();

        assertThat(documents).extracting((Document d) -> d.getName().getShortName())
                .containsExactly("A.java", "link.java");
        assertThat(documents).filteredOn(Document::isIgnored).singleElement().satisfies(link -> {
            assertThat(link.getName().getShortName()).isEqualTo("link.java");
            assertThat(link.inputStream()).isEmpty();
            // the analysis must not turn the link into a file that needs a license
            TikaProcessor.process(link);
            assertThat(link.isIgnored()).isTrue();
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"../link.java", "dir/../../link.java", "dir/.."})
    void skipsLinkAboveRootOfTar_RAT633(final String linkName) throws IOException, RatException {
        Path file = directory.resolve("test.tar");
        try (TarArchiveOutputStream tar = new TarArchiveOutputStream(Files.newOutputStream(file))) {
            TarArchiveEntry link = new TarArchiveEntry(linkName, TarConstants.LF_SYMLINK);
            link.setLinkName("A.java");
            tar.putArchiveEntry(link);
            tar.closeArchiveEntry();
            tar.putArchiveEntry(new TarArchiveEntry("A.java"));
            tar.closeArchiveEntry();
        }

        assertThat(walker(file).getDocuments()).extracting(d -> d.getName().getShortName()).containsExactly("A.java");
        assertThat(log.getCaptured()).contains("WARN: Ignoring link " + linkName + " in ");
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 5, 12})
    void reportsNothingForDamagedGzipHeader(final int length) throws IOException, CompressorException, RatException {
        Path file = compressedTar(CompressorStreamFactory.GZIP);
        Files.write(file, Arrays.copyOf(Files.readAllBytes(file), length));

        assertReportsNothingButAWarning(file);
    }

    @Test
    void reportsNothingForGzipWithWrongChecksum() throws IOException, CompressorException, RatException {
        Path file = compressedTar(CompressorStreamFactory.GZIP);
        byte[] bytes = Files.readAllBytes(file);
        // the last eight bytes are the CRC-32 and the length of the content
        bytes[bytes.length - 8]++;
        Files.write(file, bytes);

        assertReportsNothingButAWarning(file);
    }

    @Test
    void reportsNothingForTruncatedZip() throws IOException, RatException {
        Path file = directory.resolve("test.zip");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("A.java"));
            zip.write("class A {}".repeat(100).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        Files.write(file, Arrays.copyOf(Files.readAllBytes(file), 40));

        assertReportsNothingButAWarning(file);
    }

    @ParameterizedTest
    @CsvSource({"app.war, web.xml", "app.ear, application.xml", "app.tpk, tizen-manifest.xml"})
    void readsEntriesOfZipBasedArchive_RAT628(final String fileName, final String descriptor) throws IOException, RatException {
        Path file = Path.of("src/test/resources/tikaFiles/archive", fileName);

        Map<String, String> contents = new HashMap<>();
        for (Document document : walker(file).getDocuments()) {
            try (InputStream content = document.inputStream()) {
                contents.put(document.getName().getShortName(), new String(content.readAllBytes(), StandardCharsets.UTF_8));
            }
        }

        assertThat(contents).containsKey(descriptor);
        assertThat(contents.get(descriptor)).startsWith("<?xml").contains("SPDX-License-Identifier: Apache-2.0");
    }

    @ParameterizedTest
    @EnumSource(value = ZipMethod.class, names = {"ZSTD", "XZ"})
    void reportsNothingForZipWithUnsupportedCompression(final ZipMethod method) throws IOException, RatException {
        assertReportsNothingButAWarning(createZip(ZipMethod.STORED, method));
    }

    @Test
    void checksOtherEntriesWhenEntryWithUnsupportedCompressionIsExcluded() throws IOException, RatException {
        Path file = createZip(ZipMethod.XZ, ZipMethod.STORED);

        DocumentNameMatcher matcher = new DocumentNameMatcher("no xz",
                (DocumentName name) -> !name.getName().endsWith("XZ.java"));
        ArchiveWalker underTest = new ArchiveWalker(new FileDocument(file.toFile(), matcher));

        assertThat(underTest.getDocuments()).extracting((Document d) -> d.getName().getShortName())
                .containsExactly("STORED.java");
    }

    /**
     * Creates a zip file with one entry for each compression method.
     */
    private Path createZip(final ZipMethod... methods) throws IOException {
        Path file = directory.resolve("test.zip");
        try (ZipArchiveOutputStream zip = new ZipArchiveOutputStream(file)) {
            for (ZipMethod entryMethod : methods) {
                // the content is not compressed, as the tests never read an entry that has to be decompressed
                byte[] content = "class A {}".getBytes(StandardCharsets.UTF_8);
                ZipArchiveEntry entry = new ZipArchiveEntry(entryMethod + ".java");
                entry.setMethod(entryMethod.getCode());
                entry.setSize(content.length);
                entry.setCompressedSize(content.length);
                entry.setCrc(0);
                zip.addRawArchiveEntry(entry, new ByteArrayInputStream(content));
            }
        }

        return file;
    }
}
