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
package org.apache.rat.testhelpers.data;

import java.util.Collections;
import java.util.List;

import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.rat.commandline.Arg;
import org.junit.jupiter.api.Test;


import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests for the TestData.
 */
class TestDataTest {
    @Test
    void verifyEmptyNameInvalid() {
        assertThatThrownBy(() -> new TestData("", List.of(ImmutablePair.nullPair()), x -> {}, y -> {}))
                .hasMessageContaining("The command line option and the suffix may not both be empty");
    }

    @Test
    void verifyNullSuffixInvalid() {
        assertThatThrownBy(() -> new TestData(null, List.of(ImmutablePair.of(Arg.DRY_RUN.option(), null)), x -> {}, y -> {}))
                .hasMessageContaining("suffix must not be null");
    }

    @Test
    void verifySuffixWithSlashInvalid() {
        assertThatThrownBy(() -> new TestData("test/Suffix", List.of(ImmutablePair.of(Arg.DRY_RUN.option(), null)), x -> {}, y -> {}))
                .hasMessageContaining("suffix must not contain '/' or '\\', use camel case instead");

        assertThatThrownBy(() -> new TestData("test\\Suffix", List.of(ImmutablePair.of(Arg.DRY_RUN.option(), null)), x -> {}, y -> {}))
                .hasMessageContaining("suffix must not contain '/' or '\\', use camel case instead");
    }

    @Test
    void verifyNullCommandLineInvalid() {
        assertThatThrownBy(() -> new TestData("testing", null, x -> {
        }, y -> {
        }))
                .hasMessageContaining("commandLine must not be null");
    }

    @Test
    void verifyEmptyCommandLineInvalid() {
        assertThatThrownBy(() -> new TestData("testing", Collections.emptyList(), x -> {
        }, y -> {
        }))
                .hasMessageContaining("commandLine may not be empty but may contain an ImmutablePair.nullPair()");
    }

    @Test
    void verifyNullSetupFilesInvalid() {
        assertThatThrownBy(() -> new TestData("testing", List.of(ImmutablePair.of(Arg.DRY_RUN.option(), null)), null, y -> {}))
                .hasMessageContaining("setupFiles must not be null");
    }

    @Test
    void verifyNullValidatorInvalid() {
        assertThatThrownBy(() -> new TestData("testing", List.of(ImmutablePair.of(Arg.DRY_RUN.option(), null)), x -> {
        }, null))
                .hasMessageContaining("validator must not be null");
    }
}
