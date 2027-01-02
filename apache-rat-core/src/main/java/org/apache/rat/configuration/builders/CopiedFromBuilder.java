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

import org.apache.rat.analysis.matchers.CopiedFromMatcher;
import org.apache.rat.config.parameters.MatcherBuilder;

/**
 * A builder for the matcher that finds comments about copied code.
 */
@MatcherBuilder(CopiedFromMatcher.class)
public class CopiedFromBuilder extends AbstractBuilder {
    /** The regular expression for the sources to ignore. May be {@code null}. */
    private String ignore;

    /**
     * Sets the sources to ignore.
     * @param ignore a regular expression for the sources to ignore.
     * @return this for chaining.
     */
    public CopiedFromBuilder setIgnore(final String ignore) {
        this.ignore = ignore;
        return this;
    }

    @Override
    public CopiedFromMatcher build() {
        return new CopiedFromMatcher(getId(), ignore);
    }

    @Override
    public String toString() {
        return String.format("CopiedFromBuilder: %s", ignore);
    }
}
