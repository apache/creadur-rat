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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.apache.rat.ConfigurationException;
import org.apache.rat.analysis.IHeaders;
import org.apache.rat.config.parameters.ComponentType;
import org.apache.rat.config.parameters.ConfigComponent;

/**
 * A matcher that looks for a name in the comments of a file, and can be told which names to ignore.
 */
public abstract class AbstractCommentMatcher extends AbstractHeaderMatcher {
    /** Longer lines are not read. They are rarely comments, and the limit bounds the work of the regular expressions. */
    private static final int MAX_LINE_LENGTH = 400;
    /** The start of a line comment, or of a further line in a block comment */
    private static final Pattern LINE_COMMENT = Pattern.compile("^\\s*(?://|/?\\*|#|--|;|%|<!--|~|!|\\.\\.|@?rem\\b|dnl\\b)",
            Pattern.CASE_INSENSITIVE);
    /** The start of a block comment */
    private static final Pattern BLOCK_START = Pattern.compile("^\\s*(?:/\\*|<!--)");
    /** The end of a block comment */
    private static final Pattern BLOCK_END = Pattern.compile("\\*/|-->");
    /** The quotes around a Python docstring */
    private static final Pattern DOCSTRING_QUOTES = Pattern.compile("\"{3}|'{3}");
    /** A line that is only found in Python, as other languages use the same quotes for strings */
    private static final Pattern PYTHON = Pattern.compile("^\\s*(?:def\\s.*:|class\\s.*:|import\\s[\\w., ]+|from\\s\\S+\\simport\\s.*)\\s*$",
            Pattern.MULTILINE);

    /** The names to ignore. May be null. */
    @ConfigComponent(type = ComponentType.PARAMETER, desc = "A regular expression for the names to ignore (not case sensitive)")
    private final String ignore;
    /** The compiled pattern from {@link #ignore}. May be null. */
    private final Pattern ignorePattern;

    /**
     * Constructs the matcher.
     *
     * @param id the id for the matcher. May be null.
     * @param ignore a regular expression for the names to ignore. May be null.
     */
    protected AbstractCommentMatcher(final String id, final String ignore) {
        super(id);
        this.ignore = ignore;
        try {
            this.ignorePattern = StringUtils.isBlank(ignore) ? null : Pattern.compile(ignore, Pattern.CASE_INSENSITIVE);
        } catch (IllegalArgumentException e) {
            throw new ConfigurationException(String.format("'ignore' is not a valid regular expression: '%s'", ignore), e);
        }
    }

    /**
     * Gets the regular expression for the names to ignore.
     * @return the regular expression or {@code null} if not set
     */
    public String getIgnore() {
        return ignore;
    }

    /**
     * Finds the name in a comment.
     *
     * @param comment a line of a comment.
     * @param next the line after it if that is a comment too, otherwise an empty string.
     * @return the name or {@code null} if there is none.
     */
    protected abstract String findName(String comment, String next);

    @Override
    public boolean matches(final IHeaders headers) {
        List<String> comments = comments(headers.raw());
        for (int i = 0; i < comments.size(); i++) {
            String comment = comments.get(i);
            if (!comment.isEmpty()) {
                String name = findName(comment, i + 1 < comments.size() ? comments.get(i + 1) : "");
                if (name != null && (ignorePattern == null || !ignorePattern.matcher(name).find())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Gets the lines of the text, with an empty string in place of each line that is not a comment.
     *
     * @param text the text to read.
     * @return one string for each line.
     */
    private static List<String> comments(final String text) {
        List<String> result = new ArrayList<>();
        boolean python = PYTHON.matcher(text).find();
        boolean inBlock = false;
        boolean inDocstring = false;
        for (String line : text.lines().toList()) {
            boolean readable = line.length() <= MAX_LINE_LENGTH;
            long quotes = python ? DOCSTRING_QUOTES.matcher(line).results().count() : 0;
            inBlock |= BLOCK_START.matcher(line).find();
            boolean comment = inBlock || inDocstring || quotes > 0 || LINE_COMMENT.matcher(line).find();
            result.add(comment && readable ? line : "");
            inDocstring ^= quotes % 2 == 1;
            inBlock &= !BLOCK_END.matcher(line).find();
        }
        return result;
    }
}
