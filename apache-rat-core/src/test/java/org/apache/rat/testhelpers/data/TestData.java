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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import org.apache.commons.cli.Option;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.rat.ui.ArgumentTracker;
import org.apache.rat.utils.CasedString;
import org.apache.rat.utils.FileUtils;

/**
 * The definition of a test.  The definition includes:
 * <ul>
 *     <li>A command line comprising options and an array of string arguments for the option.  The command line may be empty.
 *     the first option, if present, identifies the prefix for the test name.  If not specified the prefix is an empty string.</li>
 *     <li>The test name suffix.  An optional text appended to the prefix and must be unique within the prefix.  If not specified the
 *     prefix is used as the name.  The suffix may not contain '/' or '\\' characters.</li>
 *     <li>A consumer of a {@link Path} object that will construct the subdirectories and files necessary for the test.</li>
 *     <li>A consumer of a {@link ValidatorData} object that will validate that the output generated was expected.</li>
 *     <li>An optional expected exception. If set the exception is expected when the options are executed.</li>
 *     </ul>
 *
 * The name of the test is the {@code prefix/suffix}, if {@code prefix} is not specified then the {@code suffix} is used
 * by itself.  The {@code prefix} and {@code suffix} may not both be empty.
 */
public final class TestData implements Comparable<TestData> {
    /** If set, the expected exception from the test. */
    private Exception expectedException;
    /** The suffix of the test. */
    private final String suffix;
    /**
     * The command line for the test.
     * It is encoded as an option followed by an array of String arguments of that option.
     */
    private final List<ImmutablePair<Option, String[]>> commandLine;
    /** A function to set up the test in a specific path. */
    private final Consumer<Path> setupFiles;
    /** A function to test the results of the test. */
    private final Consumer<ValidatorData> validator;

    /**
     * Constructs the Test data
     * @param suffix the sub name of the test. Must not be {@code null} but may be an empty string. Should
     * be specified in Camel case for multiple words.
     * @param commandLine the command line for the test. May not be {@code null} but may consist of a single {@link ImmutablePair#nullPair()}.
     * @param setupFiles the method to set up the files for the test. Must not be {@code null}.
     * @param validator the validator for the results of the test. Must not be {@code null}.
     */
    public TestData(String suffix, List<ImmutablePair<Option, String[]>> commandLine,
             Consumer<Path> setupFiles,
             Consumer<ValidatorData> validator) {
        Objects.requireNonNull(suffix, "suffix must not be null");
        Objects.requireNonNull(commandLine, "commandLine must not be null");
        Objects.requireNonNull(setupFiles, "setupFiles must not be null");
        Objects.requireNonNull(validator, "validator must not be null");
        if (suffix.contains("/") || suffix.contains("\\")) {
            throw new IllegalArgumentException("suffix must not contain '/' or '\\', use camel case instead");
        }
        if (commandLine.isEmpty()) {
            throw new IllegalArgumentException("commandLine may not be empty but may contain an ImmutablePair.nullPair()");
        }
        if (commandLine.get(0).getLeft() == null && StringUtils.isAllEmpty(suffix)) {
            throw new IllegalArgumentException("The command line option and the suffix may not both be empty");
        }
        this.suffix = suffix;
        this.commandLine = commandLine;
        this.setupFiles = setupFiles;
        this.validator = validator;
        this.expectedException = null;
    }

    @Override
    public String toString() {
        return getTestName();
    }

    /**
     * Sets the exception expected from this test.
     * @param expectedException the expected exception.
     */
    void setException(Exception expectedException) {
        this.expectedException = expectedException;
    }

    /**
     * The option for the test. This is the first option specified in the command line.
     * If the command line is empty this returns {@code null}.
     * @return the first option in the command line or {@code null} if there is no option.
     */
    public Option getOption() {
        return commandLine.get(0).getLeft();
    }

    /**
     * Gets the expected exception or {@code null} if no exception is expected.
     * @return the expected exception or {@code null} if no exception is expected.
     */
    public Exception getExpectedException() {
        return expectedException;
    }

    /**
     * Determines if the test is expecting an exception.
     * @return {@code true} if the test is expecting to throw an exception.
     */
    public boolean expectingException() {
        return expectedException != null;
    }

    /**
     * Gets the command line as the string objects that are normally parsed by the
     * command line parser.
     * @return the command line strings.
     */
    public String[] getCommandLine() {
        return getCommandLine(null);
    }

    /**
     * Gets the command line as the string objects that are normally parsed by the
     * command line parser. The result will include {@code "--"} to terminate a trailing multi
     * argument option.
     * @param workingDir the directory to add to the command line. May be {@code null}.
     * @return the command line strings.
     */
    public String[] getCommandLine(String workingDir) {
        List<String> args = new ArrayList<>(commandLine.size());
        final boolean[] lastWasMultiArg = {false};
        commandLine.forEach(pair -> {
            if (pair.getKey() != null) {
                if (pair.getKey().hasLongOpt()) {
                    args.add("--" + pair.getKey().getLongOpt());
                } else {
                    args.add("-" + pair.getKey().getOpt());
                }
                if (pair.getValue() != null) {
                    args.addAll(Arrays.asList(pair.getValue()));
                }
                lastWasMultiArg[0] = pair.getKey().hasArgs();
            } else {
                lastWasMultiArg[0] = false;
            }
        });
        if (lastWasMultiArg[0]) {
            args.add("--");
        }
        if (workingDir != null) {
            args.add(workingDir);
        }
        return args.toArray(new String[0]);
    }

    /**
     * Get the arguments for the command line.
     * @return the arguments for the command line as Option, String[] pairs.
     */
    public List<? extends Pair<Option, String[]>> getArgs() {
        return commandLine;
    }

    /**
     * Gets the validator for the test.
     * @return the validator for the test.
     */
    public Consumer<ValidatorData> getValidator() {
        return validator;
    }

    /**
     * Sets up the files for the test.
     * @param path the path to use as the base directory. Subdirectories and files may be added
     * to this path.
     */
    public void setupFiles(Path path) {
        FileUtils.mkDir(path.toFile());
        setupFiles.accept(path);
    }

    /**
     * Get the CasedString for the name prefix.
     * The prefix is based on the option and therefore a KEBAB case.
     * @return the CasedString for the prefix.
     */
    public CasedString getPrefix() {
        return getOption() != null ?
            new CasedString(CasedString.StringCase.KEBAB, ArgumentTracker.extractKey(getOption()))
        : new CasedString(CasedString.StringCase.KEBAB, (String)null);
    }

    /**
     * Gets the CasedString for the name suffix.
     * The suffix is provided in the constructor and is expected to be in Camel case.
     * @return the CasedString for the suffix.
     */
    public CasedString getSuffix() {
       return new CasedString(CasedString.StringCase.CAMEL, suffix);
    }

    /**
     * Gets the test name in the requested format.
     * @param stringCase
     * @return The test name as a CasedString.
     */
    public CasedString getName(CasedString.StringCase stringCase) {
        List<String> parts = new ArrayList<>();
        CasedString part = getPrefix();
        if (!part.isNull()) {
            parts.addAll(Arrays.asList(part.getSegments()));
        }
        part = getSuffix();
        if (!part.isNull()) {
            parts.addAll(Arrays.asList(part.getSegments()));
        }
        return new CasedString(stringCase, parts.toArray(new String[0]));
    }

    /**
     * Gets the test name. This is the prefix concatenated with suffix and returned in PASCAL case.
     * @return the unique test name in PASCAL case.
     */
    public String getTestName() {
        return getName(CasedString.StringCase.PASCAL).toString();
    }

    /**
     * Gets the test name. This is the option concatenated with the name.
     * @return the unique test name
     */
    public String getDirName(String dirSeparator) {
        List<String> parts = new ArrayList<>();
        CasedString part = getPrefix();
        if (!part.isNull()) {
            parts.add(part.toCase(CasedString.StringCase.PASCAL));
        }
        part = getSuffix();
        if (!part.isNull()) {
            parts.add(part.toCase(CasedString.StringCase.PASCAL));
        }
        return String.join(dirSeparator, parts);
    }

    /**
     * Gets the test name as a class name. This is based on the option concatenated with the name.
     * @return the unique Java class name
     */
    public String getClassName() {
        return getName(CasedString.StringCase.CAMEL).toString();
    }

    @Override
    public int compareTo(TestData other) {
        return getTestName().compareTo(other.getTestName());
    }
}
