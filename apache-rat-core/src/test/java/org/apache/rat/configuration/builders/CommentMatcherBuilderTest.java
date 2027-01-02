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
package org.apache.rat.configuration.builders;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.apache.rat.Defaults;
import org.apache.rat.analysis.IHeaderMatcher;
import org.apache.rat.analysis.IHeaders;
import org.apache.rat.analysis.matchers.AbstractCommentMatcher;
import org.apache.rat.analysis.matchers.CopiedFromMatcher;
import org.apache.rat.analysis.matchers.OtherCopyrightMatcher;
import org.apache.rat.license.ILicense;
import org.apache.rat.license.LicenseSetFactory.LicenseFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests the builders of the matchers that read comments. */
class CommentMatcherBuilderTest {
    private static final String CONFIG = """
            <rat-config>
              <families><family id="CHECK" name="Possible third-party code"/></families>
              <licenses>
                <license family="CHECK" id="CHECK" name="Possible third-party code">
                  <all><spdx name="Apache-2.0"/>%s</all>
                </license>
              </licenses>
              <approved><family license_ref="CHECK"/></approved>
            </rat-config>
            """;
    private static final String APACHE = "// SPDX-License-Identifier: Apache-2.0\n";

    static Stream<Arguments> builders() {
        return Stream.of(Arguments.of(new CopiedFromBuilder().setIgnore("x").setId("foo"), CopiedFromMatcher.class),
                Arguments.of(new OtherCopyrightBuilder().setIgnore("x").setId("foo"), OtherCopyrightMatcher.class));
    }

    @ParameterizedTest
    @MethodSource("builders")
    void setsProperties(final IHeaderMatcher.Builder builder, final Class<?> expected) {
        IHeaderMatcher matcher = builder.build();
        assertThat(matcher).isInstanceOf(expected);
        assertThat(matcher.getId()).isEqualTo("foo");
        assertThat(((AbstractCommentMatcher) matcher).getIgnore()).isEqualTo("x");
    }

    @ParameterizedTest
    @CsvSource({
            "<copiedFrom ignore='Own'/>, // Copied from Example, // Copied from Own",
            "<otherCopyright ignore='Own'/>, // Copyright 2020 Example, // Copyright 2020 Own"
    })
    void extendsTheDefaults(final String element, final String found, final String ignored, @TempDir final Path folder) throws Exception {
        Path config = folder.resolve("config.xml");
        Files.writeString(config, CONFIG.formatted(element));
        assertThat(licenses(config, APACHE + found)).containsExactlyInAnyOrder("AL2.0", "CHECK");
        assertThat(licenses(config, APACHE + ignored)).containsExactly("AL2.0");
        assertThat(licenses(config, found)).as("a file without a license header stays unknown").isEmpty();
    }

    @Test
    void defaultsDoNotUseThem() {
        assertThat(licenses(null, APACHE + "// Copied from Example\n// Copyright 2020 Example")).containsExactly("AL2.0");
    }

    private static List<String> licenses(final Path config, final String text) {
        Defaults.Builder builder = Defaults.builder();
        if (config != null) {
            builder.add(config.toFile());
        }
        IHeaders headers = new IHeaders() {
            @Override
            public String raw() {
                return text;
            }

            @Override
            public String pruned() {
                return text.toLowerCase(Locale.ENGLISH).replaceAll("[^a-z0-9]", "");
            }
        };
        Collection<ILicense> licenses = builder.build().getLicenseSetFactory().getLicenses(LicenseFilter.APPROVED);
        List<String> result = licenses.stream().filter(license -> license.matches(headers)).map(ILicense::getId).toList();
        licenses.forEach(ILicense::reset);
        return result;
    }
}
