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

import java.util.Arrays;
import java.util.List;

/**
 * Represents a conjunctive (AND) set of license information.
 */
public class ConjunctiveLicenseSet implements AnyLicenseInfo {

    /**
     * List of license infos to AND-compare against.
     */
    private final List<AnyLicenseInfo> components;

    /**
     * Construct from given license parts.
     * @param components license components.
     */
    public ConjunctiveLicenseSet(final AnyLicenseInfo... components) {
        if (components == null || components.length == 0) {
            throw new IllegalArgumentException("At least one component is required.");
        }
        this.components = Arrays.asList(components);
    }

    @Override
    public boolean matches(final String spdxId) {
        for (AnyLicenseInfo component : components) {
            if (!component.matches(spdxId)) {
                return false;
            }
        }
        return true;
    }
}
