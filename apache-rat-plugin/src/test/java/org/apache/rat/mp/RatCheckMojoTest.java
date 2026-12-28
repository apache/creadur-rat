/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.rat.mp;

import static java.lang.String.format;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.apache.rat.mp.RatTestHelpers.ensureRatReportIsCorrect;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Fail.fail;

import java.io.File;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.inject.Inject;
import javax.xml.xpath.XPath;
import org.apache.commons.io.FileUtils;
import org.apache.commons.xml.secure.SecureXPathFactory;
import org.apache.maven.api.plugin.testing.Basedir;
import org.apache.maven.api.plugin.testing.InjectMojo;
import org.apache.maven.api.plugin.testing.MojoParameter;
import org.apache.maven.api.plugin.testing.MojoTest;
import org.apache.maven.model.Model;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.project.MavenProject;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.ReportConfigurationTest;
import org.apache.rat.ReporterTestUtils;
import org.apache.rat.api.Document;
import org.apache.rat.commandline.Arg;
import org.apache.rat.config.exclusion.fileprocessors.GitIgnoreBuilder;
import org.apache.rat.license.ILicenseFamily;
import org.apache.rat.license.LicenseSetFactory;
import org.apache.rat.license.LicenseSetFactory.LicenseFilter;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.testhelpers.TextUtils;
import org.apache.rat.testhelpers.XmlUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Test case for the {@link RatCheckMojo} and {@link RatReportMojo}.
 */
@MojoTest
public class RatCheckMojoTest {

    private final static XPath xPath = SecureXPathFactory.newInstance().newXPath();

    /** The project the harness injects into the mojo; its basedir is the {@link Basedir} of the test. */
    @Inject
    private MavenProject project;

    @TempDir
    private Path tempDir;

    @BeforeEach
    void prepareProject() throws IOException {
        Arg.reset();
        // the harness creates the project without an original model, which Maven always provides
        project.setOriginalModel(new Model());
        // written by it3 and kept in target/test-classes until the next clean, where a rerun would count it
        Files.deleteIfExists(project.getBasedir().toPath().resolve("src.apt.new"));
    }

    /**
     * Sets the output file of the mojo.
     *
     * @param mojo the mojo under test.
     * @return the empty output file.
     * @throws IOException if the file cannot be created.
     */
    private File createRatTxtFile(RatCheckMojo mojo) throws IOException {
        final File ratTxtFile = new File(project.getBuild().getDirectory(), "rat.txt");
        FileUtils.write(ratTxtFile, "", UTF_8);
        mojo.setOutputFile(ratTxtFile.getAbsolutePath());
        return ratTxtFile;
    }

    /**
     * Runs a check, which should expose no problems.
     *
     * @throws Exception The test failed.
     */
    @Test
    @Basedir("/unit/it1")
    @InjectMojo(goal = "check")
    void it1(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);

        ReportConfiguration config = mojo.getConfiguration();
        ReportConfigurationTest.validateDefault(config);

        mojo.execute();
        Map<ClaimStatistic.Counter, String> data = new HashMap<>();
        data.put(ClaimStatistic.Counter.ARCHIVES, "0");
        data.put(ClaimStatistic.Counter.APPROVED, "1");
        data.put(ClaimStatistic.Counter.BINARIES, "0");
        data.put(ClaimStatistic.Counter.DOCUMENT_TYPES, "2");
        data.put(ClaimStatistic.Counter.IGNORED, "2");
        data.put(ClaimStatistic.Counter.LICENSE_CATEGORIES, "1");
        data.put(ClaimStatistic.Counter.LICENSE_NAMES, "1");
        data.put(ClaimStatistic.Counter.NOTICES, "0");
        data.put(ClaimStatistic.Counter.STANDARDS, "1");
        data.put(ClaimStatistic.Counter.UNAPPROVED, "0");
        data.put(ClaimStatistic.Counter.UNKNOWN, "0");

        org.w3c.dom.Document document = XmlUtils.toDom(Files.newInputStream(ratTxtFile.toPath()));
        XPath xPath = SecureXPathFactory.newInstance().newXPath();

        for (ClaimStatistic.Counter counter : ClaimStatistic.Counter.values()) {
            String xpath = String.format("/rat-report/statistics/statistic[@name='%s']", counter.displayName());
            Map<String, String> map = mapOf("approval", "true", "count", data.get(counter),
                    "description", counter.getDescription());
            XmlUtils.assertAttributes(document, xPath, xpath, map);
        }

        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/.bzrignore']",
                mapOf("mediaType", "application/octet-stream", "type", "IGNORED"));

        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/pom.xml']",
                mapOf("mediaType", "application/xml", "type", "STANDARD", "encoding", "windows-1252"));
    }

    private static Map<String, String> mapOf(String... parts) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < parts.length; i += 2) {
            map.put(parts[i], parts[i + 1]);
        }
        return map;
    }

    /**
     * Runs a check, which should detect a problem.
     *
     * @throws Exception The test failed.
     */
    @Test
    @Basedir("/unit/it2")
    @InjectMojo(goal = "check")
    void it2(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);
        final String[] expected = {
                "^Files with unapproved licenses\\s+\\*+\\s+\\Q/src.txt\\E\\s+",
                ReporterTestUtils.counterText(ClaimStatistic.Counter.NOTICES, 0, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.BINARIES, 0, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.ARCHIVES, 0, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.STANDARDS, 2, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.IGNORED, 1, false),
                ReporterTestUtils.apacheLicenseVersion2(1),
                ReporterTestUtils.unknownLicense(1),
                ReporterTestUtils.documentOut(false, Document.Type.STANDARD, "/src.txt") +
                        ReporterTestUtils.UNKNOWN_LICENSE,
                ReporterTestUtils.documentOut(true, Document.Type.STANDARD, "/pom.xml") +
                        ReporterTestUtils.APACHE_LICENSE
        };
        try {
            mojo.execute();
            fail("Expected RatCheckException");
        } catch (RatCheckException e) {
            final String msg = e.getMessage();
            assertThat(msg.contains(ratTxtFile.getName())).as(() -> format("report filename was not contained in '%s'", msg))
                    .isTrue();
            assertThat(msg.toUpperCase()).contains("UNAPPROVED EXCEEDED MINIMUM");

            ensureRatReportIsCorrect(ratTxtFile, expected, TextUtils.EMPTY);
        }
    }

    /**
     * Tests adding license headers.
     */
    @Test
    @Basedir("/unit/it3")
    @InjectMojo(goal = "check")
    void it3(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);

        ReportConfiguration config = mojo.getConfiguration();
        assertThat(config.isAddingLicenses()).as("should be adding licenses").isTrue();
        mojo.execute();
        org.w3c.dom.Document document = XmlUtils.toDom(Files.newInputStream(ratTxtFile.toPath()));

        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/pom.xml']",
                XmlUtils.mapOf("type", "STANDARD"));
        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/src.apt']",
                XmlUtils.mapOf("type", "STANDARD"));
        XmlUtils.assertIsPresent(document, xPath, "/rat-report/resource[@name='/src.apt']/license[@approval='false']");

        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/src.apt']",
                XmlUtils.mapOf("type", "STANDARD"));

        for (Document.Type type : Document.Type.values()) {
            if (type == Document.Type.STANDARD) {
                XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/documentType[@name='STANDARD']",
                        XmlUtils.mapOf("count", "2"));
            } else if (type == Document.Type.IGNORED) {
                XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/documentType[@name='IGNORED']",
                        XmlUtils.mapOf("count", "1"));
            } else {
                XmlUtils.assertIsNotPresent(document, xPath, format("/rat-report/statistics/documentType[@name='%s']", type));
            }
        }
    }

    /**
     * Tests defining licenses in configuration
     */
    @Test
    @Basedir("/unit/it5")
    @InjectMojo(goal = "check")
    void it5(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);

        ReportConfiguration config = mojo.getConfiguration();
        assertThat(config.isAddingLicenses()).as("Should not be adding licenses").isFalse();
        assertThat(config.isAddingLicensesForced()).as("Should not be forcing licenses").isFalse();

        ReportConfigurationTest.validateDefaultApprovedLicenses(config, "CC-BY-NC-ND");
        assertThat(config.getLicenseCategories(LicenseFilter.APPROVED)).doesNotContain(ILicenseFamily.makeCategory("YAL"))
                .contains(ILicenseFamily.makeCategory("CC"));
        ReportConfigurationTest.validateDefaultLicenseFamilies(config, "YAL", "CC");
        assertThat(LicenseSetFactory.familySearch("YAL", config.getLicenseFamilies(LicenseFilter.APPROVED))).isNull();
        assertThat(LicenseSetFactory.familySearch("YAL", config.getLicenseFamilies(LicenseFilter.ALL))).isNotNull();
        assertThat(LicenseSetFactory.familySearch("CC", config.getLicenseFamilies(LicenseFilter.APPROVED))).isNotNull();
        assertThat(LicenseSetFactory.familySearch("CC", config.getLicenseFamilies(LicenseFilter.ALL))).isNotNull();

        ReportConfigurationTest.validateDefaultLicenses(config, "CC-BY-NC-ND", "YAL");
        assertThat(LicenseSetFactory.search("YAL", "YAL", config.getLicenses(LicenseFilter.ALL))).isPresent();

        mojo.execute();

        Map<ClaimStatistic.Counter, String> data = new HashMap<>();
        data.put(ClaimStatistic.Counter.APPROVED, "1");
        data.put(ClaimStatistic.Counter.ARCHIVES, "0");
        data.put(ClaimStatistic.Counter.BINARIES, "0");
        data.put(ClaimStatistic.Counter.DOCUMENT_TYPES, "2");
        data.put(ClaimStatistic.Counter.IGNORED, "3");
        data.put(ClaimStatistic.Counter.LICENSE_CATEGORIES, "1");
        data.put(ClaimStatistic.Counter.LICENSE_NAMES, "1");
        data.put(ClaimStatistic.Counter.NOTICES, "0");
        data.put(ClaimStatistic.Counter.STANDARDS, "1");
        data.put(ClaimStatistic.Counter.UNAPPROVED, "0");
        data.put(ClaimStatistic.Counter.UNKNOWN, "0");

        org.w3c.dom.Document document = XmlUtils.toDom(Files.newInputStream(ratTxtFile.toPath()));
        XPath xPath = SecureXPathFactory.newInstance().newXPath();

        for (ClaimStatistic.Counter counter : ClaimStatistic.Counter.values()) {
            String xpath = String.format("/rat-report/statistics/statistic[@name='%s']", counter.displayName());
            Map<String, String> map = mapOf("approval",
                    "true",
                    "count", data.get(counter),
                    "description", counter.getDescription());
            XmlUtils.assertAttributes(document, xPath, xpath, map);
        }

        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/.rat']",
                XmlUtils.mapOf("mediaType", "application/octet-stream", "type", "IGNORED", "isDirectory", "true"));
        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/pom.xml']",
                XmlUtils.mapOf("mediaType", "application/xml", "type", "IGNORED", "isDirectory", "false"));
        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/src/main/java/nl/basjes/something/Something.java']",
                XmlUtils.mapOf("mediaType", "text/x-java-source", "type", "STANDARD", "encoding", "windows-1252"));
        XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/src/main/java/nl/basjes/something/Something.java']/license",
                XmlUtils.mapOf("approval", "true", "family", ILicenseFamily.makeCategory("CC"), "id", "CC-BY-NC-ND", "name",
                "Creative Commons Attribution-NonCommercial-NoDerivatives 4.0 International"));
    }

    /**
     * Runs a check, which should expose no problems.
     *
     * @throws Exception if the test failed.
     */
    @Test
    @Basedir("/unit/RAT-343")
    @InjectMojo(goal = "check")
    void rat343(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);
        // POM reports AL, BSD and CC BY as BSD because it contains the BSD and CC BY strings
        final String[] expected = {
                ReporterTestUtils.documentOut(false, Document.Type.STANDARD, "/pom.xml") +
                        ReporterTestUtils.APACHE_LICENSE +
                        ReporterTestUtils.licenseOut("BSD", "BSD") +
                        ReporterTestUtils.licenseOut("CC BY", "Creative Commons Attribution (Unapproved)"),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.NOTICES, 0, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.BINARIES, 0, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.ARCHIVES, 0, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.STANDARDS, 1, false),
                ReporterTestUtils.counterText(ClaimStatistic.Counter.IGNORED, 1, false),
                ReporterTestUtils.apacheLicenseVersion2(1),
                "^BSD: 1 ",
                "^Creative Commons Attribution: 1 ",
        };
        final String[] notExpected = {
                "^Unknown License:"
        };

        ReportConfiguration config = mojo.getConfiguration();
        // validate configuration
        assertThat(config.isAddingLicenses()).isFalse();
        assertThat(config.isAddingLicensesForced()).isFalse();
        assertThat(config.getCopyrightMessage()).isNull();
        assertThat(config.getStyleSheet()).withFailMessage("Stylesheet should not be null").isNotNull();

        ReportConfigurationTest.validateDefaultApprovedLicenses(config, "BSD");
        ReportConfigurationTest.validateDefaultLicenseFamilies(config, "BSD", "CC BY");
        ReportConfigurationTest.validateDefaultLicenses(config, "BSD", "CC BY");

        mojo.execute();
        ensureRatReportIsCorrect(ratTxtFile, expected, notExpected);
    }

    /**
     * Tests that {@code ignoreErrors} covers exceeded counters, but not an error while scanning.
     */
    @Test
    @Basedir("/unit/RAT-611")
    @InjectMojo(goal = "check")
    void rat611(RatCheckMojo mojo) throws Exception {
        createRatTxtFile(mojo);
        assertThatNoException().as("the unapproved src.txt is ignored").isThrownBy(mojo::execute);

        final Path list = Files.writeString(tempDir.resolve("RAT-611-list.txt"), "missing.txt");
        mojo.getConfiguration().addSource(list.toFile());
        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageStartingWith("Error processing ")
                .hasMessageContaining("Error reading file `missing.txt`");
    }

    /**
     * Tests verifying gitignore parsing
     */
    @Test
    @Basedir("/unit/RAT-335")
    @InjectMojo(goal = "check")
    void rat335(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);
        try {
            mojo.execute();
            fail("Expected RatCheckException");
        } catch (RatCheckException e) {
            final String msg = e.getMessage();
            assertThat(msg).contains(ratTxtFile.getName());
            assertThat(msg).contains("UNAPPROVED exceeded minimum");

            Map<ClaimStatistic.Counter, String> data = new HashMap<>();
            data.put(ClaimStatistic.Counter.APPROVED, "1");
            data.put(ClaimStatistic.Counter.ARCHIVES, "0");
            data.put(ClaimStatistic.Counter.BINARIES, "0");
            data.put(ClaimStatistic.Counter.DOCUMENT_TYPES, "3");
            data.put(ClaimStatistic.Counter.IGNORED, "7");
            data.put(ClaimStatistic.Counter.LICENSE_CATEGORIES, "2");
            data.put(ClaimStatistic.Counter.LICENSE_NAMES, "2");
            data.put(ClaimStatistic.Counter.NOTICES, "1");
            data.put(ClaimStatistic.Counter.STANDARDS, "4");
            data.put(ClaimStatistic.Counter.UNAPPROVED, "3");
            data.put(ClaimStatistic.Counter.UNKNOWN, "3");

            org.w3c.dom.Document document = XmlUtils.toDom(Files.newInputStream(ratTxtFile.toPath()));

            for (ClaimStatistic.Counter counter : ClaimStatistic.Counter.values()) {
                String xpath = String.format("/rat-report/statistics/statistic[@name='%s']", counter.displayName());
                Map<String, String> map = mapOf("approval",
                        Boolean.toString(counter != ClaimStatistic.Counter.UNAPPROVED),
                        "count", data.get(counter),
                        "description", counter.getDescription());
                XmlUtils.assertAttributes(document, xPath, xpath, map);
            }

            // license categories
            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/licenseCategory[@name='?????']",
                    mapOf("count", "3"));

            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/licenseCategory[@name='AL   ']",
                    mapOf("count", "1"));

            // license names
            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/licenseName[@name='Apache License 2.0']",
                    mapOf("count", "1"));

            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/licenseName[@name='Unknown license']",
                    mapOf("count", "3"));

            // Document types
            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/documentType[@name='IGNORED']",
                    mapOf("count", "7"));

            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/documentType[@name='NOTICE']",
                    mapOf("count", "1"));

            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/documentType[@name='STANDARD']",
                    mapOf("count", "4"));

            List<String> ignoredFiles = new ArrayList<>(Arrays.asList(
                    "/dir1/dir1.txt",
                    "/dir1/.gitignore",
                    "/dir1/file1.log",
                    "/dir2/dir2.md",
                    "/dir3/dir3.log",
                    "/.gitignore",
                    "/root.md"));

            NodeList nodeList = XmlUtils.getNodeList(document, xPath, "/rat-report/resource[@type='IGNORED']");
            for (int i = 0; i < nodeList.getLength(); i++) {
                NamedNodeMap attr = nodeList.item(i).getAttributes();
                String s = attr.getNamedItem("name").getNodeValue();
                assertThat(ignoredFiles).contains(s);
                ignoredFiles.remove(s);
            }
            assertThat(ignoredFiles).isEmpty();
        }
    }

    /**
     * Tests verifying gitignore parsing under a special edge case condition
     * The problem occurs when '/foo.md' is to be ignored and a file with that name exists
     * in a directory which is the project base directory twice concatenated.
     * So for this test we must create such a file which is specific for the current
     * working directory.
     */
    @Test
    @Basedir("/unit/RAT-362")
    @InjectMojo(goal = "check")
    void rat362(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);
        try {
            mojo.execute();
            Optional<File> coreExcludes =  new GitIgnoreBuilder.GitConfig().coreExcludesFile();
            coreExcludes.ifPresent(file -> fail(String.format("Expected RatCheckException. GitConfig core excludes file (%s) is present. It may be excluding bar.md", file)));
            fail("Expected RatCheckException");
        } catch (RatCheckException e) {
            final String msg = e.getMessage();
            assertThat(msg).contains(ratTxtFile.getName());
            assertThat(msg).contains("UNAPPROVED exceeded minimum");

            org.w3c.dom.Document document = XmlUtils.toDom(Files.newInputStream(ratTxtFile.toPath()));
            // Document types
            XmlUtils.assertAttributes(document, xPath, "/rat-report/statistics/documentType[@name='IGNORED']",
                    XmlUtils.mapOf("count", "3"));

            XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/bar.md']",
                    XmlUtils.mapOf("type", "STANDARD"));
            XmlUtils.assertAttributes(document, xPath, "/rat-report/resource[@name='/foo.md']",
                    XmlUtils.mapOf("type", "IGNORED"));
        }
    }

    /**
     * Tests implicit excludes apply to submodules too
     */
    @Test
    @Basedir("/unit/RAT-107")
    @InjectMojo(goal = "check")
    @MojoParameter(name = "excludeSubProjects", value = "false")
    void rat107(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);
        // the harness reads only the plugin configuration from the POM, not its modules
        project.getModel().addModule("submodule");
        mojo.setXml(true);
        mojo.setInputExcludeParsedScms(new String[] {"MAVEN", "idea", "eclipse"});
        mojo.execute();

        assertThat(resourceNames(ratTxtFile, "STANDARD")).containsExactlyInAnyOrder("/pom.xml", "/submodule/pom.xml");
    }

    /**
     * Tests submodules are excluded by default
     */
    @Test
    @Basedir("/unit/RAT-107")
    @InjectMojo(goal = "check")
    void rat107ExcludeSubProjects(RatCheckMojo mojo) throws Exception {
        final File ratTxtFile = createRatTxtFile(mojo);
        // the harness reads only the plugin configuration from the POM, not its modules
        project.getModel().addModule("submodule");
        mojo.setXml(true);
        mojo.execute();

        assertThat(resourceNames(ratTxtFile, "STANDARD")).containsExactly("/pom.xml");
        assertThat(resourceNames(ratTxtFile, "IGNORED")).contains("/submodule");
    }

    private static List<String> resourceNames(File ratTxtFile, String type) throws Exception {
        org.w3c.dom.Document document = XmlUtils.toDom(Files.newInputStream(ratTxtFile.toPath()));
        return XmlUtils.getNodes(document, xPath, format("/rat-report/resource[@type='%s']/@name", type)).stream()
                .map(Node::getNodeValue).toList();
    }
}
