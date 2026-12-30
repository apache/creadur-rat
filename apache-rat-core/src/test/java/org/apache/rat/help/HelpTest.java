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
package org.apache.rat.help;

import org.apache.commons.cli.Option;
import org.apache.commons.cli.Options;
import org.apache.rat.ui.ArgumentType;
import org.apache.rat.OptionCollection;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringWriter;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static java.lang.String.format;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests to validate CLI help option.
 */
class HelpTest {
    @Test
    void verifyAllOptionsListed() {
        Options opts = OptionCollection.buildOptions();
        StringWriter stringWriter = new StringWriter();
        new Help(OptionCollection.BASE_OPTION_COLLECTION, stringWriter).printUsage(opts);

        String result = stringWriter.toString();

        for (Option option : opts.getOptions()) {
            if (option.getOpt() != null) {
                assertThat(result).contains("-" + option.getOpt() + (option.getLongOpt() == null ? " " : ","));
            }
            if (option.getLongOpt() != null) {
                assertThat(result).contains("--" + option.getLongOpt() + " ");
            }
        }

        assertThat(result).doesNotContain("..");
    }

    @Test
    void verifyArgumentsListed() {
        Options opts = OptionCollection.buildOptions();
        Set<String> argTypes = Arrays.stream(ArgumentType.values())
                .map(ArgumentType::getDisplayName)
                .collect(Collectors.toSet());
        StringWriter stringWriter = new StringWriter();
        new Help(OptionCollection.BASE_OPTION_COLLECTION, stringWriter).printUsage(opts);
        String result = stringWriter.toString();

        for (Option option : opts.getOptions()) {
            if (option.getArgName() != null) {
                assertTrue(argTypes.contains(option.getArgName()), () -> format("Argument '%s' is missing from list", option.getArgName()));
                Pattern pattern = Pattern.compile(format("^<%s>", option.getArgName()), Pattern.MULTILINE); // NOSONAR
                assertThat(result).as(format("argument name for option `%s`.", option.getKey()))
                        .containsPattern(pattern);
            }
        }
        assertThat(result).doesNotContain("..");
    }

    @Test
    void testWriterConstructor() {
        assertDoesNotThrow(() -> new Help(OptionCollection.BASE_OPTION_COLLECTION, new StringWriter()));
    }

    @Test
    void testPrintWriterConstructor() {
        PrintWriter printWriter = new PrintWriter(new StringWriter());
        assertDoesNotThrow(() -> new Help(OptionCollection.BASE_OPTION_COLLECTION, printWriter));
    }

    @Test
    void testPrintStreamConstructor() {
        PrintStream printStream = new PrintStream(new ByteArrayOutputStream());
        assertDoesNotThrow(() -> new Help(OptionCollection.BASE_OPTION_COLLECTION, printStream));
    }
}
