/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.rat.documentation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.rat.api.RatException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.AnnotatedElementContext;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.io.TempDirFactory;

import static org.assertj.core.api.Assertions.assertThat;

class ExporterTest {

    // Velocity loads the templates relative to the working directory, so they have to be below it
    @TempDir(factory = TargetDirFactory.class)
    private Path dir;
    private Path templates;
    private Path output;

    @BeforeEach
    void createDirectories() throws IOException {
        templates = Files.createDirectories(dir.resolve("templates"));
        output = Files.createDirectories(dir.resolve("output"));
    }

    @Test
    void projectVersionIsAvailableToTemplates() throws IOException, RatException {
        Files.writeString(templates.resolve("page.txt.vm"), "version ${projectVersion}");

        Exporter.main(new String[] {templates.toString(), output.toString(), "1.2.3"});

        assertThat(output.resolve("page.txt")).hasContent("version 1.2.3");
    }

    @Test
    void projectVersionIsOptional() throws IOException, RatException {
        Files.writeString(templates.resolve("page.txt.vm"), "version ${projectVersion}");

        Exporter.main(new String[] {templates.toString(), output.toString()});

        assertThat(output.resolve("page.txt")).hasContent("version ${projectVersion}");
    }

    @Test
    void existingOutputInSubdirectoryIsReplaced() throws IOException, RatException {
        Files.writeString(Files.createDirectories(templates.resolve("sub")).resolve("page.txt.vm"),
                "#foreach ($family in $rat.licenseFamilies())$family.familyCategory.trim() #end");
        Path page = Files.createDirectories(output.resolve("sub")).resolve("page.txt");
        Files.writeString(page, "outdated");

        Exporter.main(new String[] {templates.toString(), output.toString()});

        assertThat(page).content().contains("AL ", "MIT ").doesNotContain("outdated");
    }

    /** Creates the temporary directory in the build directory of the module. */
    static class TargetDirFactory implements TempDirFactory {
        @Override
        public Path createTempDirectory(final AnnotatedElementContext elementContext, final ExtensionContext extensionContext)
                throws IOException {
            return Files.createTempDirectory(Files.createDirectories(Path.of("target").toAbsolutePath()), "exporter");
        }
    }
}
