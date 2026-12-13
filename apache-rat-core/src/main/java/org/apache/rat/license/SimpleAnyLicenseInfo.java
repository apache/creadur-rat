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
package org.apache.rat.license;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A simple implementation of {@link AnyLicenseInfo} representing a single SPDX ID.
 * It supports basic version matching for patterns like "ID-or-later".
 * @param spdxId SPDX license id.
 */
public record SimpleAnyLicenseInfo(String spdxId) implements AnyLicenseInfo {

    /**
     * Suffix to indicate SPDX license OR-LATER.
     */
    private static final String OR_LATER_SUFFIX = "-or-later";
    /**
     * Regular expression for version numbers.
     */
    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+(\\.\\d+)*)");

    /**
     * Constructor for a SPDX license id.
     * @param spdxId SPDX license id.
     */
    public SimpleAnyLicenseInfo(final String spdxId) {
        this.spdxId = Objects.requireNonNull(spdxId, "spdxId is required");
    }

    @Override
    public boolean matches(final String otherSpdxId) {
        if (spdxId.equals(otherSpdxId)) {
            return true;
        }

        if (spdxId.endsWith(OR_LATER_SUFFIX)) {
            String baseId = spdxId.substring(0, spdxId.length() - OR_LATER_SUFFIX.length());
            return matchesVersion(baseId, otherSpdxId, true);
        }

        if (otherSpdxId.endsWith(OR_LATER_SUFFIX)) {
            String baseId = otherSpdxId.substring(0, otherSpdxId.length() - OR_LATER_SUFFIX.length());
            return matchesVersion(baseId, spdxId, false);
        }

        return false;
    }

    private boolean matchesVersion(final String baseId, final String otherId, final boolean isOrLater) {
        // First, ensure they share the same prefix before the version part
        // e.g. Apache-2.0 and Apache-2.1 share "Apache-"
        String baseName = baseId.replaceAll(VERSION_PATTERN.pattern(), "");
        String otherName = otherId.replaceAll(VERSION_PATTERN.pattern(), "");

        if (!baseName.equals(otherName)) {
            return false;
        }

        Matcher baseMatcher = VERSION_PATTERN.matcher(baseId);
        Matcher otherMatcher = VERSION_PATTERN.matcher(otherId);

        if (baseMatcher.find() && otherMatcher.find()) {
            String baseVer = baseMatcher.group();
            String otherVer = otherMatcher.group();
            int comparison = compareVersions(baseVer, otherVer);

            return isOrLater ? comparison <= 0 : comparison >= 0;
        }

        return false;
    }

    private int compareVersions(final String v1, final String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");
        int length = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < length; i++) {
            int num1 = i < parts1.length ? Integer.parseInt(parts1[i]) : 0;
            int num2 = i < parts2.length ? Integer.parseInt(parts2[i]) : 0;
            if (num1 < num2) {
                return -1;
            }
            if (num1 > num2) {
                return 1;
            }
        }
        return 0;
    }
}
