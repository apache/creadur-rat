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
package org.apache.rat.analysis.license;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.apache.rat.analysis.HeaderCheckWorker;
import org.apache.rat.analysis.IHeaders;
import org.apache.rat.license.ILicense;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

public class EUPLLicenseTest extends AbstractLicenseTest {
    private static final String FAMILY = "EUPL";
    private static final List<String> VERSIONS = List.of("1.0", "1.1", "1.2");

    private static Arguments version(final String version, final String[]... otherTargets) {
        List<String[]> targets = new ArrayList<>(List.of(otherTargets));
        targets.add(new String[] { "notice", "Licensed under the EUPL V." + version });
        targets.add(new String[] { "notice-version", "Licensed under the EUPL, Version " + version });
        targets.add(new String[] { "full-name", "Licensed under the European Union Public Licence (EUPL), version " + version });
        targets.add(new String[] { "full-name-v", "Licensed under the European Union Public Licence (EUPL), v " + version });
        targets.add(new String[] { "notice-number", "Licensed under the EUPL " + version + " or later" });
        targets.add(new String[] { "full-name-number", "Licensed under the European Union Public Licence (EUPL) " + version });
        targets.add(new String[] { "spdx-space", "SPDX-License-Identifier: EUPL-" + version });
        targets.add(new String[] { "spdx-tab", "SPDX-License-Identifier:\tEUPL-" + version });
        targets.add(new String[] { "notice-and-spdx",
                "Licensed under the EUPL\nSPDX-License-Identifier: EUPL-" + version });
        return Arguments.of("EUPL-" + version, FAMILY, "European Union Public Licence " + version, null,
                targets.toArray(new String[0][]));
    }

    public static Stream<Arguments> parameterProvider() {
        return Stream.of(version("1.0"), version("1.1"), version("1.2",
                // the notice prescribed by the text of version 1.2
                new String[] { "notice-without-version", "Licensed under the EUPL" },
                new String[] { "full-name-without-version", "Licensed under the European Union Public Licence (EUPL)" },
                // the source file header used by European Commission projects
                new String[] { "header",
                        "Licensed under the EUPL, Version 1.2 or \u2013 as soon they will be approved by the "
                                + "European Commission - subsequent versions of the EUPL (the \"Licence\"); "
                                + "You may not use this work except in compliance with the Licence." }));
    }

    @ParameterizedTest
    @MethodSource("parameterProvider")
    void onlyOneVersionIsMatched(final String id, final String family, final String name, final String notes,
            final String[][] targets) throws IOException {
        for (String[] target : targets) {
            assertThat(matchedIds(target[1])).as(target[0]).containsExactly(id);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "The EUPL is a copyleft licence published by the European Commission.",
            "This tool can report files under the European Union Public Licence.",
            "This tool can report files under the European Union Public Licence (EUPL), version 1.2." })
    void mentionIsNotMatched(final String text) throws IOException {
        assertThat(matchedIds(text)).isEmpty();
    }

    private List<String> matchedIds(final String text) throws IOException {
        List<String> result = new ArrayList<>();
        for (String version : VERSIONS) {
            ILicense license = extractCategory(FAMILY, "EUPL-" + version);
            try (BufferedReader in = new BufferedReader(new StringReader(text))) {
                IHeaders headers = HeaderCheckWorker.readHeader(in,
                        HeaderCheckWorker.DEFAULT_NUMBER_OF_RETAINED_HEADER_LINES);
                if (license.matches(headers)) {
                    result.add(license.getId());
                }
            } finally {
                license.reset();
            }
        }
        return result;
    }
}
