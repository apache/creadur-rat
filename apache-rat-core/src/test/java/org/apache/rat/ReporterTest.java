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
package org.apache.rat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.condition.OS.WINDOWS;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import javax.xml.transform.TransformerException;
import org.apache.commons.io.FileUtils;
import org.apache.rat.api.RatException;
import org.apache.rat.commandline.Arg;
import org.apache.rat.commandline.ArgumentContext;
import org.apache.rat.license.ILicenseFamily;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.report.claim.ClaimStatisticTest;
import org.apache.rat.testhelpers.BaseOption;
import org.apache.rat.testhelpers.BaseOptionCollection;
import org.apache.rat.testhelpers.XmlUtils;
import org.apache.rat.testhelpers.data.ReportTestDataProvider;
import org.apache.rat.testhelpers.data.TestData;
import org.apache.rat.testhelpers.data.ValidatorData;
import org.apache.rat.utils.StandardXmlFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the output of the Reporter.
 */
public class ReporterTest {
    private static final String WINDOWS_1252 = "windows-1252";
    /**
     * Temporary file. Not using tempDir because it does not always work properly.
     */
    private static Path tempPath;

    /**
     * The directory for the test.
     */
    private Path testPath;

    private final OptionCollectionParser<BaseOption> collectionParser;

    ReporterTest() {
        collectionParser = new OptionCollectionParser<>(new BaseOptionCollection());
    }

    @BeforeAll
    static void setUp() throws IOException {
        tempPath = Files.createTempDirectory("ReporterTest");
        Arg.reset();
    }

    @AfterAll
    static void cleanup() throws IOException {
        FileUtils.deleteDirectory(tempPath.toFile());
    }

    @BeforeEach
    void setUpTest(TestInfo testInfo) {
        Optional<Method> testMethod = testInfo.getTestMethod();
        this.testPath = tempPath.resolve(testMethod.map(Method::getName).orElseGet(() -> UUID.randomUUID().toString()));
        File file = testPath.toFile();
        if (!file.exists()) {
            if (!file.mkdirs()) {
                throw new RuntimeException("Unable to create temp directory: " + file.getName());
            }
        } else {
            if (!file.isDirectory()) {
                throw new RuntimeException(file.getName() + " is NOT a directory.");
            }
        }
    }

    @Test
    //@DisabledOnOs(WINDOWS)
    void testExecuteNoSource() throws RatException, TransformerException {
        File output = testPath.resolve("testExecuteNoSource").toFile();
        ArgumentContext context = collectionParser.parseCommands(new File("."), new String[]{"--output-style", "xml", "--output-file", output.getPath()});
        ReportConfiguration config = OptionCollection.createConfiguration(context);
        Reporter.Output result = new Reporter(config).execute();
        assertThat(StandardXmlFactory.serializeDocument(result.getDocument())).isEmpty();
        ClaimStatisticTest.assertSame(result.getStatistic(), new ClaimStatistic());
    }

    /**
     * Get all the test Data
     * @return the stream of test name and test data.
     */
    static Stream<Arguments> getTestData() {
        BaseOptionCollection.Builder builder = BaseOptionCollection.builder()
                        .unsupported(Arg.OUTPUT_FILE);
        return new ReportTestDataProvider().getOptionTests(builder.build()).stream().map(testData ->
                Arguments.of(testData.getTestName(), testData));
    }

    @ParameterizedTest( name = "{index} {0}")
    @MethodSource("getTestData")
    void testReportData(String name, TestData test) throws Exception {
        Path invokePath = testPath.resolve(test.getTestName());
        // create the working directory.
        org.apache.rat.utils.FileUtils.mkDir(invokePath.toFile());
        // create the files within the working directory.
        test.setupFiles(invokePath);
        // start execution.
        ArgumentContext ctxt = collectionParser.parseCommands(invokePath.toFile(),
                test.getCommandLine(invokePath.toString()));
        if (test.expectingException()) {
            assertThatThrownBy(() -> new Reporter(ctxt.getConfiguration()).execute()).as("Expected throws from " + name)
                    .hasMessageContaining(test.getExpectedException().getMessage());
            ValidatorData data = new ValidatorData(Reporter.Output.builder().configuration(ctxt.getConfiguration()).build(),
                    invokePath.toString());
            test.getValidator().accept(data);
        } else {
            Reporter.Output output = ctxt.getConfiguration() != null ? new Reporter(ctxt.getConfiguration()).execute() :
                    Reporter.Output.builder().build();
            ValidatorData data = new ValidatorData(output, invokePath.toString());
            data.getOutput().format(data.getConfiguration());
            test.getValidator().accept(data);
        }
    }
}
