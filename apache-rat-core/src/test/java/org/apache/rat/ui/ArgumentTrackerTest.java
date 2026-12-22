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
package org.apache.rat.ui;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import org.apache.commons.cli.Option;
import org.apache.rat.ConfigurationException;
import org.apache.rat.commandline.Arg;
import org.apache.rat.testhelpers.TestingLog;
import org.apache.rat.utils.DefaultLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.apache.rat.ui.UIOptionCollectionTest.TestingUIOptionCollection;
import static org.apache.rat.ui.UIOptionCollectionTest.TestingUIOption;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests for the Argument tracker.
 */
class ArgumentTrackerTest {
    private ArgumentTracker underTest;
    private TestingUIOptionCollection testingUIOptionCollection;

    @BeforeEach
    void setUp() {
        testingUIOptionCollection = new TestingUIOptionCollection();
        underTest = new ArgumentTracker(testingUIOptionCollection);
    }

    @Test
    void extractKeyTest() {
        assertThat(ArgumentTracker.extractKey(Option.builder().longOpt("foo").build())).isEqualTo("foo");
        assertThat(ArgumentTracker.extractKey(Option.builder("b").build())).isEqualTo("b");
        assertThat(ArgumentTracker.extractKey(Option.builder("b").longOpt("foo").build())).isEqualTo("foo");
        assertThatThrownBy(() -> ArgumentTracker.extractKey(Option.builder().build())) // NOSONAR
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Either opt or longOpt must be specified");
    }

    @Test
    void argsTest() {
        // no args to start
        assertThat(underTest.args()).containsExactly("--");
        Option option = findOptionWithArgs(1);
        String string1 = String.format("--%s foo", ArgumentTracker.extractKey(option));
        TestingUIOption mappedOption = testingUIOptionCollection.getMappedOption(option).get();
        underTest.setArg(mappedOption, "foo");
        option = findOptionWithArgs(2);
        String string2 = String.format("--%s bar baz", ArgumentTracker.extractKey(option));
        mappedOption = testingUIOptionCollection.getMappedOption(option).get();
        underTest.addArg(mappedOption, "bar");
        underTest.addArg(mappedOption, "baz");
        String join = String.join(" ", underTest.args());
        assertThat(join).contains(string1, string2).endsWith(" --");
    }

    @Test
    void setArgTest() {
        Option option = findOptionWithArgs(1);
        TestingUIOption mappedOption = testingUIOptionCollection.getMappedOption(option).get();
        underTest.setArg(mappedOption, "foo");
        assertThat(underTest.getArg(mappedOption.keyValue())).contains(List.of("foo"));
    }

    @Test
    void setDeprecatedArgTest() {
        Option outputStyle = Arg.OUTPUT_STYLE.option();
        Option stylesheet = Arg.OUTPUT_STYLE.find("stylesheet");
        Option xml = Arg.OUTPUT_STYLE.find("xml");

        TestingUIOption mappedOutputStyle = testingUIOptionCollection.getMappedOption(outputStyle).get();
        TestingUIOption mappedStylesheet = testingUIOptionCollection.getMappedOption(stylesheet).get();
        TestingUIOption mappedXml = testingUIOptionCollection.getMappedOption(xml).get();
        underTest.setArg(mappedOutputStyle, "foo");
        assertThat(underTest.getArg(mappedOutputStyle.keyValue())).contains(List.of("foo"));
        underTest.setArg(mappedStylesheet, "fu");
        assertThat(underTest.getArg(mappedStylesheet.keyValue())).contains(List.of("fu"));
        assertThat(underTest.getArg(mappedOutputStyle.keyValue())).isNotPresent();

        underTest.setArg(mappedXml, null);

        assertThat(underTest.getArg(mappedOutputStyle.keyValue())).isNotPresent();
        assertThat(underTest.getArg(mappedStylesheet.keyValue())).contains(List.of("fu"));
        Optional<List<String>> opt = underTest.getArg(mappedXml.keyValue());
        assertThat(opt).isPresent();
        assertThat(opt.get()).hasSize(1);
        assertThat(opt.get().get(0)).isNull();
    }


    @Test
    void setNonDeprecatedAfterDeprecatedTest() {
        Option outputStyle = Arg.OUTPUT_STYLE.option();
        Option stylesheet = Arg.OUTPUT_STYLE.find("stylesheet");

        TestingUIOption mappedOutputStyle = testingUIOptionCollection.getMappedOption(outputStyle).get();
        TestingUIOption mappedStylesheet = testingUIOptionCollection.getMappedOption(stylesheet).get();

        underTest.setArg(mappedStylesheet, "foo");
        assertThat(underTest.getArg(mappedStylesheet.keyValue())).contains(List.of("foo"));

        assertThatThrownBy(() -> underTest.setArg(mappedOutputStyle, "fu")).isInstanceOf(ConfigurationException.class)
                .hasMessageContaining("Key 'output-style' is unknown");
    }

    @Test
    void addArgEmptyValues() {
        underTest.addArg("license-families-approved", "", " ", "\t", null, "\r", "\n");
        assertThat(underTest.getArg("license-families-approved")).isNotPresent();
        underTest.addArg("license-families-approved", "", " ", "\t", null, "a value");
        assertThat(underTest.getArg("license-families-approved")).contains(List.of("a value"));
    }

    @Test
    void addArgTooManyValues() {
        underTest.addArg("configuration-no-defaults", "", " ");
        assertThat(underTest.getArg("configuration-no-defaults")).isNotPresent();
        TestingLog testingLog = new TestingLog();
        try {
            DefaultLog.setInstance(testingLog);
            underTest.addArg("configuration-no-defaults", "", " ", "a value");
            assertThat(underTest.getArg("configuration-no-defaults")).isPresent();
            assertThat(testingLog.getCaptured()).contains("WARN: Key 'configuration-no-defaults' does not accept arguments.");

            underTest.addArg("licenses-approved", "", "a value", "b value");
            assertThat(underTest.getArg("licenses-approved")).contains(List.of("a value", "b value"));
            assertThat(testingLog.getCaptured()).contains("WARN: Key 'licenses-approved' does not accept more than one arguments.");

        } finally {
            DefaultLog.setInstance(null);
        }

    }

    @Test
    void setArgWithNullValueSetsFlagTest() {
        Option option = findOptionWithArgs(0);
        TestingUIOption mappedOption = testingUIOptionCollection.getMappedOption(option).get();
        underTest.setArg(mappedOption, null);
        assertThat(underTest.args()).containsExactly("--" + ArgumentTracker.extractKey(option), "--");
    }

    private Option findOptionWithArgs(int number) {
        Predicate<Option> filter;
        if (number <= 0) {
            filter = opt -> !opt.hasArg();
        } else if (number == 1) {
            filter = opt -> opt.hasArg() && ! opt.hasArgs();
        } else {
            filter = Option::hasArgs;
        }
        return Arrays.stream(Arg.values()).map(Arg::option).filter(filter).findAny().orElseThrow();
    }

    @Test
    void addArgTest() {
        Option option = findOptionWithArgs(2);
        TestingUIOption mappedOption = testingUIOptionCollection.getMappedOption(option).get();
        underTest.addArg(mappedOption, "foo");
        assertThat(underTest.getArg(mappedOption.keyValue())).contains(List.of("foo"));
        underTest.addArg(mappedOption, "bar");
        assertThat(underTest.getArg(mappedOption.keyValue())).contains(List.of("foo", "bar"));
    }

    @Test
    void setOverridesAddArgTest() {
        Option option = findOptionWithArgs(2);
        TestingUIOption mappedOption = testingUIOptionCollection.getMappedOption(option).get();
        underTest.addArg(mappedOption, "foo");
        assertThat(underTest.getArg(mappedOption.keyValue())).contains(List.of("foo"));
        underTest.addArg(mappedOption, "bar");
        assertThat(underTest.getArg(mappedOption.keyValue())).contains(List.of("foo", "bar"));
        underTest.setArg(mappedOption, "baz");
        assertThat(underTest.getArg(mappedOption.keyValue())).contains(List.of("baz"));
    }

    @Test
    void invalidAbstractOptionTest() {
        Option option = Option.builder().longOpt("notAValidOption").build();
        TestingUIOption invalidOption = new TestingUIOption.TestingUIOptionBuilder()
                .optionCollection(testingUIOptionCollection).option(option).build();
        underTest.addArg(invalidOption, "foo");
        assertThat(underTest.getArg(invalidOption.keyValue())).isEmpty();
    }

    @Test
    void applyTest() {
        Map<String, List<String>> result = new HashMap<>();
        underTest.addArg("licenses-approved", "fu");
        underTest.addArg("license-families-approved", "baz");
        underTest.addArg("license-families-approved", "bear");
        underTest.apply(result::put);
        assertThat(result.get("licenses-approved")).containsExactly("fu");
        assertThat(result.get("license-families-approved")).containsExactly("baz", "bear");
    }

    @Test
    void removeArgTest() {
        UIOption<?> uiOption = mock(UIOption.class);
        when(uiOption.keyValue()).thenReturn("license-families-approved");

        underTest.addArg("licenses-approved", "fu");
        underTest.addArg("license-families-approved", "baz");
        underTest.addArg("license-families-approved", "bear");
        assertThat(underTest.getArg("licenses-approved")).isPresent();
        underTest.removeArg("licenses-approved");
        assertThat(underTest.getArg("licenses-approved")).isNotPresent();
        assertThat(underTest.getArg("license-families-approved")).isPresent();
        underTest.removeArg(uiOption);
        assertThat(underTest.getArg("license-families-approved")).isNotPresent();
    }
}
