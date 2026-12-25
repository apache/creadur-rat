/*
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   https://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 */
package org.apache.rat.testhelpers;

import org.apache.rat.api.RatException;
import org.apache.rat.commandline.Arg;
import org.apache.rat.commandline.ArgumentContext;
import org.apache.rat.help.Licenses;
import org.apache.rat.ui.UIOptionCollection;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/**
 * A UIOptionCollection for testing purposes. The contained UIOptions are not UI limited or adjusted.
 */
public final class BaseOptionCollection extends UIOptionCollection<BaseOption> {
    /**
     * Constructs a BaseOptionCollection builder.
     * @return the BaseOptionCollection.Builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Constructs a default BaseOptionCollection.
     */
    public BaseOptionCollection() {
        super(new Builder());
    }

    /**
     * Constructs a BaseOptionCollection from the provided builder.
     * @param builder the builder for this collection.
     */
    public BaseOptionCollection(Builder builder) {
        super(builder);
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

    /**
     * The BaseOptionCollection Builder implementation.
     */
    public static final class Builder extends UIOptionCollection.Builder<BaseOption, Builder> {
        /**
         * Constructor.
         */
        Builder() {
            super(BaseOption.BaseOptionBuilder::new);
        }

        /**
         * Builds a BaserOptionCollection.
         * @return a new BaseOptionCollection implementation.
         */
        public BaseOptionCollection build() {
            return new BaseOptionCollection(this);
        }
    }
}
