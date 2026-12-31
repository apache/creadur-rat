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
package org.apache.rat.config.exclusion.fileprocessors;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.apache.rat.config.exclusion.MatcherSet;
import org.apache.rat.document.DocumentName;
import org.apache.rat.document.DocumentNameMatcher;
import org.apache.rat.document.FSInfoTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.assertj.core.api.Assertions.assertThat;

public class GitIgnoreBuilderTest extends AbstractIgnoreBuilderTest {

    @Test
    public void processExampleFileTest() throws IOException {
        try {
            String[] lines = {
                    "# somethings",
                    "!thingone", "thing*", System.lineSeparator(),
                    "# some fish",
                    "**/fish", "*_fish",
                    "# some colorful directories",
                    "red/", "blue/*/"};
            List<String> matches = Arrays.asList("some/things", "some/fish", "another/red_fish");

            List<String> notMatches = Arrays.asList("some/thingone", "thingone");

            writeFile(".gitignore", Arrays.asList(lines));

            assertCorrect(new GitIgnoreBuilder() {
                @Override
                protected Optional<File> globalGitIgnore() {
                    return Optional.empty();
                }
            }, matches, notMatches);
        } finally {
            System.getProperties().remove("FSInfo");
        }
    }

    // see https://git-scm.com/docs/gitignore
    @ParameterizedTest
    @MethodSource("modifyEntryData")
    public void modifyEntryTest(DocumentName.FSInfo fsInfo, String source, String expected) {
        GitIgnoreBuilder underTest = new GitIgnoreBuilder();
        DocumentName testName = DocumentName.builder(fsInfo).setName("GitIgnoreBuilderTest").setBaseName("testDir").build();
        List<MatcherSet> matcherSets = new ArrayList<>();
        Optional<String> entry = underTest.modifyEntry(matcherSets::add, testName, source);

        if (source.endsWith("/")) {
            assertThat(entry).isNotPresent();
            assertThat(matcherSets).hasSize(1);
            DocumentNameMatcher matcher = matcherSets.get(0).createMatcher();
            assertThat(matcher.toString()).isEqualTo(expected);
        } else {
            assertThat(entry.get()).isEqualTo(expected);
        }
    }

    private static Stream<Arguments> modifyEntryData() {
        List<Arguments> lst = new ArrayList<>();
        for (DocumentName.FSInfo fsInfo : FSInfoTest.TEST_SUITE) {
            lst.add(Arguments.of(fsInfo, "\\#filename", "**/#filename"));

            lst.add(Arguments.of(fsInfo, "!#filename", "!**/#filename"));
            lst.add(Arguments.of(fsInfo, "\\#filename", "**/#filename"));
            lst.add(Arguments.of(fsInfo, "!#filename", "!**/#filename"));
            lst.add(Arguments.of(fsInfo, "/filename", "filename"));
            lst.add(Arguments.of(fsInfo, "file/name", "file/name"));
            lst.add(Arguments.of(fsInfo, "/file/name", "file/name"));
            lst.add(Arguments.of(fsInfo, "filename", "**/filename"));
            lst.add(Arguments.of(fsInfo, "filename/", "not(and(isDirectory, **/filename))"));
            lst.add(Arguments.of(fsInfo, "/filename/", "not(and(isDirectory, filename))"));
            // inclusion by itself becomes nothing.
            lst.add(Arguments.of(fsInfo, "!filename/", "TRUE"));
        }
        return lst.stream();
    }

    private void assertMatches(DocumentName documentName, DocumentNameMatcher matcher, String[] matching, String[] notMatching) {
        for (String test : matching) {
            DocumentName name = documentName.resolve(test);
            assertThat(matcher.matches(name)).as(test).isTrue();
        }
        for (String test : notMatching) {
            DocumentName name = documentName.resolve(test);
            assertThat(matcher.matches(name)).as(test).isFalse();
        }
    }

    @Test
    void closesFile_RAT624() throws IOException {
        assertClosesFile(new GitIgnoreBuilder(), ".gitignore");
    }

    @Test
    void closesGlobalFile_RAT624() throws IOException {
        File global = new File(tmpPath.toFile(), "global-gitignore");
        writeFile(".gitignore", List.of("three"));
        assertClosesFile(new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                return Optional.of(global);
            }
        }, global.getName());
    }

    @Test
    public void test_RAT_335() throws URISyntaxException {
        GitIgnoreBuilder underTest = new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                return Optional.empty();
            }
        };
        URL url = GitIgnoreBuilderTest.class.getClassLoader().getResource("GitIgnoreBuilderTest/src/");
        File file = Paths.get(url.toURI()).toFile();

        DocumentName documentName = DocumentName.builder(file).build();
        List<MatcherSet> matcherSets = underTest.build(documentName);
        DocumentNameMatcher matcher = MatcherSet.merge(matcherSets).createMatcher();

        assertThat(matcher.toString()).isEqualTo("not(or(and('excluded dir1/.gitignore', not('included dir1/.gitignore')), and(or(**/.gitignore, 'excluded .gitignore'), not(or('included .gitignore', 'included dir1/.gitignore')))))");

        // files that should be checked:
        List<String> notMatching = Arrays.asList("README.txt", "dir1/dir1.md", "dir2/dir2.txt", "dir3/file3.log", "local-should-precede-global.xml");

        // files that should be ignored:
        List<String> matching = Arrays.asList(".gitignore", "root.md", "dir1/.gitignore", "dir1/dir1.txt", "dir1/file1.log", "dir2/dir2.md", "dir3/dir3.log", "local-should-precede-global.md");

        assertCorrect(matcherSets, documentName.getBaseDocumentName(), matching, notMatching);
    }

    /**
     * Test that exclusions from a global gitignore are also applied,
     * see <a href="https://issues.apache.org/jira/browse/RAT-473">RAT-473</a> for details.
     */
    @Test
    public void test_global_gitignore() throws URISyntaxException {
        GitIgnoreBuilder underTest = new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                URL globalGitIgnoreUrl = GitIgnoreBuilderTest.class.getClassLoader().getResource("GitIgnoreBuilderTest/global-gitignore");
                String globalGitIgnore;
                try {
                    globalGitIgnore = Paths.get(globalGitIgnoreUrl.toURI()).toString();
                    return Optional.of(new File(globalGitIgnore));
                } catch (URISyntaxException e) {
                    System.err.println("Unable to load global gitignore in test from " + globalGitIgnoreUrl + ", due to " + e.getMessage());
                    return Optional.empty();
                }
            }
        };
        URL url = GitIgnoreBuilderTest.class.getClassLoader().getResource("GitIgnoreBuilderTest/src/");
        File file = Paths.get(url.toURI()).toFile();

        DocumentName documentName = DocumentName.builder(file).build();
        List<MatcherSet> matcherSets = underTest.build(documentName);
        DocumentNameMatcher matcher = MatcherSet.merge(matcherSets).createMatcher();

        assertThat(matcher.toString()).isEqualTo("not(or(and('excluded dir1/.gitignore', not('included dir1/.gitignore')), and(or(**/.gitignore, 'excluded .gitignore'), not(or('included .gitignore', 'included dir1/.gitignore'))), and('excluded global gitignore', not(or('included global gitignore', 'included .gitignore', 'included dir1/.gitignore')))))");

        // files that should be checked:
        List<String> notMatching = Arrays.asList("dir1/dir1.md", "dir2/dir2.txt", "dir3/file3.log", "local-should-precede-global.xml");

        // files that should be ignored:
        List<String> matching = Arrays.asList(".gitignore", "README.txt", "root.md", "dir1/.gitignore", "dir1/dir1.txt", "dir1/file1.log", "dir2/dir2.md", "dir3/dir3.log", "local-should-precede-global.md");

        assertCorrect(matcherSets, documentName.getBaseDocumentName(), matching, notMatching);
    }

    /**
     * Test that exclusions from a global gitignore configured via
     * {@code core.excludesFile} in a git configuration file are also applied,
     * see <a href="https://issues.apache.org/jira/browse/RAT-578">RAT-578</a> for details.
     */
    @Test
    public void test_global_gitignore_from_config() throws URISyntaxException, IOException {
        URL globalGitIgnoreUrl = GitIgnoreBuilderTest.class.getClassLoader().getResource("GitIgnoreBuilderTest/global-gitignore");
        File globalGitIgnore = Paths.get(globalGitIgnoreUrl.toURI()).toFile();
        String gitConfig = String.join(System.lineSeparator(),
                "[core]",
                "excludesFile = " + globalGitIgnore.getAbsolutePath());

        File configDir = tmpPath.toFile();
        File userConfig = new File(configDir, ".gitconfig");
        Files.createDirectories(configDir.toPath());
        Files.write(userConfig.toPath(), Arrays.asList(gitConfig), StandardCharsets.UTF_8);

        GitIgnoreBuilder underTest = new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                // force reading the config file from the test directory
                GitConfig gitConfig = new GitConfig(null, userConfig, tmpPath.toString(), tmpPath.toFile());
                return gitConfig.coreExcludesFile();
            }
        };
        URL url = GitIgnoreBuilderTest.class.getClassLoader().getResource("GitIgnoreBuilderTest/src/");
        File file = Paths.get(url.toURI()).toFile();

        DocumentName documentName = DocumentName.builder(file).build();
        List<MatcherSet> matcherSets = underTest.build(documentName);
        DocumentNameMatcher matcher = MatcherSet.merge(matcherSets).createMatcher();

        assertThat(matcher.toString()).isEqualTo("not(or(and('excluded dir1/.gitignore', not('included dir1/.gitignore')), and(or(**/.gitignore, 'excluded .gitignore'), not(or('included .gitignore', 'included dir1/.gitignore'))), and('excluded global gitignore', not(or('included global gitignore', 'included .gitignore', 'included dir1/.gitignore')))))");

        // files that should be checked:
        List<String> notMatching = Arrays.asList("dir1/dir1.md", "dir2/dir2.txt", "dir3/file3.log", "local-should-precede-global.xml");

        // files that should be ignored:
        List<String> matching = Arrays.asList(".gitignore", "README.txt", "root.md", "dir1/.gitignore", "dir1/dir1.txt", "dir1/file1.log", "dir2/dir2.md", "dir3/dir3.log", "local-should-precede-global.md");

        assertCorrect(matcherSets, documentName.getBaseDocumentName(), matching, notMatching);
    }

    /**
     * Test that a relative {@code core.excludesFile} is resolved once against the scan root and
     * NOT re-resolved against a subdirectory when the scan descends (see
     * <a href="https://github.com/apache/creadur-rat/pull/746">PR #746</a> review).
     * <p>Mirrors git semantics where patterns from {@code core.excludesFile} are treated as if
     * specified at the root of the working tree: a same-named file deeper in the tree must not be
     * picked up.</p>
     */
    @Test
    public void test_relative_excludesFile_resolved_once_at_root() throws URISyntaxException {
        URL srcUrl = GitIgnoreBuilderTest.class.getClassLoader().getResource("GitIgnoreBuilderTest/RAT-578-root/");
        File src = Paths.get(srcUrl.toURI()).toFile();

        // simulate a core.excludesFile relative to the scan root (CWD), matching git's resolution
        File resolved = new File(src, "excludes.txt");
        GitIgnoreBuilder underTest = new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                return Optional.of(resolved);
            }
        };

        DocumentName documentName = DocumentName.builder(src).build();
        List<MatcherSet> matcherSets = underTest.build(documentName);

        // excluded by the root excludes.txt (*.md)
        List<String> matching = Arrays.asList("root.md", "dir/ignored.md");
        // dir/excludes.txt (*.log) is a decoy and must NOT be used:
        // dir/kept.log stays checked instead of being ignored
        List<String> notMatching = Arrays.asList("dir/kept.log", "dir/kept.txt", "dir/README.md");

        assertCorrect(matcherSets, documentName.getBaseDocumentName(), matching, notMatching);
    }

    /**
     * A {@code false} value for {@code RAT_GIT_GLOBAL_IGNORE} disables the global git ignore so that
     * a scan result does not depend on the machine's git configuration (reproducible CI/audits).
     */
    @Test
    public void test_global_git_ignore_off() {
        assertThat(GitIgnoreBuilder.resolveGlobalGitIgnore("false"))
                .as("'false' must not read a global git ignore").isEmpty();
        assertThat(GitIgnoreBuilder.resolveGlobalGitIgnore(" FALSE ")).isEmpty();
    }

    /**
     * An explicit path for {@code RAT_GIT_GLOBAL_IGNORE} uses that file deterministically instead of
     * the machine's git configuration.
     */
    @Test
    public void test_global_git_ignore_explicit_path() throws IOException {
        File ignore = tmpPath.resolve("global-ignore").toFile();
        Files.write(ignore.toPath(), Arrays.asList("*.log"), StandardCharsets.UTF_8);

        assertThat(GitIgnoreBuilder.resolveGlobalGitIgnore(ignore.getAbsolutePath()))
                .hasValue(ignore);
        // a path that does not exist yields no global ignore (no fall back to the git config)
        assertThat(GitIgnoreBuilder.resolveGlobalGitIgnore(ignore.getAbsolutePath() + ".missing"))
                .isEmpty();
    }

    /**
     * A {@code null} or {@code true} value keeps the git-configuration resolution (RAT-578 default).
     */
    @Test
    public void test_global_git_ignore_on_or_unset() {
        // 'true' must keep the git-config resolution path (should never be empty just because of the override)
        assertThat(GitIgnoreBuilder.resolveGlobalGitIgnore("true"))
                .as("'true' keeps git-config resolution, which is Optional on a clean machine")
                .isNotNull();
        assertThat(GitIgnoreBuilder.resolveGlobalGitIgnore(" TRUE ")).isNotNull();
        assertThat(GitIgnoreBuilder.resolveGlobalGitIgnore(null)).isNotNull();
    }

    /**
     * Test that hidden directories (names starting with '.') are skipped during the SCM ignore
     * file discovery walk. Hidden directories are excluded by default via HIDDEN_DIR, so their
     * SCM ignore files are irrelevant. This avoids expensive traversal of large trees (e.g.
     * git worktrees stored under .worktrees/ or .claude/).
     * See <a href="https://issues.apache.org/jira/browse/RAT-590">RAT-590</a>.
     */
    @Test
    public void hiddenDirectoriesAreSkippedDuringWalk() throws IOException {
        // Create a .gitignore in the root that excludes *.log files
        writeFile(".gitignore", Arrays.asList("*.log"));

        // Create a hidden directory with its own .gitignore that would exclude *.txt files
        File hiddenDir = new File(tmpPath.toFile(), ".hidden");
        hiddenDir.mkdir();
        try (PrintWriter w = new PrintWriter(new FileWriter(new File(hiddenDir, ".gitignore")))) {
            w.println("*.txt");
        }

        GitIgnoreBuilder underTest = new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                return Optional.empty();
            }
        };

        List<MatcherSet> matcherSets = underTest.build(baseName);
        DocumentNameMatcher matcher = MatcherSet.merge(matcherSets).createMatcher();

        // The root .gitignore should exclude *.log files (matcher returns false for excluded files)
        assertThat(matcher.matches(baseName.resolve("test.log"))).isFalse();

        // The .hidden/.gitignore should NOT have been processed, so *.txt files
        // should not be excluded (the hidden dir walk was skipped) → matcher returns true (file is scanned)
        assertThat(matcher.matches(baseName.resolve("test.txt"))).isTrue();
    }

    @Test
    public void test_RAT_597() throws IOException {
        File dir = new File(tmpPath.toFile(), "build");
        assertThat(dir.mkdir()).isTrue();
        File nested = new File(tmpPath.toFile(), "sub/build");
        assertThat(nested.mkdirs()).isTrue();
        File file = new File(tmpPath.toFile(), "notADirectory");
        assertThat(file.createNewFile()).isTrue();
        List<MatcherSet> matcherSets = new ArrayList<>();
        new GitIgnoreBuilder().modifyEntry(matcherSets::add, baseName, "build/");
        new GitIgnoreBuilder().modifyEntry(matcherSets::add, baseName, "notADirectory/");
        assertThat(matcherSets).hasSize(2);
        assertThat(matcherSets.get(0).createMatcher().matches(baseName.resolve(dir.getName()))).as("excluded directory").isFalse();
        assertThat(matcherSets.get(0).createMatcher().matches(baseName.resolve("sub/build"))).as("excluded nested directory").isFalse();
        assertThat(matcherSets.get(1).createMatcher().matches(baseName.resolve(file.getName()))).as("not a directory").isTrue();
    }

    /**
     * Two links to the directory that contains them double the number of paths at each level, so the discovery
     * of the ignore files does not finish if it follows them.
     */
    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "Creating symbolic links needs extra privileges on Windows")
    public void test_RAT_613_links_to_containing_directory() throws IOException {
        writeFile(".gitignore", Arrays.asList("*.log"));
        Files.createSymbolicLink(tmpPath.resolve("a"), Paths.get("."));
        Files.createSymbolicLink(tmpPath.resolve("b"), Paths.get("."));

        assertCorrect(withoutGlobalGitIgnore(), Arrays.asList("test.log", "dir/test.log"), Arrays.asList("test.txt"));
    }

    /**
     * The cycle leads through a directory outside the scanned one, so no link points to a directory that contains
     * the real location of the link.
     */
    @Test
    @Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "Creating symbolic links needs extra privileges on Windows")
    public void test_RAT_613_cycle_through_outside_directory() throws IOException {
        Path project = Files.createDirectory(tmpPath.resolve("project"));
        Path other = Files.createDirectory(tmpPath.resolve("other"));
        writeFile("project/.gitignore", Arrays.asList("*.log"));
        writeFile("other/.gitignore", Arrays.asList("*.tmp"));
        Files.createSymbolicLink(project.resolve("link"), Paths.get("../other"));
        Files.createSymbolicLink(other.resolve("m"), Paths.get("../project"));
        Files.createSymbolicLink(other.resolve("n"), Paths.get("../project"));

        DocumentName projectName = DocumentName.builder(project.toFile()).build();
        assertCorrect(withoutGlobalGitIgnore().build(projectName), projectName,
                Arrays.asList("test.log", "link/test.tmp"), Arrays.asList("test.txt", "test.tmp", "link/test.txt"));
    }

    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "Creating symbolic links needs extra privileges on Windows")
    public void test_RAT_613_link_without_cycle_is_followed() throws IOException {
        Path project = Files.createDirectory(tmpPath.resolve("project"));
        Files.createDirectory(tmpPath.resolve("other"));
        writeFile("other/.gitignore", Arrays.asList("*.tmp"));
        Files.createSymbolicLink(project.resolve("link"), Paths.get("../other"));

        DocumentName projectName = DocumentName.builder(project.toFile()).build();
        assertCorrect(withoutGlobalGitIgnore().build(projectName), projectName,
                Arrays.asList("link/test.tmp"), Arrays.asList("test.tmp", "link/test.txt"));
    }

    private static GitIgnoreBuilder withoutGlobalGitIgnore() {
        return new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                return Optional.empty();
            }
        };
    }

    /** A builder that reads the given global gitignore, or none, whatever the git configuration of the machine is. */
    private static GitIgnoreBuilder builderWithGlobal(final File globalGitIgnore) {
        return new GitIgnoreBuilder() {
            @Override
            protected Optional<File> globalGitIgnore() {
                return Optional.ofNullable(globalGitIgnore);
            }
        };
    }

    private void mkdirs(final String... names) throws IOException {
        for (String name : names) {
            Files.createDirectories(tmpPath.resolve(name));
        }
    }

    @Test
    public void directoryEntryAppliesBelowItsGitIgnoreOnly() throws IOException {
        mkdirs("a/out", "a/sub/out", "b/out", "out", "c/p/q", "p/q");
        writeFile("a/.gitignore", Arrays.asList("out/"));
        writeFile("c/.gitignore", Arrays.asList("p/q/"));

        assertCorrect(builderWithGlobal(null), Arrays.asList("a/out", "a/sub/out", "c/p/q"), Arrays.asList("b/out", "out", "p/q"));
    }

    @Test
    public void directoryEntryWithPathIsRelativeToItsGitIgnore() throws IOException {
        mkdirs("out", "sub/out", "a/b", "sub/a/b");
        writeFile(".gitignore", Arrays.asList("/out/", "a/b/"));

        assertCorrect(builderWithGlobal(null), Arrays.asList("out", "a/b"), Arrays.asList("sub/out", "sub/a/b"));
    }

    @Test
    public void directoryEntryWithTrailingWildcardKeepsTheParent() throws IOException {
        mkdirs("docs/s/t", "all/x/y");
        writeFile(".gitignore", Arrays.asList("docs/**/"));
        writeFile("all/.gitignore", Arrays.asList("/**/"));

        assertCorrect(builderWithGlobal(null), Arrays.asList("docs/s", "docs/s/t", "all/x", "all/x/y"), Arrays.asList("docs", "all"));
    }

    @Test
    public void directoryEntryDoesNotExcludeTheRoot() throws IOException {
        mkdirs("project/project", "project/sub");
        writeFile("project/.gitignore", Arrays.asList("project/"));
        writeFile("project/sub/.gitignore", Arrays.asList("*/"));
        DocumentName root = DocumentName.builder(tmpPath.resolve("project").toFile()).build();

        DocumentNameMatcher matcher = MatcherSet.merge(builderWithGlobal(null).build(root)).createMatcher();
        assertThat(matcher.matches(root)).as("root").isTrue();
        assertThat(matcher.matches(root.resolve("sub"))).as("sub").isTrue();
        assertThat(matcher.matches(root.resolve("project"))).as("nested directory with the name of the root").isFalse();
    }

    @Test
    public void entryWithTrailingWildcardKeepsTheDirectory() throws IOException {
        mkdirs("sub", "src/gen");
        writeFile(".gitignore", Arrays.asList("/*", "!/sub", "!/src/", "!/src/**"));
        writeFile("sub/.gitignore", Arrays.asList("**", "!keep.txt"));
        writeFile("src/.gitignore", Arrays.asList("gen/**", "!gen/keep.txt"));

        assertCorrect(builderWithGlobal(null), Arrays.asList("other.txt", "sub/a.txt", "src/gen/a.txt", "src/gen/x/a.txt"),
                Arrays.asList("sub", "sub/keep.txt", "src", "src/A.java", "src/gen", "src/gen/keep.txt"));
    }

    @Test
    public void entryWithoutNameMatchesNothing() throws IOException {
        mkdirs("src", "ignored");
        writeFile(".gitignore", Arrays.asList("/", "!/", "ignored", "!"));

        assertCorrect(builderWithGlobal(null), Arrays.asList(".gitignore", "ignored"), Arrays.asList("src"));
    }

    @Test
    public void onlyNegatedEntriesExcludeNothing() throws IOException {
        mkdirs("dir");
        writeFile("dir/.gitignore", Arrays.asList("!*.md"));

        assertCorrect(builderWithGlobal(null), Arrays.asList(), Arrays.asList("A.java", "b.md", "dir/A.java", "dir/b.md"));
    }

    @Test
    public void negatedEntryAppliesToItsDirectoryAndBelow() throws IOException {
        mkdirs("dir1/dir2/dir3");
        writeFile("dir1/.gitignore", Arrays.asList("a*.md"));
        writeFile("dir1/dir2/.gitignore", Arrays.asList("!alpha.md"));

        assertCorrect(builderWithGlobal(null),
                Arrays.asList("dir1/alpha.md", "dir1/apple.md", "dir1/dir2/apple.md", "dir1/dir2/dir3/apple.md"),
                Arrays.asList("alpha.md", "apple.md", "dir1/beta.md", "dir1/dir2/alpha.md", "dir1/dir2/beta.md",
                        "dir1/dir2/dir3/alpha.md", "dir1/dir2/dir3/beta.md"));
    }

    @Test
    public void negatedDirectoryEntryKeepsTheDirectory() throws IOException {
        mkdirs("sub/gendrop", "sub/genkeep");
        writeFile("sub/.gitignore", Arrays.asList("gen*/", "!genkeep/"));

        assertCorrect(builderWithGlobal(null), Arrays.asList("sub/gendrop"), Arrays.asList("sub/genkeep"));
    }

    @Test
    public void negatedDirectoryEntryDoesNotOverrideOtherExclusions() throws IOException {
        mkdirs("src", "excluded");
        writeFile("src/Main.java", Arrays.asList("text"));
        writeFile("src/Main.class", Arrays.asList("text"));
        writeFile(".gitignore", Arrays.asList("*", "!*/", "!*.java"));

        assertCorrect(builderWithGlobal(null), Arrays.asList("src/Main.class"), Arrays.asList("src", "src/Main.java"));

        List<MatcherSet> matcherSets = new ArrayList<>(builderWithGlobal(null).build(baseName));
        DocumentName excluded = baseName.resolve("excluded");
        matcherSets.add(new MatcherSet.Builder().addExcluded(new DocumentNameMatcher("other", (Predicate<DocumentName>) excluded::equals)).build());
        assertCorrect(matcherSets, baseName, Arrays.asList("excluded"), Arrays.asList("src"));
    }

    @Test
    public void negatedDirectoryEntryOverridesShallowerFilesOnly() throws IOException {
        mkdirs("root/sub/out", "root/other/out", "root/sub/target", "root/plain");
        writeFile("root/.gitignore", Arrays.asList("out/", "!target/", "!plain/"));
        writeFile("root/sub/.gitignore", Arrays.asList("!out/", "target/"));
        File global = writeFile("global", Arrays.asList("plain/", "!out/"));
        DocumentName root = DocumentName.builder(tmpPath.resolve("root").toFile()).build();

        assertCorrect(builderWithGlobal(global).build(root), root, Arrays.asList("other/out", "sub/target"), Arrays.asList("sub/out", "plain"));
    }

    @Test
    public void directoryEntryOfGlobalGitIgnoreIsRelativeToTheRoot() throws IOException {
        mkdirs("root/plain", "root/sub/plain", "root/top", "root/sub/top");
        writeFile("root/.gitignore", Arrays.asList("*.log"));
        File global = writeFile("global", Arrays.asList("plain/", "/top/"));
        DocumentName root = DocumentName.builder(tmpPath.resolve("root").toFile()).build();

        assertCorrect(builderWithGlobal(global).build(root), root, Arrays.asList("plain", "sub/plain", "top"), Arrays.asList("sub/top"));
    }
}
