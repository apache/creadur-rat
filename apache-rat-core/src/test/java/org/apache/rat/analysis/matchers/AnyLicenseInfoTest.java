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

import org.apache.rat.license.AnyLicenseInfo;
import org.apache.rat.license.ConjunctiveLicenseSet;
import org.apache.rat.license.DisjunctiveLicenseSet;
import org.apache.rat.license.SimpleAnyLicenseInfo;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link AnyLicenseInfo} implementations.
 */
public class AnyLicenseInfoTest {

    @Test
    public void testSimpleAnyLicenseInfo() {
        AnyLicenseInfo apache2 = new SimpleAnyLicenseInfo("Apache-2.0");
        assertThat(apache2.matches("Apache-2.0")).isTrue();
        assertThat(apache2.matches("Apache-1.1")).isFalse();
        assertThat(apache2.matches("Apache-2.1")).isFalse();

        AnyLicenseInfo apache2OrLater = new SimpleAnyLicenseInfo("Apache-2.0-or-later");
        assertThat(apache2OrLater.matches("Apache-2.0")).isTrue();
        assertThat(apache2OrLater.matches("Apache-2.1")).isTrue();
        assertThat(apache2OrLater.matches("Apache-2.2")).isTrue();
        assertThat(apache2OrLater.matches("Apache-1.1")).isFalse();

        AnyLicenseInfo otherOrLater = new SimpleAnyLicenseInfo("Apache-2.1-or-later");
        assertThat(otherOrLater.matches("Apache-2.1")).isTrue();
        assertThat(otherOrLater.matches("Apache-2.2")).isTrue();
        assertThat(otherOrLater.matches("Apache-2.0")).isFalse();
    }

    @Test
    public void testDisjunctiveLicenseSet() {
        AnyLicenseInfo orSet = new DisjunctiveLicenseSet(
                new SimpleAnyLicenseInfo("Apache-2.0"),
                new SimpleAnyLicenseInfo("MIT")
        );

        assertThat(orSet.matches("Apache-2.0")).isTrue();
        assertThat(orSet.matches("MIT")).isTrue();
        assertThat(orSet.matches("GPL-3.0")).isFalse();
    }

    @Test
    public void testConjunctiveLicenseSet() {
        // This is a bit tricky with just IDs, but let's test the logic
        // Note: conjunctive usually means the document must satisfy ALL.
        // In our implementation, it's matching the SAME spdxId against multiple info objects.
        // Since one ID can't be two things at once (unless they overlap),
        // this is mostly for testing the logic structure.
        AnyLicenseInfo andSet = new ConjunctiveLicenseSet(
                new SimpleAnyLicenseInfo("Apache-2.0"),
                new SimpleAnyLicenseInfo("Apache-2.0")
        );

        assertThat(andSet.matches("Apache-2.0")).isTrue();
        assertThat(andSet.matches("MIT")).isFalse();
    }
}
