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
package org.apache.rat;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;


import org.apache.rat.commandline.Arg;
import org.apache.rat.commandline.ArgumentContext;
import org.apache.rat.testhelpers.BaseOptionCollection;
import org.apache.rat.testhelpers.data.OptionTestDataProvider;
import org.apache.rat.testhelpers.data.TestData;
import org.apache.rat.testhelpers.data.ValidatorData;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests that the options on the command line are properly interpreted into to the configuration.
 */
public final class ReporterOptionsTest {

    /**
     * Temporary file. Not using tempDir because it does not always work properly.
     */
    private static Path tempPath;

    private final OptionCollectionParser collectionParser = new OptionCollectionParser(BaseOptionCollection.builder().build());

    @BeforeAll
    static void setUp() throws IOException {
        tempPath = Files.createTempDirectory("ReporterOptionsTest");
        Arg.reset();
    }

    @AfterAll
    static void cleanup() throws IOException {
        org.apache.commons.io.FileUtils.deleteDirectory(tempPath.toFile());
    }

    static Stream<Arguments> getTestData() {
        return new OptionTestDataProvider().getOptionTests(BaseOptionCollection.builder().build()).stream().map(testData ->
                Arguments.of(testData.getTestName(), testData));
    }

    /**
     * A parameterized test for the options.
     * @param name the name of the test.
     */
    @ParameterizedTest( name = "{index} {0}")
    @MethodSource("getTestData")
    void testOptionsUpdateConfig(String name, TestData test) throws Exception { // NOSONAR
        // this method either succeeds or throws an exception during the validation.
        Path basePath = tempPath.resolve(test.getTestName());
        test.setupFiles(basePath);
        ArgumentContext ctxt = collectionParser.parseCommands(basePath.toFile(), test.getCommandLine(basePath.toString()));
        ValidatorData data = new ValidatorData(Reporter.Output.builder().configuration(ctxt.getConfiguration()).build(),
                basePath.toString());
            test.getValidator().accept(data);

    }
}
