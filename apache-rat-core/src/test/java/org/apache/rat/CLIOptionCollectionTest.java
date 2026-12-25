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

import org.apache.commons.cli.Option;
import org.apache.commons.cli.ParseException;
import org.apache.rat.api.RatException;
import org.apache.rat.commandline.ArgumentContext;
import org.apache.rat.config.exclusion.StandardCollection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;


import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

public class CLIOptionCollectionTest {
    private CLIOptionCollection underTest = new CLIOptionCollection();
    @TempDir
    private File directory;

    @Test
    void afterConfigureTest() throws ParseException, RatException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ReportConfiguration reportConfiguration = new ReportConfiguration();
        reportConfiguration.setOutput(new ReportConfiguration.IODescriptor<>("testOutput", () -> baos));

        ArgumentContext argumentContext = new ArgumentContext(directory, reportConfiguration, underTest.getOptions(), new String[]{"--help-licenses"});

        underTest.afterConfigure(argumentContext);

        String result = baos.toString(StandardCharsets.UTF_8);
        assertThat(result).contains("No licenses defined")
                .contains("====== Defined Matchers ======")
                .contains("====== Defined Families ======");
    }

    @Test
    void beforeConfigureTest() throws ParseException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ReportConfiguration reportConfiguration = new ReportConfiguration();
        reportConfiguration.setOutput(new ReportConfiguration.IODescriptor<>("testOutput", () -> baos));

        ArgumentContext argumentContext = new ArgumentContext(directory, reportConfiguration, underTest.getOptions(), new String[]{"--help"});

        assertThat(underTest.beforeConfigure(argumentContext)).isTrue();
        String result = baos.toString(StandardCharsets.UTF_8);
        for (Option opt : underTest.getOptions().getOptions()) {
            if (opt.hasLongOpt()) {
                assertThat(result).as("missing option").contains("--" + opt.getLongOpt());
            } else {
                assertThat(result).as("missing option").contains("-" + opt.getOpt());
            }
        }
        for (OptionCollection.ArgumentType type : OptionCollection.ArgumentType.values()) {
            if (type != OptionCollection.ArgumentType.NONE) {
                assertThat(result).as("missing argument type").contains("<" + type.getDisplayName() + ">");
            }
        }

        for (StandardCollection sc : StandardCollection.values()) {
            assertThat(result).as("missing standard collecton").contains("<" + sc.name() + ">");
        }


    }
}
