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
import java.util.stream.Stream;

import org.apache.rat.analysis.HeaderCheckWorker;
import org.apache.rat.analysis.IHeaders;
import org.apache.rat.license.ILicense;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

public class EUPLLicenseTest extends AbstractLicenseTest {
    private static final String id = "EUPL";
    private static final String name = "European Union Public Licence";
    private static final String[][] targets = {
            // the notices prescribed by the licence texts of 1.0, 1.1 and 1.2
            { "notice-1.0", "Licensed under the EUPL V.1.0" },
            { "notice-1.1", "Licensed under the EUPL V.1.1" },
            { "notice-1.2", "Licensed under the EUPL" },
            // the source file header used by European Commission projects
            { "header-1.2",
                    "Licensed under the EUPL, Version 1.2 or \u2013 as soon they will be approved by the "
                            + "European Commission - subsequent versions of the EUPL (the \"Licence\"); "
                            + "You may not use this work except in compliance with the Licence." },
            { "full-name", "Licensed under the European Union Public Licence (EUPL), version 1.2" },
            { "spdx-1.0", "SPDX-License-Identifier: EUPL-1.0" },
            { "spdx-1.1", "SPDX-License-Identifier: EUPL-1.1" },
            { "spdx-1.2", "SPDX-License-Identifier: EUPL-1.2" },
            { "spdx-tab", "SPDX-License-Identifier:\tEUPL-1.2" } };

    public static Stream<Arguments> parameterProvider() {
        return Stream.of(Arguments.of(id, id, name, null, targets));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "The EUPL is a copyleft licence published by the European Commission.",
            "This tool can report files under the European Union Public Licence.",
            "This tool can report files under the European Union Public Licence (EUPL), version 1.2." })
    void mentionIsNotMatched(final String text) throws IOException {
        ILicense license = extractCategory(id, id);
        try (BufferedReader in = new BufferedReader(new StringReader(text))) {
            IHeaders headers = HeaderCheckWorker.readHeader(in,
                    HeaderCheckWorker.DEFAULT_NUMBER_OF_RETAINED_HEADER_LINES);
            assertThat(license.matches(headers)).isFalse();
        } finally {
            license.reset();
        }
    }
}
