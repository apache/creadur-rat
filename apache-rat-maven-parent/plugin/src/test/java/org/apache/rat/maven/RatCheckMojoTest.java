/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.rat.maven;

import org.apache.commons.cli.Option;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.project.MavenProject;
import org.apache.rat.OptionCollectionParser;
import org.apache.rat.Reporter;
import org.apache.rat.commandline.ArgumentContext;
import org.apache.rat.report.xml.writer.XmlWriter;
import org.apache.rat.testhelpers.data.OptionTestDataProvider;
import org.apache.rat.testhelpers.data.TestData;
import org.apache.rat.testhelpers.data.ValidatorData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RatCheckMojoTest {
    RatCheckMojo underTest;
    Path testPath;
    MavenProject mavenProject;

    @BeforeEach
    void setUp() throws IOException {
        mavenProject = new MavenProject();
        testPath = Files.createTempDirectory("rat");
        underTest = new RatCheckMojo(testPath.toFile());

        underTest.project = mavenProject;
        mavenProject.getBuild().setDirectory(testPath.resolve("target").toString());
    }

    @AfterEach
    void tearDown() throws IOException {
        FileUtils.deleteDirectory(testPath.toFile());
    }

    @Test
    void testNoFiles() throws Exception {
        assertThatThrownBy(() -> underTest.execute()).isInstanceOf(MojoExecutionException.class)
                        .hasMessageContaining("Counter(s) LICENSE_CATEGORIES, LICENSE_NAMES, STANDARDS exceeded minimum or maximum values.")
                .hasCauseExactlyInstanceOf(RatCheckException.class);
    }

    private static final OptionTestDataProvider optionTestDataProvider = new OptionTestDataProvider();
    private final OptionCollectionParser collectionParser = new OptionCollectionParser(new MavenOptionCollection());

    static Stream<Arguments> getTestData() {
        return optionTestDataProvider.getOptionTests(new MavenOptionCollection()).stream().map(testData ->
                Arguments.of(testData.getTestName(), testData));
    }

//    /**
//     * A parameterized test for the options.
//     * @param name the name of the test.
//     */
//    @ParameterizedTest( name = "{index} {0}")
//    @MethodSource("getTestData")
//    void testOptionsUpdateConfig(String name, TestData test) throws Exception { // NOSONAR
//        // this method either succeeds or thows an exception during the validation.
//        Path basePath = testPath.resolve(test.getTestName());
//        test.setupFiles(basePath);
//        File f = writePom(basePath, test.getArgs());
//        ArgumentContext ctxt = collectionParser.parseCommands(basePath.toFile(), test.getCommandLine());
//        Reporter.Output output = new Reporter(ctxt.getConfiguration()).execute();
//        ValidatorData data = new ValidatorData(output, basePath.toString());
//        test.getValidator().accept(data);
//    }
//
//    private File writePom(Path basePath, List<? extends Pair<Option, String[]>> args) {
//        File pom = basePath.resolve("pom.xml").toFile();
//        try (XmlWriter writer = new XmlWriter(new FileWriter(pom))) {
//            writer.startDocument()
//                    .startElement("project")
//                    .attribute("xmlns", "http://maven.apache.org/POM/4.0.0")
//                    .attribute("xmlns:xsi", "http://www.w3.org/2001/XMLSchema-instance")
//                    .attribute("xsi:schemaLocation", "http://maven.apache.org/POM/4.0.0 http://maven.apache.org/maven-v4_0_0.xsd")
//                    .startElement("modelVersion").content("4.0.0").closeElement()
//                    .startElement("groupId").content("org.apache.rat.test").closeElement()
//                    .<groupId>org.apache.rat.test</groupId>
//                    <artifactId>RAT-335</artifactId>
//                    <version>1.0</version>
//                    <build>
//                    .
//
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//    }
}
