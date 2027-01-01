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
package org.apache.rat.commandline;

import org.apache.rat.ConfigurationException;
import org.apache.rat.document.DocumentName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StyleSheetsTest {

    @Test
    void shouldThrowExceptionWhenStylesheetDoesNotExist() {
        DocumentName documentName = mock(DocumentName.class);
        File xslt = mock(File.class);

        when(documentName.resolve(any(String.class))).thenReturn(documentName);
        when(documentName.asFile()).thenReturn(xslt);

        ConfigurationException exception = assertThrows(
                ConfigurationException.class,
                () -> StyleSheets.getStyleSheet("does-not-exist", documentName)
        );
        assertThat(exception.getMessage()).isEqualTo("Stylesheet file 'does-not-exist' not found: null");
    }

    @Test
    void shouldFindStylesheetByAbsolutePathOutsideWorkingDirectory(@TempDir Path tempDir) throws IOException {
        Path xslt = Files.writeString(tempDir.resolve("custom.xsl"), "custom stylesheet");

        assertStyleSheetFound(xslt.toString(), Files.createDirectory(tempDir.resolve("project")));
    }

    @Test
    void shouldFindStylesheetByRelativePathOutsideWorkingDirectory(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve("custom.xsl"), "custom stylesheet");

        assertStyleSheetFound("../custom.xsl", Files.createDirectory(tempDir.resolve("project")));
    }

    private static void assertStyleSheetFound(String name, Path workingDirectory) throws IOException {
        try (InputStream actual = StyleSheets.getStyleSheet(name,
                DocumentName.builder(workingDirectory.toFile()).build()).ioSupplier().get()) {
            assertThat(actual).hasContent("custom stylesheet");
        }
    }

}