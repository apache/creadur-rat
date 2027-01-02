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

import org.apache.rat.analysis.matchers.OtherCopyrightMatcher;
import org.apache.rat.config.parameters.MatcherBuilder;

/**
 * A builder for the matcher that finds copyright lines of other owners.
 */
@MatcherBuilder(OtherCopyrightMatcher.class)
public class OtherCopyrightBuilder extends AbstractBuilder {
    /** The regular expression for the owners to ignore. May be {@code null}. */
    private String ignore;

    /**
     * Sets the owners to ignore.
     * @param ignore a regular expression for the owners to ignore.
     * @return this for chaining.
     */
    public OtherCopyrightBuilder setIgnore(final String ignore) {
        this.ignore = ignore;
        return this;
    }

    @Override
    public OtherCopyrightMatcher build() {
        return new OtherCopyrightMatcher(getId(), ignore);
    }

    @Override
    public String toString() {
        return String.format("OtherCopyrightBuilder: %s", ignore);
    }
}
