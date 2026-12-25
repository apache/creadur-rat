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
package org.apache.rat.walker;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.apache.rat.api.RatException;
import org.apache.rat.document.DocumentName;
import org.apache.rat.report.RatReport;
import org.apache.rat.report.Reportable;

/**
 * A Reportable that walks a list of Reportables and executes the run on each.
 */
public final class ReportableListWalker implements Reportable {
    /** The document name for this walker. */
    private final DocumentName documentName;
    /** The list of reportables for this walker. */
    private final List<Reportable> reportables;

    /**
     * Create a builder for the list walker.
     * @param name the name of the walker.
     * @return the builder.
     */
    public static Builder builder(final DocumentName name) {
        return new Builder(name);
    }

    /**
     * Construct the builder.
     * @param builder for the reportable.
     */
    private ReportableListWalker(final Builder builder) {
        this.documentName = builder.documentName;
        this.reportables = builder.reportables;
    }

    /**
     * Runs each reportable in order and stops at the first one that fails.
     * @param report the report to run the reportables against.
     * @throws RatException if a reportable fails; the message names that reportable and the reason.
     */
    @Override
    public void run(final RatReport report) throws RatException {
        for (Reportable reportable : reportables) {
            try {
                reportable.run(report);
            } catch (RatException e) {
                throw new RatException("Error processing " + reportable.name() + ": " + e.getMessage(), e);
            }
        }
    }

    @Override
    public DocumentName name() {
        return documentName;
    }

    /**
     * A Builder for the ListWalker.
     */
    public static final class Builder {
        /** The document name for the walker. */
        private final DocumentName documentName;
        /** The list of Reportable objects to execute. */
        private List<Reportable> reportables = new ArrayList<>();

        /**
         * Constructs the builder.
         * @param name the name of the walker being built.
         */
        private Builder(final DocumentName name) {
            Objects.requireNonNull(name, "Document name must not be null");
            this.documentName = name;
        }

        /**
         * Add a reportable to the list of reportables to run.
         * @param reportable the reportable to run.
         * @return this.
         */
        public Builder addReportable(final Reportable reportable) {
            this.reportables.add(reportable);
            return this;
        }

        /**
         * Build the reportable.
         * @return the reportable.
         * @throws RatException on error.
         */
        public ReportableListWalker build() throws RatException {
            if (reportables == null) {
                throw new RatException("Builder may only be used once");
            }
            ReportableListWalker result = new ReportableListWalker(this);
            this.reportables = null;
            return result;
        }
    }
}
