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
package org.apache.rat.testhelpers.data;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.Reporter;
import org.apache.rat.document.DocumentName;
import org.apache.rat.report.claim.ClaimStatistic;
import org.w3c.dom.Document;

/**
 * The validator for test data.
 */
public final class ValidatorData {
    /** The report output */
    private final Reporter.Output output;
    /** the base directory where the test setup was created */
    private final Path baseDir;

    /**
     * Constructor.
     * @param output The report output.
     * @param baseDir the directory where the test setup was created.
     */
    public ValidatorData(final Reporter.Output output, final String baseDir) {
        this(output, Paths.get(baseDir));
    }

    private ValidatorData(final Reporter.Output output, final Path baseDir) {
        this.output = output;
        this.baseDir = baseDir;
    }

    /**
     * Gets the directory where the test setup was created as a DocumentName.
     * @return the DocumentName for the baseDir directory.
     */
    public DocumentName getBaseName() {
        return DocumentName.builder(baseDir.toFile()).build();
    }

    /**
     * Creates a DocumentName for a file name.  The root of the document Name will be the baseDir.
     * @param fileName the file name to create a document name for.
     * @return the Document name for the file.
     */
    public DocumentName mkDocName(String fileName) {
        return DocumentName.builder().setBaseName(baseDir.toFile()).setName(fileName).build();
    }

    /**
     * Gets the reporter output object.
     * @return the reporter output object.
     */
    public Reporter.Output getOutput() {
        return output;
    }

    /**
     * Gets the document that was generated during execution.
     * @return the document that was generated during execution.
     */
    public Document getDocument() {
        return output.getDocument();
    }

    /**
     * Gets the claim statistics from the run
     * @return the ClaimStatistic from the run.
     */
    public ClaimStatistic getStatistic() {
        return output.getStatistic();
    }

    /**
     * Gets the configuration from the run.
     * @return the configuration from the run.
     */
    public ReportConfiguration getConfiguration() {
        return output.getConfiguration();
    }

    /**
     * Gets the path to the base directory.
     * @return the path to the base directory.
     */
    public Path getBaseDir() {
        return baseDir;
    }

    public Editor editor() {
        return new Editor();
    }

    public class Editor {
        private final Reporter.Output.Builder builder;
        private final ClaimStatistic statistic;

        private Editor() {
            statistic = new ClaimStatistic(output.getStatistic());
            builder = Reporter.Output.builder()
            .configuration(output.getConfiguration())
                    .document(output.getDocument())
                    .statistic(statistic);
        }

        public ValidatorData getData() {
            return new ValidatorData(builder.build(), baseDir);
       }

        /*
        The methods below are addX() but are coded as decrements.  This is because when editing the checks we can not increase the
        expected number in the test, but we can decrease the number of recorded values.
         */

        public Editor add(ClaimStatistic.Counter counter) {
            statistic.incCounter(counter, -1);
            return this;
        }

        public Editor add(org.apache.rat.api.Document.Type type) {
            statistic.incCounter(type, -1);
            return this;
        }

        public Editor addLicenseName(String licenseName) {
            statistic.incLicenseNameCount(licenseName, -1);
            return this;
        }

        public Editor addLicenseCategory(String licenseCategory) {
            statistic.incLicenseCategoryCount(licenseCategory, -1);
            return this;
        }
    }

}
