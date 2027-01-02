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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.io.StringWriter;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.apache.rat.Defaults;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.api.Document;
import org.apache.rat.document.DocumentNameMatcher;
import org.apache.rat.document.DocumentAnalyser;
import org.apache.rat.document.DocumentName;
import org.apache.rat.document.FileDocument;
import org.apache.rat.document.RatDocumentAnalysisException;
import org.apache.rat.report.xml.XmlReportFactory;
import org.apache.rat.report.xml.writer.XmlWriter;
import org.apache.rat.test.utils.Resources;
import org.apache.rat.testhelpers.TestingDocument;
import org.apache.rat.testhelpers.TestingDocumentAnalyser;
import org.assertj.core.util.Files;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * A collection of tests for the AnalyserFactory.
 */
public class AnalyserFactoryTest {

    /**
     * The document name for the base directory.
     */
    private final DocumentName basedir;

    /**
     * The analyzer created by the factory.
     */
    private DocumentAnalyser analyser;

    /**
     * Constructor.
     */
    AnalyserFactoryTest() {
        basedir = DocumentName.builder(new File(Files.currentFolder(), Resources.SRC_TEST_RESOURCES)).build();
    }

    @BeforeEach
    public void setUp() {
        ReportConfiguration config = new ReportConfiguration();
        config.addLicense(UnknownLicense.INSTANCE);
        analyser = AnalyserFactory.createConfiguredAnalyser(config);
    }

    @Test
    public void standardTypeAnalyser() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/Text.txt"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.STANDARD);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("text/plain");
        assertThat(document.getMetaData().licenses().count()).isEqualTo(1);
        document.getMetaData().licenses().forEach(lic -> assertThat(lic).isEqualTo(UnknownLicense.INSTANCE));
    }

    @Test
    public void noteTypeAnalyser() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/LICENSE"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.NOTICE);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("text/plain");
    }

    @Test
    public void binaryTypeAnalyser() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/Image.png"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.BINARY);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("image/png");
    }

    @ParameterizedTest
    @CsvSource({
            "Apache-2.0, AL2.0, true",
            "AGPL-3.0-only, AGPL-3.0, false",
            "CDDL-1.0, CDDL1, false",
            "GPL-3.0-only, GPL3, false",
            "LGPL-2.1-or-later, LGPL-2.1, false",
            "LicenseRef-Proprietary, ?????, false",
            "'', ?????, false"
    })
    void rustSourceLicenses(String spdx, String licenseId, boolean approved, @TempDir Path directory) throws Exception {
        Path source = directory.resolve("main.rs");
        String header = spdx.isEmpty() ? "" : "// SPDX-License-Identifier: " + spdx + "\n";
        java.nio.file.Files.writeString(source, header + "fn main() {}\n");
        ReportConfiguration config = new ReportConfiguration();
        config.setFrom(Defaults.builder().build());
        Document document = new FileDocument(source.toFile(), DocumentNameMatcher.MATCHES_ALL);

        AnalyserFactory.createConfiguredAnalyser(config).analyse(document);

        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.STANDARD);
        assertThat(document.getMetaData().licenses()).singleElement().satisfies(license -> {
            assertThat(license.getId()).isEqualTo(licenseId);
            assertThat(document.getMetaData().isApproved(license)).isEqualTo(approved);
        });
    }

    @Test
    void rlsServicesXmlIsScanned(@TempDir Path directory) throws Exception {
        Path source = directory.resolve("services.rs");
        java.nio.file.Files.writeString(source, "<?xml version=\"1.0\"?>\n"
                + "<rls-services xmlns=\"urn:ietf:params:xml:ns:rls-services\"/>\n");
        Document document = new FileDocument(source.toFile(), DocumentNameMatcher.MATCHES_ALL);

        analyser.analyse(document);

        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.STANDARD);
        assertThat(document.getMetaData().licenses()).containsExactly(UnknownLicense.INSTANCE);
    }

    @Test
    void binaryWithRustExtensionIsNotScanned(@TempDir Path directory) throws Exception {
        Path source = directory.resolve("image.rs");
        java.nio.file.Files.copy(Resources.getResourceFile("/binaries/Image-png.not").toPath(), source);
        Document document = new FileDocument(source.toFile(), DocumentNameMatcher.MATCHES_ALL);

        analyser.analyse(document);

        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.BINARY);
        assertThat(document.getMetaData().licenses()).isEmpty();
    }

    @Test
    public void archiveTypeAnalyserTest() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/dummy.jar"), DocumentNameMatcher.MATCHES_ALL);
        Defaults defaults = Defaults.builder().build();
        ReportConfiguration config = new ReportConfiguration();
        config.setFrom(defaults);
        analyser = AnalyserFactory.createConfiguredAnalyser(config);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.ARCHIVE);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("application/java-archive");
    }

    private static Stream<Arguments> archiveProcessingTestData() {
        List<Arguments> lst = new ArrayList<>();
        lst.add(Arguments.of(ReportConfiguration.Processing.NOTIFICATION, 0));
        lst.add(Arguments.of(ReportConfiguration.Processing.PRESENCE, 1));
        lst.add(Arguments.of(ReportConfiguration.Processing.ABSENCE, 2));
        return lst.stream();
    }

    @ParameterizedTest
    @MethodSource("archiveProcessingTestData")
    public void archiveProcessingTest(ReportConfiguration.Processing archiveProcessing, int expectedLicenseCount) throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/dummy.jar"), DocumentNameMatcher.MATCHES_ALL);
        Defaults defaults = Defaults.builder().build();
        ReportConfiguration config = new ReportConfiguration();
        config.setFrom(defaults);
        config.setArchiveProcessing(archiveProcessing);
        document.getMetaData().setApprovalPredicate(config.getLicenseSetFactory().getApprovedLicensePredicate());
        analyser = AnalyserFactory.createConfiguredAnalyser(config);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.ARCHIVE);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("application/java-archive");
        assertThat(document.getMetaData().licenses().count()).as(archiveProcessing.desc() + " count").isEqualTo(expectedLicenseCount);
    }

    @Test
    public void missingFileTest() throws URISyntaxException {
        final Document document = new FileDocument(basedir,
                new File(Resources.getExampleResource("exampleData"), "not_a_real_file"), DocumentNameMatcher.MATCHES_ALL);
        Defaults defaults = Defaults.builder().build();
        ReportConfiguration config = new ReportConfiguration();
        config.setFrom(defaults);
        analyser = AnalyserFactory.createConfiguredAnalyser(config);
        assertThatThrownBy(() -> analyser.analyse(document)).isInstanceOf(RatDocumentAnalysisException.class);
    }

    @Test
    public void archiveTypeAnalyser() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/dummy.jar"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.ARCHIVE);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("application/java-archive");
    }

    @Test
    public void RAT211_bmp_Test() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getResourceFile("/jira/RAT211/side_left.bmp"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.BINARY);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("image/bmp");
    }

    @Test
    public void RAT211_dia_Test() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getResourceFile("/jira/RAT211/leader-election-message-arrives.dia"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().getDocumentType()).isEqualTo(Document.Type.ARCHIVE);
        assertThat(document.getMetaData().getMediaType().toString()).isEqualTo("application/gzip");
    }

    private String buildReport(final Document document) throws Exception {
        StringWriter out = new StringWriter();
        try (XmlWriter writer = new XmlWriter(out)) {
            XmlReportFactory.simple(writer).report(document);
        }
        return out.toString();
    }

    @Test
    public void RAT147_unix_Test() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getResourceFile("/jira/RAT147/unix-newlines.txt.bin"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        String result = buildReport(document);
        assertThat(result).containsPattern("<resource name='/jira/RAT147/unix-newlines.txt.bin' type='STANDARD'");
    }

    @Test
    public void RAT147_windows_Test() throws Exception {
        final Document document = new FileDocument(basedir,
                Resources.getResourceFile("/jira/RAT147/windows-newlines.txt.bin"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        String result = buildReport(document);
        assertThat(result).containsPattern("<resource name='/jira/RAT147/windows-newlines.txt.bin' type='STANDARD'");
    }

    @Test
    public void standardNotificationTest() throws Exception {
        Defaults defaults = Defaults.builder().build();
        ReportConfiguration config = new ReportConfiguration();
        config.setFrom(defaults);
        config.setStandardProcessing(ReportConfiguration.Processing.NOTIFICATION);
        analyser = AnalyserFactory.createConfiguredAnalyser(config);

        Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/Text.txt"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().detectedLicense()).isFalse();

        document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/sub/Empty.txt"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().detectedLicense()).isFalse();
    }

    @Test
    public void standardAbsenceTest() throws Exception {
        Defaults defaults = Defaults.builder().build();
        ReportConfiguration config = new ReportConfiguration();
        config.setFrom(defaults);
        config.setStandardProcessing(ReportConfiguration.Processing.ABSENCE);
        analyser = AnalyserFactory.createConfiguredAnalyser(config);

        Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/Text.txt"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().detectedLicense()).isTrue();

        document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/sub/Empty.txt"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().detectedLicense()).isTrue();
    }

    @Test
    public void standardPresenceTest() throws Exception {
        Defaults defaults = Defaults.builder().build();
        ReportConfiguration config = new ReportConfiguration();
        config.setFrom(defaults);
        config.setStandardProcessing(ReportConfiguration.Processing.PRESENCE);
        analyser = AnalyserFactory.createConfiguredAnalyser(config);

        Document document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/Text.txt"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().detectedLicense()).isTrue();

        document = new FileDocument(basedir,
                Resources.getExampleResource("exampleData/sub/Empty.txt"), DocumentNameMatcher.MATCHES_ALL);
        analyser.analyse(document);
        assertThat(document.getMetaData().detectedLicense()).isFalse();
    }

    @Test
    public void testMultiplexer() throws Exception {
        TestingDocumentAnalyser[] analysers = {
                new TestingDocumentAnalyser(),
                new TestingDocumentAnalyser(),
                new TestingDocumentAnalyser()
        };
        DocumentAnalyser multiplexer = AnalyserFactory.createMultiplexer(analysers);
        TestingDocument document = new TestingDocument();

        multiplexer.analyse(document);
        for (int i = 0; i < analysers.length; i++) {
            assertThat(analysers[i].matches.size()).as("Matcher " + i).isEqualTo(1);
            assertThat(analysers[i].matches.get(0)).as("Matcher " + i).isEqualTo(document);
        }
    }
}
