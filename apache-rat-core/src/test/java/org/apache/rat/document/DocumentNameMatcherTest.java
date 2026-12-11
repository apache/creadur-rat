/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.rat.document;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.apache.commons.io.filefilter.NameFileFilter;
import org.apache.rat.config.exclusion.ExclusionUtils;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.codehaus.plexus.util.MatchPatterns;

import static org.assertj.core.api.Assertions.assertThat;
import static org.apache.rat.document.DocumentNameMatcher.MATCHES_ALL;
import static org.apache.rat.document.DocumentNameMatcher.MATCHES_NONE;

public class DocumentNameMatcherTest {
    private final static DocumentNameMatcher TRUE = new DocumentNameMatcher("T", (Predicate<DocumentName>)name -> true);
    private final static DocumentNameMatcher FALSE = new DocumentNameMatcher("F", (Predicate<DocumentName>)name -> false);
    private final static DocumentNameMatcher SOME = new DocumentNameMatcher("X", (Predicate<DocumentName>)name -> false);

    public static String processDecompose(DocumentNameMatcher matcher, DocumentName candidate) {
        StringBuilder sb = new StringBuilder();
        matcher.decompose(candidate).forEach(s -> sb.append(s).append("\n"));
        return sb.toString();
    }

    /**
     * Produces a file called "testName" in the base directory of each FsInfo in Unix, Windows, and OSX.
     *
     * @return the list of documents.
     */
    private static List<DocumentName> testDocuments() {
        List<DocumentName> args = new ArrayList<>();
        for (DocumentName.FSInfo fsInfo : FSInfoTest.TEST_SUITE) {
            args.add(DocumentName.builder(fsInfo).setName("testName").setBaseName(fsInfo.dirSeparator()).build());
        }
        return args;
    }

    @ParameterizedTest
    @MethodSource("testDocuments")
    void orTest(DocumentName testName) {
        assertThat(DocumentNameMatcher.or(TRUE, FALSE).matches(testName)).as("T,F").isTrue();
        assertThat(DocumentNameMatcher.or(FALSE, TRUE).matches(testName)).as("F,T").isTrue();
        assertThat(DocumentNameMatcher.or(TRUE, TRUE).matches(testName)).as("T,T").isTrue();
        assertThat(DocumentNameMatcher.or(FALSE, FALSE).matches(testName)).as("F,F").isFalse();
    }

    @ParameterizedTest
    @MethodSource("testDocuments")
    void andTest(DocumentName testName) {
        assertThat(DocumentNameMatcher.and(TRUE, FALSE).matches(testName)).as("T,F").isFalse();
        assertThat(DocumentNameMatcher.and(FALSE, TRUE).matches(testName)).as("F,T").isFalse();
        assertThat(DocumentNameMatcher.and(TRUE, TRUE).matches(testName)).as("T,T").isTrue();
        assertThat(DocumentNameMatcher.and(FALSE, FALSE).matches(testName)).as("F,F").isFalse();
    }

    @ParameterizedTest
    @MethodSource("testDocuments")
    void matcherSetTest(DocumentName testName) {
        assertThat(DocumentNameMatcher.matcherSet(TRUE, FALSE).matches(testName)).as("T,F").isTrue();
        assertThat(DocumentNameMatcher.matcherSet(FALSE, TRUE).matches(testName)).as("F,T").isFalse();
        assertThat(DocumentNameMatcher.matcherSet(TRUE, TRUE).matches(testName)).as("T,T").isTrue();
        assertThat(DocumentNameMatcher.matcherSet(FALSE, FALSE).matches(testName)).as("F,F").isTrue();

        assertThat(DocumentNameMatcher.matcherSet(MATCHES_ALL, MATCHES_ALL)).as("All,All").isEqualTo(MATCHES_ALL);
        assertThat(DocumentNameMatcher.matcherSet(MATCHES_ALL, MATCHES_NONE)).as("All,None").isEqualTo(MATCHES_ALL);
        assertThat(DocumentNameMatcher.matcherSet(MATCHES_ALL, SOME)).as("All,X").isEqualTo(MATCHES_ALL);

        assertThat(DocumentNameMatcher.matcherSet(MATCHES_NONE, MATCHES_ALL)).as("None,All").isEqualTo(MATCHES_NONE);
        assertThat(DocumentNameMatcher.matcherSet(MATCHES_NONE, MATCHES_NONE)).as("None,None").isEqualTo(MATCHES_ALL);
        assertThat(DocumentNameMatcher.matcherSet(MATCHES_NONE, SOME).toString()).as("None,X").isEqualTo("not(X)");

        assertThat(DocumentNameMatcher.matcherSet(SOME, MATCHES_ALL).toString()).as("X,All").isEqualTo("matcherSet(X, TRUE)");
        assertThat(DocumentNameMatcher.matcherSet(SOME, MATCHES_NONE)).as("X,None").isEqualTo(MATCHES_ALL);
        assertThat(DocumentNameMatcher.matcherSet(SOME, SOME).toString()).as("X,X").isEqualTo("matcherSet(X, X)");
    }

    @ParameterizedTest
    @MethodSource("testDocuments")
    void testDecompose(DocumentName testName) {
        DocumentNameMatcher matcher1 = new DocumentNameMatcher("FileFilterTest", new NameFileFilter("File.name"));
        String result = processDecompose(matcher1, testName);
        assertThat(result).contains("FileFilterTest: >>false<<").contains("  NameFileFilter(File.name)");

        DocumentNameMatcher matcher2 = new DocumentNameMatcher("MatchPatternsTest", MatchPatterns.withSeparator("/", "**/test1*", "**/*Name"));
        result = processDecompose(matcher2, testName);
        assertThat(result).contains("MatchPatternsTest: >>true<<")
                .contains("  **/test1*: >>false<<").contains("  **/*Name: >>true<<");

        DocumentNameMatcher matcher3 = DocumentNameMatcher.matcherSet(matcher1, matcher2);
        result = processDecompose(matcher3, testName);
        assertThat(result).contains("MatchPatternsTest: >>true<<").contains("  **/test1*: >>false<<").contains("  **/*Name: >>true<<");

        DocumentNameMatcher matcher4 = new DocumentNameMatcher("RegexTest", MatchPatterns.withSeparator("/", "%regex[.*test1.*]", "%regex[.*Name]"));
        result = processDecompose(matcher4, testName);
        assertThat(result).contains("RegexTest: >>true<<").contains("  .*test1.*: >>false<<").contains("  .*Name: >>true<<");

    }

    @ParameterizedTest
    @MethodSource("testDocuments")
    void antPatternsUseDocumentFileSystem(DocumentName testName) {
//        notes on testing:
//
//        Matching patterns always use the "/" form. (e.g. 'foo/bar' not 'foo\bar')
//
//        The constructed Matcher must combine a file system specified directory with the matching pattern.
//        Matchers are constructed by breaking the pattern or file system directory on the "/" or "\" symbol.
//        A matcher for "/foo/**/bar" is the String array {"", "foo", "**", "bar" }.
//
//        The pattern is constructed by the ExclusionUtils.qualifyPattern() which will construct either a regular
//        expression or an Ant style pattern.
//
//        This is done in the ExclusionUtils.qualifyPattern method.
//
//        Document names should be built using the directory separator of the file system that is being tested.  The
//        testName parameter will provide the correct separator.
//
        // make sure tha pattern includes the testName root and directory.
        String pattern = ExclusionUtils.qualifyPattern(testName, "**/*.txt");
        MatchPatterns patterns = MatchPatterns.withSeparator(testName.getDirectorySeparator(), pattern);

        DocumentName candidate = testName.resolve("nested" + testName.getDirectorySeparator() +"child.txt");
        DocumentNameMatcher matcher = new DocumentNameMatcher(patterns.toString(), patterns, testName);

        pattern = ExclusionUtils.qualifyPattern(testName, "%ant[**/*.txt]");
        MatchPatterns explicitPatterns = MatchPatterns.withSeparator(testName.getDirectorySeparator(), pattern);
        DocumentNameMatcher explicitAnt = new DocumentNameMatcher("Explicit Ant", explicitPatterns, testName);

        assertThat(matcher.matches(candidate)).as(matcher.toString()).isTrue();
        assertThat(explicitAnt.matches(candidate)).isTrue();
        assertThat(matcher.matches(testName.resolve("nested" + testName.getDirectorySeparator() +"child.java"))).isFalse();
        assertThat(explicitAnt.matches(testName.resolve("nested" + testName.getDirectorySeparator() +"child.java"))).isFalse();
    }

    @ParameterizedTest
    @MethodSource("testDocuments")
    void regexPatternsRetainEscapes(DocumentName testName) {
        /*
         * See notes for antPatternsUseDocumentFileSystem.
         */
        String pattern = ExclusionUtils.qualifyPattern(testName, "%regex[nested/child\\d+.txt]");
        MatchPatterns patterns = MatchPatterns.from(testName.getDirectorySeparator(), pattern);

        DocumentName candidate = testName.resolve("nested" + testName.getDirectorySeparator() +"child42.txt");
        DocumentNameMatcher matcher = new DocumentNameMatcher(patterns.toString(), patterns, testName);

        assertThat(matcher.matches(candidate)).as(matcher.toString()).isTrue();
        assertThat(matcher.matches(testName.resolve("nested" + testName.getDirectorySeparator() +"child.txt"))).isFalse();
    }
}
