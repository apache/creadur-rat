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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OtherCopyrightMatcherTest {

    private static boolean matches(final String ignore, final String text) {
        return new OtherCopyrightMatcher(null, ignore).matches(AbstractMatcherTest.makeHeaders(text, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "// Copyright 2020 Example Inc.",
            " * Copyright (C) 2018-2020 Example Group Holding Ltd",
            "# (c) 2020 by Jane Doe",
            "/*\n  © 2020 Jos\u00e9\n*/",
            "// Copyright: 2020, Example. All rights reserved.",
    })
    void matchesOwner(final String text) {
        assertThat(matches(null, text)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "String s = \"Copyright 2020 Example\";",
            "// See the NOTICE file for information regarding copyright ownership",
            "// Copyright 2020 - present. All rights reserved.",
            "// (c) the third case",
            "// Copyright 2020",
    })
    void doesNotMatchOtherText(final String text) {
        assertThat(matches(null, text)).isFalse();
    }

    @Test
    void ignoresOwners() {
        String ignore = "Apache Software Foundation";
        assertThat(matches(ignore, "// Copyright 2020 The Apache Software Foundation")).isFalse();
        assertThat(matches(ignore, "// Copyright 2020 The Apache Software Foundation\n// Copyright 2019 Example")).isTrue();
    }
}
