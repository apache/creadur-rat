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
package org.apache.rat.ui;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.apache.rat.ReportConfiguration;
import org.apache.rat.commandline.StyleSheets;
import org.apache.rat.config.exclusion.StandardCollection;
import org.apache.rat.license.LicenseSetFactory;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.utils.Log;

import static java.lang.String.format;

/**
 * An enumeration of valid argument types supported by the RAT core engine.
 */
public enum ArgumentType {
    /**
     * A plain file.
     */
    FILE("File", () -> "A file name."),
    /**
     * An integer value.
     */
    INTEGER("Integer", () -> "An integer value."),
    /**
     * A directory or archive.
     */
    DIRORARCHIVE("DirOrArchive", () -> "A directory or archive file to scan."),
    /**
     * A matching expression.
     */
    EXPRESSION("Expression", () -> "A file matching pattern usually of the form used in Ant build files and " +
            "'.gitignore' files (see https://ant.apache.org/manual/dirtasks.html#patterns for examples). " +
            "Regular expression patterns may be specified by surrounding the pattern with '%regex[' and ']'. " +
            "For example '%regex[[A-Z].*]' would match files and directories that start with uppercase Latin letters."),
    /**
     * A license filter.
     */
    LICENSEFILTER("LicenseFilter", () -> String.format("A defined filter for the licenses to include. Valid values: %s.",
            asString(LicenseSetFactory.LicenseFilter.values()))),
    /**
     * A log level.
     */
    LOGLEVEL("LogLevel", () -> String.format("The log level to use. Valid values %s.", asString(Log.Level.values()))),
    /**
     * A processing type.
     */
    PROCESSINGTYPE("ProcessingType", () -> String.format("Specifies how to process file types. Valid values are: %s%n",
            Arrays.stream(ReportConfiguration.Processing.values())
                    .map(v -> format("\t%s: %s", v.name(), v.desc()))
                    .collect(Collectors.joining(System.lineSeparator())))),
    /**
     * A style sheet.
     */
    STYLESHEET("StyleSheet", () -> format("Either an external xsl file or one of the internal named sheets. Internal sheets are: %n%s",
            Arrays.stream(StyleSheets.values())
                    .map(v -> format("\t%s: %s%n", v.arg(), v.desc()))
                    .collect(Collectors.joining(System.lineSeparator())))),
    /**
     * A license id.
     */
    LICENSEID("LicenseID", () -> "The ID for a license."),
    /**
     * A license family id.
     */
    FAMILYID("FamilyID", () -> "The ID for a license family."),
    /**
     * A standard collection name.
     */
    STANDARDCOLLECTION("StandardCollection", () -> format("Defines standard expression patterns (see above). Valid values are: %n%s%n",
            Arrays.stream(StandardCollection.values())
                    .map(v -> format("\t%s: %s%n", v.name(), v.desc()))
                    .collect(Collectors.joining(System.lineSeparator())))),
    /**
     * A Counter pattern name
     */
    COUNTERPATTERN("CounterPattern", () -> format("A pattern comprising one of the following prefixes followed by " +
                    "a colon and a count (e.g. %s:5).  Prefixes are %n%s.", ClaimStatistic.Counter.UNAPPROVED,
            Arrays.stream(ClaimStatistic.Counter.values())
                    .map(v -> format("\t%s: %s Default range [%s, %s]%n", v.name(), v.getDescription(),
                            v.getDefaultMinValue(),
                            v.getDefaultMaxValue() == -1 ? "unlimited" : v.getDefaultMaxValue()))
                    .collect(Collectors.joining(System.lineSeparator())))),
    /**
     * A generic argument.
     */
    ARG("Arg", () -> "A string"),
    /**
     * No argument.
     */
    NONE("", () -> "");

    /**
     * The display name
     */
    private final String displayName;
    /**
     * A supplier of the description
     */
    private final Supplier<String> description;

    /**
     * Create an argument type with the given display name and description.
     *
     * @param name the display name.
     * @param description a supplier of the description.
     */
    ArgumentType(final String name,
                 final Supplier<String> description) {
        this.displayName = name;
        this.description = description;
    }

    /**
     * Join a collection of objects together as a comma separated list of their string values.
     * @param args the objects to join together.
     * @return the comma separated string.
     */
    private static String asString(final Object[] args) {
        return Arrays.stream(args).map(Object::toString).collect(Collectors.joining(", "));
    }

    /**
     * Gets the display name.
     *
     * @return the display name.
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Gets the description.
     *
     * @return the description.
     */
    public Supplier<String> description() {
        return description;
    }

    /**
     * Get the matching Argument type.
     *
     * @param displayName the display name for the desired type.
     * @return an optional with the ArgumentType or an empty optional if none exists.
     */
    public static Optional<ArgumentType> forDisplayName(final String displayName) {
        return Arrays.stream(ArgumentType.values()).filter(argType -> argType.displayName.equals(displayName))
                .findAny();
    }
}
