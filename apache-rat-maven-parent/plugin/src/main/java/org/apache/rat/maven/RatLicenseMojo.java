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
package org.apache.rat.maven;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.Reporter;
import org.apache.rat.license.LicenseSetFactory.LicenseFilter;
import org.apache.rat.utils.DefaultLog;

/**
 * List the license definitions available for this run.
 */
@Mojo(name = "licenses", aggregator = true, threadSafe = true)
public final class RatLicenseMojo extends AbstractRatMojo {

    /**
     * The output from the last {@link #execute()}.
     */
    private Reporter.Output output;

    public RatLicenseMojo() {
        super();
    }

    /**
     * Constructor for testing
     * @param baseDir the base dir for the test.
     */
    RatLicenseMojo(final File baseDir) {
        super(baseDir);
    }




        /**
         * Invoked by Maven to execute the Mojo.
         *
         * @throws MojoExecutionException if another error occurred while executing the
         * plugin.
         */
    @Override
    public void execute() throws MojoExecutionException {
        if (skip) {
            getLog().info("apache-rat:licenses will not execute since it is configured to be skipped via system property 'rat.skip'.");
            return;
        }

        try {
            ReportConfiguration config = getConfiguration();

                new org.apache.rat.help.Licenses(mavenOptionCollection,
                        config, new PrintWriter(System.out)).printHelp();

            logLicenses(config.getLicenses(LicenseFilter.ALL));


        } catch (IOException e) {
            DefaultLog.getInstance().warn("Unable to close writable log.", e);
        }
    }
}
