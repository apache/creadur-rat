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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.rat.config.parameters.ComponentType;
import org.apache.rat.config.parameters.ConfigComponent;

/**
 * Matches a file with a copyright line for anyone except the owners to ignore.
 * The {@link CopyrightMatcher} looks for one known owner, while this matcher looks for all others.
 */
@ConfigComponent(type = ComponentType.MATCHER, name = "otherCopyright",
        desc = "A matcher that matches a copyright line in a comment, unless 'ignore' matches its owner. " +
                "Used with a matcher for the license header of the project it finds files that may come from somewhere else.")
public final class OtherCopyrightMatcher extends AbstractCommentMatcher {
    /** The ways to write the copyright symbol */
    private static final String SYMBOL = "(?:\\(c\\)|©|&copy;)";
    /** A copyright line: the word with a symbol or a year, or a symbol with a year. The rest of the line is the owner. */
    private static final Pattern COPYRIGHT = Pattern.compile("(?:\\bcopyright\\b[\\s:]*(?:" + SYMBOL + "|\\d{4})|" +
            SYMBOL + "\\s*(?:copyright\\s*)?\\d{4})(.*)", Pattern.CASE_INSENSITIVE);
    /** Text that follows a copyright symbol or year without naming an owner */
    private static final Pattern NO_OWNER = Pattern.compile("\\b(?:all rights reserved|present|copyright|by)\\b|https?://\\S+",
            Pattern.CASE_INSENSITIVE);
    /** An owner has at least two letters in a row */
    private static final Pattern OWNER = Pattern.compile("\\p{L}{2}");

    /**
     * Constructs the matcher.
     *
     * @param id the id for the matcher. May be null.
     * @param ignore a regular expression for the owners to ignore. May be null.
     */
    public OtherCopyrightMatcher(final String id, final String ignore) {
        super(id, ignore);
    }

    @Override
    protected String findName(final String comment, final String next) {
        Matcher matcher = COPYRIGHT.matcher(comment);
        if (matcher.find()) {
            String owner = NO_OWNER.matcher(matcher.group(1)).replaceAll(" ");
            return OWNER.matcher(owner).find() ? owner : null;
        }
        return null;
    }
}
