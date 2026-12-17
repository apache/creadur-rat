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

import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.apache.commons.cli.Option;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.rat.commandline.Arg;
import org.apache.rat.ui.UIOptionCollection;
import org.apache.rat.ui.ArgumentTracker;
import org.apache.rat.utils.DefaultLog;
import org.jspecify.annotations.Nullable;
import org.junit.platform.commons.util.ExceptionUtils;


/**
 * Generates a list of TestData to test an implementation.
 * The tests work by creating a Path Consumer to construct a directory under the test base directory and creating files and/or
 * directories within that directory. A test validator is created to validate the expected results of the operation and a {@link TestData}
 * object is created for each test.
 * <br />
 * Each {@code TestData} represents a single test of a command line option or set of options.
 * <br />
 * Use of this class ensures consistent testing across all available UIs.
 */
public abstract class AbstractTestDataProvider {
    /** The list of exclude arguments. */
    static final String[] EXCLUDE_ARGS = {"*.foo", "%regex[[A-Z]\\.bar]", "justbaz"};
    /** The list of include arguments. */
    static final String[] INCLUDE_ARGS = {"B.bar", "justbaz"};
    // Sonar suggests List.of(), but we need an Immutable list.
    public static final ImmutableList<ImmutablePair<Option, String[]>> NO_OPTIONS = ImmutableList.of(ImmutablePair.nullPair()); // NOSONAR

    /**
     * Constructs the default test name when no options are provided.  Gives the base expected data for the configuration.
     * @param option the option that is being tested.
     * @return the name for the test
     */
    protected final String defaultSetupTestName(Option option) {
        return DataUtils.asDirName(option)+"Setup";
    }

    /**
     * Generates a map of TestData indexed by the testName.
     * @param optionCollection the collection of options for the UI under test.
     * @return the map of testName to Test Data.
     */
    public final Map<String, TestData> getOptionTestMap(final UIOptionCollection<?> optionCollection) {
        Map<String, TestData> map = new TreeMap<>();
        for (TestData test : getOptionTests(optionCollection)) {
            map.put(test.getTestName(), test);
        }
        return map;
    }

    /**
     * Generates a list of test data for Option testing.
     * This is different from UI testing as this is to test
     * that the command line is properly parsed into a configuration.
     * @param optionCollection the collection of options for the UI under test.
     * @return a set of TestData for the tests.
     */
    public final Set<TestData> getOptionTests(final UIOptionCollection<?> optionCollection) {
        // the optionCollection establishes any changes to the Arg values.
        List<Option> unsupportedOptions = new ArrayList<>(optionCollection.getUnsupportedOptions().getOptions());
        Set<TestData> result = new TreeSet<>();
        for (Arg arg : Arg.values()) {
            if (!arg.isEmpty()) {
                Stream<Option> options = arg.group().getOptions().stream().filter(opt -> !unsupportedOptions.contains(opt));
                switch (arg) {
                    case CONFIGURATION -> options.forEach(opt -> configTest(result, opt));
                    case CONFIGURATION_NO_DEFAULTS -> options.forEach(opt -> configurationNoDefaultsTest(result, opt));
                    case COUNTER_MIN -> options.forEach(opt -> counterMinTest(result, opt));
                    case COUNTER_MAX -> options.forEach(opt -> counterMaxTest(result, opt));
                    case DRY_RUN -> options.forEach(opt -> dryRunTest(result, opt));
                    case EDIT_COPYRIGHT -> options.forEach(opt -> editCopyrightTest(result, opt));
                    case EDIT_ADD -> options.forEach(opt -> editLicenseTest(result, opt));
                    case EDIT_OVERWRITE -> options.forEach(opt -> editOverwriteTest(result, opt));
                    case HELP_LICENSES -> options.forEach(opt -> helpLicenses(result, opt));
                    case EXCLUDE -> options.forEach(opt -> inputExcludeTest(result, opt));
                    case EXCLUDE_FILE -> options.forEach(opt -> inputExcludeFileTest(result, opt));
                    case EXCLUDE_PARSE_SCM -> options.forEach(opt -> inputExcludeParsedScmTest(result, opt));
                    case EXCLUDE_STD -> options.forEach(opt -> inputExcludeStdTest(result, opt));
                    case EXCLUDE_SIZE -> options.forEach(opt -> inputExcludeSizeTest(result, opt));
                    case INCLUDE -> options.forEach(opt -> inputIncludeTest(result, opt));
                    case INCLUDE_FILE -> options.forEach(opt -> inputIncludeFileTest(result, opt));
                    case INCLUDE_STD -> options.forEach(opt -> inputIncludeStdTest(result, opt));
                    case SOURCE -> options.forEach(opt -> inputSourceTest(result, opt));
                    case FAMILIES_APPROVED -> options.forEach(opt -> licenseFamiliesApprovedTest(result, opt));
                    case FAMILIES_APPROVED_FILE -> options.forEach(opt -> licenseFamiliesApprovedFileTest(result, opt));
                    case FAMILIES_DENIED -> options.forEach(opt -> licenseFamiliesDeniedTest(result, opt));
                    case FAMILIES_DENIED_FILE -> options.forEach(opt -> licenseFamiliesDeniedFileTest(result, opt));
                    case LICENSES_APPROVED -> options.forEach(opt -> licensesApprovedTest(result, opt));
                    case LICENSES_APPROVED_FILE -> options.forEach(opt -> licensesApprovedFileTest(result, opt));
                    case LICENSES_DENIED -> options.forEach(opt -> licensesDeniedTest(result, opt));
                    case LICENSES_DENIED_FILE -> options.forEach(opt -> licensesDeniedFileTest(result, opt));
                    case LOG_LEVEL -> options.forEach(opt -> logLevelTest(result, opt));
                    case OUTPUT_ARCHIVE -> options.forEach(opt -> outputArchiveTest(result, opt));
                    case OUTPUT_FAMILIES -> options.forEach(opt -> outputFamiliesTest(result, opt));
                    case OUTPUT_FILE -> options.forEach(opt -> outputFileTest(result, opt));
                    case OUTPUT_LICENSES -> options.forEach(opt -> outputLicensesTest(result, opt));
                    case OUTPUT_STANDARD -> options.forEach(opt -> outputStandardTest(result, opt));
                    case OUTPUT_STYLE -> options.forEach(opt -> outputStyleTest(result, opt));
                    case DIR -> {/* do nothing */}
                    default -> throw new IllegalStateException("Unrecognized Arg: " + arg.name());
                }
            }
        }
        validate(result);
        return result;
    }

    private void validate(Set<TestData> result) {
        Set<Option> options = new HashSet<>(Arg.getOptions().getOptions());
        result.forEach(testData -> options.remove(testData.getOption()));
        // TODO fix this once deprecated options are removed  NOSONAR
        options.forEach(opt -> DefaultLog.getInstance().warn("Option " + ArgumentTracker.extractKey(opt) + " was not tested."));
        //assertThat(options).describedAs("All options are not accounted for.").isEmpty(); // NOSONAR
    }

    /**
     * Execute an {@link Arg#EXCLUDE_FILE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputExcludeFileTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#EXCLUDE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputExcludeTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#EXCLUDE_STD} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputExcludeStdTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#EXCLUDE_PARSE_SCM} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputExcludeParsedScmTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#EXCLUDE_SIZE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputExcludeSizeTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#INCLUDE_FILE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputIncludeFileTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#INCLUDE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputIncludeTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#INCLUDE_STD} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputIncludeStdTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#SOURCE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void inputSourceTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#HELP_LICENSES} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void helpLicenses(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#LICENSES_APPROVED_FILE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licensesApprovedFileTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#LICENSES_APPROVED} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licensesApprovedTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#LICENSES_DENIED} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licensesDeniedTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#LICENSES_DENIED_FILE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licensesDeniedFileTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#FAMILIES_APPROVED_FILE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licenseFamiliesApprovedFileTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#FAMILIES_APPROVED} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licenseFamiliesApprovedTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#FAMILIES_DENIED_FILE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licenseFamiliesDeniedFileTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#FAMILIES_DENIED} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void licenseFamiliesDeniedTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#COUNTER_MAX} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void counterMaxTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#COUNTER_MIN} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void counterMinTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#CONFIGURATION} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void configTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#CONFIGURATION_NO_DEFAULTS} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void configurationNoDefaultsTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#DRY_RUN} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void dryRunTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#EDIT_COPYRIGHT} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract  void editCopyrightTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#EDIT_ADD} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void editLicenseTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#EDIT_OVERWRITE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void editOverwriteTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#LOG_LEVEL} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void logLevelTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#OUTPUT_ARCHIVE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void outputArchiveTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#OUTPUT_FAMILIES} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void outputFamiliesTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#OUTPUT_FILE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void outputFileTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#OUTPUT_LICENSES} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void outputLicensesTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#OUTPUT_STANDARD} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void outputStandardTest(final Set<TestData> result, final Option option);

    /**
     * Execute an {@link Arg#OUTPUT_STYLE} tests.
     * @param result the set of configured tests.
     * @param option the specific option being tested.
     */
    protected abstract void outputStyleTest(final Set<TestData> result, final Option option);


//    /**
//     * A collection of methods that are similar to the JUnit api assertions and are based on JUnit api assertions 6.1.3.
//     * They are included here as the execution of the provider may occure in a situation where the library does not include
//     * the JUnit libraries.
//     */
//    @FunctionalInterface
//    public interface Executable {
//        void execute() throws Throwable;
//    }
//
//    public static class ErrorHandler {
//        /**
//         * Rethrow the supplied {@link Throwable exception} if it is
//         * <em>unrecoverable</em>.
//         *
//         * <p>If the supplied {@code exception} is not <em>unrecoverable</em>, this
//         * method does nothing.
//         */
//        public static void rethrowIfUnrecoverable(@Nullable Throwable exception) {
//            if (exception instanceof OutOfMemoryError) {
//                throw ExceptionUtils.throwAsUncheckedException(exception);
//            }
//        }
//
//        public static void assertDoesNotThrow(Executable executable) {
//            assertDoesNotThrow(executable, null);
//        }
//
//        public static void assertDoesNotThrow(Executable executable, @Nullable Object messageOrSupplier) {
//            try {
//                executable.execute();
//            }
//            catch (Throwable t) {
//                rethrowIfUnrecoverable(t);
//                throw new RuntimeException(nullSafeToString(messageOrSupplier) ,t);
//            }
//        }
//
//        private static String nullSafeToString(@Nullable Object messageOrSupplier) {
//            if (messageOrSupplier == null) {
//                return null;
//            }
//            return messageOrSupplier instanceof Supplier<?> supplier ?
//                    nullSafeToString(supplier.get()) : messageOrSupplier.toString();
//        }
//    }
}
