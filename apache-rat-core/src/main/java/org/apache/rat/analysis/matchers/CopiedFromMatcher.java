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
 * Matches a file with a comment that says the code came from somewhere else.<br>
 * <br>
 * Examples of comments that match:
 * <ul>
 * <li>Copied from com.example.util.Strings</li>
 * <li>This is ported from https://github.com/example/project</li>
 * <li>Based on source code from the Example project</li>
 * </ul>
 */
@ConfigComponent(type = ComponentType.MATCHER, name = "copiedFrom",
        desc = "A matcher that matches a comment that says the code was copied, adapted, ported or derived from a source, " +
                "unless 'ignore' matches the source. The source can be a URL, a Java package, a repository or a name.")
public final class CopiedFromMatcher extends AbstractCommentMatcher {
    /** A source this short may continue on the next line */
    private static final int SHORT_SOURCE = 25;
    /** "copied from" and similar phrases, with up to three words in between. The rest of the line is the source. */
    private static final Pattern COPIED = Pattern.compile("\\b(?:copied|copy|copy-?pasted|adapted|borrowed|ported|taken|derived|" +
            "forked|lifted|backported)\\b(?:\\s+(?!from\\b)[\\w,()/-]+){0,3}\\s+from\\b:?\\s*(.*)", Pattern.CASE_INSENSITIVE);
    /** "based on source code from" and similar phrases */
    private static final Pattern BASED_ON_CODE = Pattern.compile("\\bbased\\s+(?:up)?on\\s+(?:(?:the|some|source|original|public|domain)\\s+)*" +
            "code\\s+(?:of|from|in|at)\\b:?\\s*(.*)", Pattern.CASE_INSENSITIVE);
    /** "based on" alone is too common, so it needs a link to hosted code */
    private static final Pattern BASED_ON = Pattern.compile("\\bbased\\s+(?:up)?on\\b(.*)", Pattern.CASE_INSENSITIVE);
    /** A link to hosted code, but not to an issue or a pull request */
    private static final Pattern HOSTED_CODE = Pattern.compile("\\b(?:(?:gist\\.)?(?:github|gitlab|bitbucket)\\.(?:com|org)|" +
            "raw\\.githubusercontent\\.com)/[\\w.-]+/[\\w.-]+(?!\\S*/(?:issues|pull|discussions)/)", Pattern.CASE_INSENSITIVE);
    /** A source: a URL, a Java package, a repository such as owner/name, a name with a hyphen, or a capitalized name */
    private static final Pattern SOURCE = Pattern.compile("(?:\\bhttps?://|\\bwww\\.|\\b(?:github|gitlab|bitbucket)\\.(?:com|org)/)\\S+|" +
            "\\b(?:org|com|io|net|edu|scala|javax?|sun)(?:\\.\\w+){2,}|" +
            "^[\\s\"'(]*(?:(?:the|an?|official|original)\\s+)*(?:(?=[\\w-]{5,}/|[\\w-]+/[\\w-]{5})[A-Za-z][\\w-]+/[A-Za-z][\\w-]+\\b(?!/)|[a-z]+-[a-z]+|" +
            "[A-Z][\\w+-]*[a-z][\\w+-]*)(?:\\s+[A-Z][\\w+-]*)*");
    /** Capitalized words and names with a hyphen that do not name a source */
    private static final Pattern NOT_A_SOURCE = Pattern.compile("^\\W*(?:(?:the|an?|official|original)\\s+)*(?:" +
            "this|that|these|those|each|it|its|all|any|no|java|python|javascript|json|yaml|xml|html|http|sql|docker|dockerfile|" +
            "uri|url|id|user|base|object|string|class|config|configuration|table|column|row|key|value|parent|child|" +
            "input|output|response|request|source|target|section|figure|[a-z]+-(?:only|level|side|in|based|specific)" +
            ")\\b(?![./-])", Pattern.CASE_INSENSITIVE);
    /** The comment characters at the start of a line */
    private static final Pattern LEADING_MARKS = Pattern.compile("^[\\s/*#;%~|!-]+");

    /**
     * Constructs the matcher.
     *
     * @param id the id for the matcher. May be null.
     * @param ignore a regular expression for the sources to ignore. May be null.
     */
    public CopiedFromMatcher(final String id, final String ignore) {
        super(id, ignore);
    }

    @Override
    protected String findName(final String comment, final String next) {
        String source = find(COPIED, comment, next, SOURCE);
        if (source == null) {
            source = find(BASED_ON_CODE, comment, next, SOURCE);
        }
        if (source == null) {
            source = find(BASED_ON, comment, next, HOSTED_CODE);
        }
        return source == null || NOT_A_SOURCE.matcher(source).find() ? null : source;
    }

    /**
     * Finds the source after a phrase.
     *
     * @param phrase the pattern for the phrase. Its first group is the text after the phrase.
     * @param comment the line to search.
     * @param next the line after it.
     * @param sourcePattern the pattern for the source.
     * @return the source or {@code null} if there is none.
     */
    private static String find(final Pattern phrase, final String comment, final String next, final Pattern sourcePattern) {
        Matcher matcher = phrase.matcher(comment);
        // COPY ... FROM is SQL
        if (!matcher.find() || matcher.group().startsWith("COPY")) {
            return null;
        }
        String text = matcher.group(1);
        if (text.length() < SHORT_SOURCE) {
            text += " " + LEADING_MARKS.matcher(next).replaceFirst("");
        }
        Matcher source = sourcePattern.matcher(text);
        return source.find() ? source.group() : null;
    }
}
