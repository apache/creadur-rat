/*
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   https://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 */
package org.apache.rat.commandline;

import org.apache.commons.cli.ParseException;
import org.apache.rat.CLIOptionCollection;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.document.DocumentName;
import org.apache.rat.document.DocumentNameMatcher;
import org.apache.rat.license.ILicense;
import org.apache.rat.license.LicenseSetFactory.LicenseFilter;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArgTests {
    private final CLIOptionCollection cliOptionCollection = new CLIOptionCollection();

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "rat.txt", "./rat.txt", "/rat.txt", "target/rat.test" })
    void outputFileNameNoDirectoryTest(String name) throws ParseException {
        class OutputFileConfig extends ReportConfiguration {
            private File actual = null;

            @Override
            public void setOutput(File file) {
                actual = file;
            }
        }

        DocumentName.FSInfo fsInfo = DocumentName.FSInfo.getDefault();
        String fileName = name.replace("/", fsInfo.dirSeparator());
        File localFile = new File(".");
        DocumentName localFileName = DocumentName.builder(localFile).build();
        Path workingPath = localFile.getAbsoluteFile().toPath();
        String expected = fsInfo.normalize(workingPath.resolve("./" + fileName).toString());

        OutputFileConfig configuration = new OutputFileConfig();
        ArgumentContext ctxt = new ArgumentContext(localFile, configuration, cliOptionCollection.getOptions(), new String[]{"--output-file", fileName});
        Arg.processArgs(ctxt, cliOptionCollection);
        if (name.equals("/rat.txt")) {
            assertThat(fsInfo.normalize(configuration.actual.getAbsolutePath())).isEqualTo(localFileName.getRoot() + "rat.txt");
        } else {
            assertThat(fsInfo.normalize(configuration.actual.toString())).isEqualTo(expected);
        }
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({ "licenses-approved, GPL1, GPL2", "license-families-approved, GPL, EUPL" })
    void repeatedApprovedOptionAppliesAllValues(String option, String first, String second, @TempDir Path dir) throws IOException, ParseException {
        assertThat(approved(process(), option)).doesNotContain(first, second);
        for (String[] args : repeated(option, dir, first, second)) {
            ReportConfiguration configuration = process(args);
            assertThat(approved(configuration, option)).as(String.join(" ", args)).contains(first, second);
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "licenses-denied", "license-families-denied" })
    void repeatedDeniedOptionAppliesAllValues(String option, @TempDir Path dir) throws IOException, ParseException {
        assertThat(approved(process(), option)).contains("MIT", "BSD-3");
        for (String[] args : repeated(option, dir, "MIT", "BSD-3")) {
            ReportConfiguration configuration = process(args);
            assertThat(approved(configuration, option)).as(String.join(" ", args)).isNotEmpty().doesNotContain("MIT", "BSD-3");
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = { "input-exclude-file", "input-include-file" })
    void repeatedPatternFileOptionAppliesAllFiles(String option, @TempDir Path dir) throws IOException, ParseException {
        boolean include = option.equals("input-include-file");
        String first = Files.writeString(dir.resolve("first.txt"), "**/one.txt\n", StandardCharsets.UTF_8).toString();
        String second = Files.writeString(dir.resolve("second.txt"), "**/two.txt\n", StandardCharsets.UTF_8).toString();
        ReportConfiguration configuration = process("--" + option, first, "--" + option, second);
        if (include) {
            // included files override excluded files
            configuration.addExcludedPatterns(List.of("**/*.txt"));
        }

        DocumentName baseDir = DocumentName.builder(dir.toFile()).build();
        DocumentNameMatcher matcher = configuration.getDocumentExcluder(baseDir);
        assertThat(matcher.matches(baseDir.resolve("one.txt"))).isEqualTo(include);
        assertThat(matcher.matches(baseDir.resolve("two.txt"))).isEqualTo(include);
        assertThat(matcher.matches(baseDir.resolve("three.txt"))).isEqualTo(!include);
    }

    /**
     * Creates the arguments that repeat an option, and its variant that reads a file, with one value each.
     */
    private static List<String[]> repeated(String option, Path dir, String first, String second) throws IOException {
        String firstFile = Files.writeString(dir.resolve("first.txt"), first, StandardCharsets.UTF_8).toString();
        String secondFile = Files.writeString(dir.resolve("second.txt"), second, StandardCharsets.UTF_8).toString();
        return List.of(
                new String[] {"--" + option, first, "--" + option, second},
                new String[] {"--" + option + "-file", firstFile, "--" + option + "-file", secondFile});
    }

    private static List<String> approved(ReportConfiguration configuration, String option) {
        // getLicenseIds also returns the families, so it does not show whether a license is approved
        return option.startsWith("license-families")
                ? configuration.getLicenseCategories(LicenseFilter.APPROVED).stream().map(String::trim).toList()
                : configuration.getLicenses(LicenseFilter.APPROVED).stream().map(ILicense::getId).toList();
    }

    private ReportConfiguration process(String... args) throws ParseException {
        ReportConfiguration configuration = new ReportConfiguration();
        Arg.processArgs(new ArgumentContext(new File("."), configuration, cliOptionCollection.getOptions(), args), cliOptionCollection);
        return configuration;
    }
}
