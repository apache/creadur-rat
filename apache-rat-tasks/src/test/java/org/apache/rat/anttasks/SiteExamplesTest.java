/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.rat.anttasks;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.rat.api.RatException;
import org.apache.rat.commandline.StyleSheets;
import org.apache.rat.documentation.Exporter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Generates the example build file of the site and runs its targets, so that the published examples keep working.
 */
class SiteExamplesTest {
    private static final String VERSION = "1.2.3-TEST";

    @TempDir
    private Path dir;
    private Path buildFile;
    private Path outputDir;
    private final AntBuildFile ant = new AntBuildFile();

    @BeforeEach
    void generateBuildFile() throws RatException, IOException {
        // the exporter expects that the output directory exists
        Path site = Files.createDirectories(dir.resolve("site"));
        Exporter.main(new String[] {"src/templates", site.toString(), VERSION});
        buildFile = site.resolve("resources/examples/ant-task-examples.xml");

        Path sourceDir = Files.createDirectories(dir.resolve("src"));
        Files.writeString(sourceDir.resolve("Licensed.java"),
                "/* SPDX-License-Identifier: Apache-2.0 */\nclass Licensed { }\n", StandardCharsets.UTF_8);
        outputDir = dir.resolve("out");

        ant.configureProject(buildFile.toString());
        ant.getProject().setUserProperty("src.dir", sourceDir.toString());
        ant.getProject().setUserProperty("output.dir", outputDir.toString());
        // the task is loaded from the classpath of the test
        ant.getProject().setUserProperty("ratlib.jar", new File("target/classes").getAbsolutePath());
    }

    @Test
    void templatesAreResolved() throws IOException {
        assertThat(buildFile).content(StandardCharsets.UTF_8)
                .contains("apache-rat-" + VERSION + ".jar")
                .doesNotContain("projectVersion", "$rat", "$style", "$family", "$esc", "$category", "#set", "#if");
    }

    @ParameterizedTest
    @ValueSource(strings = {"javasources", "jar", "tarball", "modified-today"})
    void licensedFileIsApproved(final String target) {
        ant.executeTarget(target);
        assertThat(ant.getLog()).containsPattern("Approved: +1 ").containsPattern("Unapproved: +0 ");
    }

    @Test
    void otherLicenseFamiliesAreNotApproved() {
        ant.executeTarget("javasources-w3c");
        assertThat(ant.getLog()).containsPattern("Approved: +0 ").containsPattern("Unapproved: +1 ");
    }

    @ParameterizedTest
    @EnumSource(StyleSheets.class)
    void reportIsWrittenForEachStyle(final StyleSheets style) {
        ant.executeTarget("output-" + style.arg());
        assertThat(outputDir).isDirectoryContaining(
                path -> path.getFileName().toString().startsWith("rat-" + style.arg() + ".") && path.toFile().length() > 0);
    }
}
