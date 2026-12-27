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
package org.apache.rat.report.claim;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.condition.OS.WINDOWS;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import org.apache.rat.Defaults;
import org.apache.rat.OptionCollection;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.Reporter;
import org.apache.rat.annotation.ApacheV2LicenseAppender;
import org.apache.rat.api.RatException;
import org.apache.rat.config.AddLicenseHeaders;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.io.TempDir;

class LicenseAddingReportTest {
    private static final String HEADER_TEXT = "Licensed to the Apache Software Foundation";

    @TempDir
    Path dir;

    private void run(final AddLicenseHeaders mode) throws RatException {
        ReportConfiguration configuration = new ReportConfiguration();
        configuration.setFrom(Defaults.builder().build());
        configuration.setAddLicenseHeaders(mode);
        configuration.addSource(OptionCollection.getReportable(dir.toFile(), configuration));
        new Reporter(configuration).execute();
    }

    private static ApacheV2LicenseAppender overwritingAppender() {
        ApacheV2LicenseAppender appender = new ApacheV2LicenseAppender();
        appender.setOverwrite(true);
        return appender;
    }

    @Test
    void overwriteRunAfterNewFilesWereCreated() throws IOException, RatException {
        Path file = Files.writeString(dir.resolve("foo.md"), "# Foo\n", UTF_8);
        Path newFile = dir.resolve("foo.md.new");
        Path later = Files.writeString(dir.resolve("z.md"), "# Z\n", UTF_8);

        run(AddLicenseHeaders.TRUE);
        String generated = Files.readString(newFile, UTF_8);
        run(AddLicenseHeaders.FORCED);

        assertThat(file).content(UTF_8).contains(HEADER_TEXT).containsPattern("# Foo\\R\\z");
        assertThat(newFile).content(UTF_8).isEqualTo(generated);
        assertThat(later).content(UTF_8).contains(HEADER_TEXT).containsPattern("# Z\\R\\z");
        assertThat(dir.toFile().list()).containsExactlyInAnyOrder("foo.md", "foo.md.new", "z.md", "z.md.new");
    }

    @Test
    void overwriteRunKeepsUsersNewFile() throws IOException, RatException {
        Path file = Files.writeString(dir.resolve("foo.md"), "# Foo\n", UTF_8);
        Path userFile = Files.writeString(dir.resolve("foo.md.new"), "my draft\n", UTF_8);

        run(AddLicenseHeaders.FORCED);

        assertThat(file).content(UTF_8).contains(HEADER_TEXT).containsPattern("# Foo\\R\\z");
        assertThat(userFile).content(UTF_8).isEqualTo("my draft\n");
        assertThat(dir.toFile().list()).containsExactlyInAnyOrder("foo.md", "foo.md.new");
    }

    @Test
    @DisabledOnOs(value = WINDOWS, disabledReason = "needs POSIX file permissions")
    void overwriteFailureNamesDocumentInNonWritableDirectory() throws IOException {
        Path file = Files.writeString(dir.resolve("foo.md"), "# Foo\n", UTF_8);
        Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("r-xr-xr-x"));
        try {
            assumeFalse(Files.isWritable(dir), "root can write to any directory");

            assertThatThrownBy(() -> overwritingAppender().append(file.toFile())).isInstanceOf(IOException.class)
                    .hasMessageContaining(file.toString());
            assertThat(file).content(UTF_8).isEqualTo("# Foo\n");
        } finally {
            Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
    }

    @Test
    @DisabledOnOs(value = WINDOWS, disabledReason = "needs POSIX file permissions")
    void overwriteRunLeavesDefaultPermissions() throws IOException, RatException {
        Path file = Files.writeString(dir.resolve("foo.md"), "# Foo\n", UTF_8);
        // The default permissions depend on the umask.
        var defaultPermissions = Files.getPosixFilePermissions(file);

        run(AddLicenseHeaders.FORCED);

        assertThat(file).content(UTF_8).contains(HEADER_TEXT);
        assertThat(Files.getPosixFilePermissions(file)).isEqualTo(defaultPermissions);
    }

    @Test
    void overwriteFailsWhenOriginalIsGone() throws IOException {
        Path file = Files.writeString(dir.resolve("foo.md"), "# Foo\n", UTF_8);
        // toPath is first called when the original is replaced, after its content was read.
        File document = new File(file.toString()) {
            @Override
            public Path toPath() {
                assertThat(delete()).isTrue();
                throw new InvalidPathException(getPath(), "original deleted");
            }
        };

        assertThatThrownBy(() -> overwritingAppender().append(document)).isInstanceOf(IOException.class)
                .hasMessageContainingAll(file.toString(), "original is gone", dir.resolve("rat-foo.md-").toString());
        assertThat(dir.toFile().listFiles()).singleElement().satisfies(kept -> {
            assertThat(kept.getName()).startsWith("rat-foo.md-").endsWith(".new");
            assertThat(kept).content(UTF_8).contains(HEADER_TEXT).containsPattern("# Foo\\R\\z");
        });
    }
}
