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
package org.apache.rat.anttasks;

import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.rat.Defaults;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.Reporter;
import org.apache.rat.document.DocumentName;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.testhelpers.TestingLog;
import org.apache.rat.utils.DefaultLog;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.types.FileSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.condition.OS.WINDOWS;

class ResourceCollectionContainerTest {

    @Test
    @DisabledOnOs(value = WINDOWS, disabledReason = "creating symbolic links needs a privilege on Windows")
    void brokenSymbolicLinkDoesNotStopTheRun(@TempDir final Path directory) throws Exception {
        Files.writeString(directory.resolve("approved.java"), "// SPDX-License-Identifier: Apache-2.0");
        Files.createSymbolicLink(directory.resolve("broken"), Path.of("missing"));
        Files.writeString(directory.resolve("unlicensed.java"), "class Unlicensed {}");
        final Project project = new Project();
        project.setBaseDir(directory.toFile());
        final FileSet fileSet = new FileSet();
        fileSet.setProject(project);
        fileSet.setDir(directory.toFile());
        final ReportConfiguration configuration = new ReportConfiguration();
        configuration.setFrom(Defaults.builder().build());
        final DocumentName name = DocumentName.builder(directory.toFile()).build();
        configuration.addSource(new ResourceCollectionContainer(name, configuration, fileSet));

        final TestingLog log = new TestingLog();
        final ClaimStatistic statistic;
        try {
            DefaultLog.setInstance(log);
            statistic = new Reporter(configuration).execute().getStatistic();
        } finally {
            DefaultLog.setInstance(null);
        }

        assertThat(log.getCaptured()).contains("WARN: Ignoring broken symbolic link: " + directory.resolve("broken"));
        assertThat(statistic.getCounter(ClaimStatistic.Counter.APPROVED)).isEqualTo(1);
        assertThat(statistic.getCounter(ClaimStatistic.Counter.IGNORED)).isEqualTo(1);
        assertThat(statistic.getCounter(ClaimStatistic.Counter.UNAPPROVED)).isEqualTo(1);
    }
}
