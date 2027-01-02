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
package org.apache.rat.analysis.matchers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;

import org.apache.rat.ConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CopiedFromMatcherTest {

    private static boolean matches(final String ignore, final String text) {
        return new CopiedFromMatcher(null, ignore).matches(AbstractMatcherTest.makeHeaders(text, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/** Copied from com.example.util.Strings. */",
            "/// This lib is ported from https://github.com/example/project.",
            "# Adapted from https://example.com/questions/1",
            "<!-- derived from example/project -->",
            "/** Copy from some-connector RowReader and do some change */",
            " * table type. So copy from OtherMetadata and made some change",
            "// Most of this was taken from the Example project",
            "// This is based on source code from the Example Project",
            "# Based on https://raw.githubusercontent.com/example/project/main/x.js",
            "# Based on MIT-licensed\n# https://gist.github.com/example/ab12",
            "/*\n  Forked from Example\n*/",
            "import os\ndef f():\n    \"\"\"Do it.\n    adapted from: https://example.com/a\n    \"\"\"",
    })
    void matchesSource(final String text) {
        assertThat(matches(null, text)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "String s = \"copied from Example\";",
            "// The value is copied from the input",
            "// Derived from each column",
            "# taken from the Dockerfile",
            "// The identity is derived from the URI plus a suffix",
            "// It is derived from the gui/dataset/model sections",
            "// The <To> class is derived from <From> class",
            "// Forked from \"\". The result is empty",
            "// Sorted based on the key",
            "// The implementation is based on Example",
            "// Based on this issue: https://github.com/example/project/issues/9",
            "-- COPY orders FROM Stdin",
            "// Based on https://example.com/documentation",
            "",
    })
    void doesNotMatchOtherText(final String text) {
        assertThat(matches(null, text)).isFalse();
    }

    @Test
    void ignoresSources() {
        String ignore = "github\\.com/apache/|org\\.apache\\.";
        assertThat(matches(ignore, "// Copied from https://github.com/apache/example")).isFalse();
        assertThat(matches(ignore, "// Copied from org.apache.example.Strings")).isFalse();
        assertThat(matches(ignore, "// Copied from org.apache.example.Strings\n\n// Copied from com.example.Strings")).isTrue();
    }

    @Test
    void rejectsInvalidExpression() {
        assertThatThrownBy(() -> new CopiedFromMatcher(null, "(")).isInstanceOf(ConfigurationException.class)
                .hasMessageContaining("'ignore' is not a valid regular expression");
    }

    @Test
    void handlesLongText() {
        String text = ("// copied " + "word ".repeat(70) + "\n").repeat(5000) + "// " + "copied from ".repeat(100_000);
        assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertThat(matches(null, text)).isFalse());
    }
}
