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

import org.apache.rat.Defaults;
import org.apache.rat.analysis.HeaderCheckWorker;
import org.apache.rat.analysis.IHeaders;
import org.apache.rat.license.ILicense;
import org.apache.rat.license.LicenseSetFactory.LicenseFilter;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the notices that the GNU Library, Lesser and Affero licenses prescribe for source files, and their SPDX identifiers.
 */
public class LGPLLicenseTest extends AbstractLicenseTest {

    private static Arguments license(final String family, final String version, final String name, final String... notices) {
        String id = family + "-" + version;
        List<String[]> targets = new ArrayList<>();
        for (String notice : notices) {
            targets.add(new String[] {"notice " + targets.size(), notice});
        }
        for (String suffix : List.of("", "-only", "-or-later", "+")) {
            targets.add(new String[] {"spdx-space" + suffix, "SPDX-License-Identifier: " + id + suffix});
            targets.add(new String[] {"spdx-tab" + suffix, "SPDX-License-Identifier:\t" + id + suffix});
        }
        return Arguments.of(id, family, name, null, targets.toArray(new String[0][]));
    }

    public static Stream<Arguments> parameterProvider() {
        return Stream.of(
                license("LGPL", "2.0", "GNU Library General Public License V2.0", """
                        This library is free software; you can redistribute it and/or
                        modify it under the terms of the GNU Library General Public
                        License as published by the Free Software Foundation; either
                        version 2 of the License, or (at your option) any later version.""", """
                        This library is free software; you can redistribute it and/or
                        modify it under the terms of the GNU Lesser General Public
                        License as published by the Free Software Foundation; either
                        version 2 of the License, or (at your option) any later version.""", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Library General Public License,
                        version 2, as published by the Free Software Foundation.""", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Lesser General Public License,
                        version 2, as published by the Free Software Foundation."""),
                license("LGPL", "2.1", "GNU Lesser General Public License V2.1", """
                        This library is free software; you can redistribute it and/or
                        modify it under the terms of the GNU Lesser General Public
                        License as published by the Free Software Foundation; either
                        version 2.1 of the License, or (at your option) any later version.""", """
                        This library is free software; you can redistribute it and/or
                        modify it under the terms of the GNU Lesser General Public
                        License as published by the Free Software Foundation;
                        version 2.1 of the License.""", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Lesser General Public License,
                        version 2.1, as published by the Free Software Foundation."""),
                license("LGPL", "3.0", "GNU Lesser General Public License V3.0", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Lesser General Public License as published by
                        the Free Software Foundation, either version 3 of the License, or
                        (at your option) any later version.""", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Lesser General Public License,
                        version 3, as published by the Free Software Foundation."""),
                license("AGPL", "3.0", "GNU Affero General Public License V3.0", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Affero General Public License as published by
                        the Free Software Foundation, either version 3 of the License, or
                        (at your option) any later version.""", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Affero General Public License as published by
                        the Free Software Foundation, version 3 of the License.""", """
                        This program is free software: you can redistribute it and/or modify
                        it under the terms of the GNU Affero General Public License,
                        version 3, as published by the Free Software Foundation."""));
    }

    @ParameterizedTest
    @MethodSource("parameterProvider")
    void onlyOneLicenseIsMatched(final String id, final String family, final String name, final String notes,
            final String[][] targets) throws IOException {
        for (String[] target : targets) {
            assertThat(matchedIds(target[1])).as(target[0]).containsExactly(id);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "This tool can report files under the GNU Lesser General Public License, version 2.1.",
            "Do not copy code from LGPL or AGPL projects.",
            "SPDX-License-Identifier: LGPL-2.2-only" })
    void otherTextIsNotMatched(final String text) throws IOException {
        assertThat(matchedIds(text)).isEmpty();
    }

    private static List<String> matchedIds(final String text) throws IOException {
        List<String> result = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new StringReader(text))) {
            IHeaders headers = HeaderCheckWorker.readHeader(in, HeaderCheckWorker.DEFAULT_NUMBER_OF_RETAINED_HEADER_LINES);
            for (ILicense license : Defaults.builder().build().getLicenseSetFactory().getLicenses(LicenseFilter.ALL)) {
                try {
                    if (license.matches(headers)) {
                        result.add(license.getId());
                    }
                } finally {
                    license.reset();
                }
            }
        }
        return result;
    }
}
