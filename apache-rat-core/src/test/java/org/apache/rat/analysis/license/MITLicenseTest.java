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

public class MITLicenseTest extends AbstractLicenseTest {
    private static final String id = "MIT";
    private static final String name = "The MIT License";
    private static final String[][] targets = { { "fulltext",
            "Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \\\"Software\\\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE." },
            { "spdx-tab", "SPDX-License-Identifier:\tMIT" }, { "spdx-space", "SPDX-License-Identifier: MIT" },
            // RAT-47
            { "scriptaculous",
                    """
                    // script.aculo.us is freely distributable under the terms of an MIT-style license.
                    // For details, see the script.aculo.us web site: http://script.aculo.us/
                    """ },
            // RAT-48
            { "prototype",
                    """
                     *  Prototype is freely distributable under the terms of an MIT-style license.
                     *  For details, see the Prototype web site: http://prototype.conio.net/
                    """ }, };

    public static Stream<Arguments> parameterProvider() {
        return Stream.of(Arguments.of(id, id, name, null, targets));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "This widget replaces an older one that was released under an MIT-style license.",
            "Is this file freely distributable? An MIT-style license would allow that.",
            "Bundles Foo, which is freely distributable under the terms of an MIT-style license.",
            "No part of this file is freely distributable under the terms of an MIT-style license." })
    void mentionOfMitStyleLicenseIsNotMatched(final String text) throws IOException {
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
