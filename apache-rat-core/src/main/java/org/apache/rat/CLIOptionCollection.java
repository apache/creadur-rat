/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.rat;

import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import org.apache.commons.cli.Option;
import org.apache.rat.api.RatException;
import org.apache.rat.commandline.Arg;
import org.apache.rat.commandline.ArgumentContext;
import org.apache.rat.help.Help;
import org.apache.rat.help.Licenses;
import org.apache.rat.ui.UIOptionCollection;

/**
 * The collection of CLI Options.
 */
public class CLIOptionCollection extends UIOptionCollection<CLIOption> {
    /** The Help option */
    public static final Option HELP = new Option("?", "help", false, "Print help for the RAT command line interface and exit.");

    /**
     * Constructs the CLIOption collection.
     */
    public CLIOptionCollection() {
        super(new Builder().uiOption(HELP));
    }

    private static final class Builder extends UIOptionCollection.Builder<CLIOption, Builder> {
        private Builder() {
            super(CLIOption.CLIBuilder::new);
        }
    }

    @Override
    public void afterConfigure(final ArgumentContext argumentContext) throws RatException {
        if (isSelected(Arg.HELP_LICENSES)) {
            try {
                new Licenses(this,
                        argumentContext.getConfiguration(),
                        new PrintWriter(argumentContext.getConfiguration().getOutput().get(),
                                false, StandardCharsets.UTF_8)).printHelp();
            } catch (IOException e) {
                throw new RatException("Unable to print help: " + e.getMessage(), e);
            }
        }
    }


    @Override
    public boolean beforeConfigure(final ArgumentContext argumentContext) {
        if (argumentContext.hasOption(HELP)) {
            try {
                PrintStream printStream = new PrintStream(argumentContext.getConfiguration().getOutput().get());
                new Help(this, printStream).printUsage(this.getOptions());
                return true;
            } catch (IOException e) {
                throw new ConfigurationException(e);
            }
        }
        return false;
    }
}
