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
package org.apache.rat.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

public class GradleGeneratorTest {

    @TempDir
    private Path outputDir;

    @BeforeEach
    void generate() throws IOException {
        GradleGenerator.main(new String[]{"com.example", "GradleExample", outputDir.toString()});
    }

    private String read(final String fileName) throws IOException {
        return Files.readString(outputDir.resolve("com/example").resolve(fileName));
    }

    @Test
    void fileOptionsUseGradleFileTypes() throws IOException {
        assertThat(read("GradleExample.java"))
                .contains("ConfigurableFileCollection getConfigs();")
                .contains("ConfigurableFileCollection getInputSources();")
                .contains("RegularFileProperty getLicensesApprovedFile();")
                .contains("RegularFileProperty getLicensesDeniedFile();");
    }

    @Test
    void everyFileCollectionIsPassedToItsOwnOption() throws IOException {
        assertThat(read("internal/GradleExampleToConfiguration.java"))
                .containsPattern("options\\.getConfigs\\(\\)\\.getFiles\\(\\)\\) \\{\\s+addArg\\(\"config\",")
                .containsPattern("options\\.getInputSources\\(\\)\\.getFiles\\(\\)\\) \\{\\s+addArg\\(\"input-source\",");
    }

    @Test
    void unsupportedOptionsAreNotGenerated() throws IOException {
        assertThat(read("GradleExample.java"))
                .doesNotContain("getOutputFile()", "getOutputStyle()", "getStylesheet()", "getXml()", "getDir()", "getLogLevel()");
    }
}
