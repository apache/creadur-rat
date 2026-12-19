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
     * @param baseDir the directory name where the test setup was created.
     */
    public ValidatorData(final Reporter.Output output, final String baseDir) {
        this(output, Paths.get(baseDir));
    }

    /**
     * Constructor.
     * @param output The report output.
     * @param baseDir the path where the test setup was created.
     */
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
     * Creates a DocumentName for a file name. The root of the document name will be the baseDir.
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
     * Gets the claim statistics from the run.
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

    /**
     * Gets an editor populated with the values from the ValidatorData
     * @return the ValidatorData.Editor
     */
    public Editor editor() {
        return new Editor();
    }

    /**
     * An editor for validation data.
     */
    public final class Editor {
        private Reporter.Output.Builder builder;
        private final ClaimStatistic statistic;

        private Editor() {
            statistic = new ClaimStatistic(output.getStatistic());
            builder = output.builder()
            .configuration(output.getConfiguration())
                    .document(output.getDocument())
                    .statistic(statistic);
        }

        /**
         * Get the edited ValidatorData.
         * @return the edited ValidatorData.
         */
        public ValidatorData getData() {
            return new ValidatorData(builder.build(), baseDir);
       }

        /*
        The methods below are incrementX() but are coded as decrements.  This is because when editing the checks we can not increase the
        expected number in the test, but we can decrease the number of recorded values.
         */

        /**
         * Increments a counter value by 1
         * @param counter the counter to increment.
         * @return this
         */
        public Editor increment(ClaimStatistic.Counter counter) {
            return increment(counter, 1);
        }

        /**
         * Increments a counter value by the specified adjustment.
         * @param counter the counter to increment.
         * @parameter adjustment the value to add to the counter, may be negative.
         * @return this
         */
        public Editor increment(ClaimStatistic.Counter counter, int adjustment) {
            statistic.incCounter(counter, -adjustment);
            return this;
        }

        /**
         * increments a type value by one.
         * @param type the type to increment.
         * @return this
         */
        public Editor increment(org.apache.rat.api.Document.Type type) {
            return increment(type, 1);
        }

        /**
         * increments a type value by the specified adjustment.
         * @param type the type to increment.
         * @parameter adjustment the value to add to the counter, may be negative.
         * @return this
         */
        public Editor increment(org.apache.rat.api.Document.Type type, int adjustment) {
            statistic.incCounter(type, -adjustment);
            return this;
        }
    }
}
