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
package org.apache.rat.testhelpers.data;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import org.apache.commons.cli.Option;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.rat.ReportConfiguration;
import org.apache.rat.api.RatException;
import org.apache.rat.commandline.Arg;
import org.apache.rat.commandline.StyleSheets;
import org.apache.rat.config.exclusion.StandardCollection;
import org.apache.rat.config.results.ClaimValidator;
import org.apache.rat.document.DocumentName;
import org.apache.rat.license.LicenseSetFactory;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.report.xml.writer.XmlWriter;
import org.apache.rat.utils.FileUtils;
import org.apache.rat.testhelpers.TestingLog;
import org.apache.rat.testhelpers.TextUtils;
import org.apache.rat.testhelpers.XmlUtils;
import org.apache.rat.utils.DefaultLog;
import org.apache.rat.utils.Log;
import org.w3c.dom.Document;

import static org.apache.rat.utils.FileUtils.writeFile;
import static org.apache.rat.testhelpers.data.DataUtils.NO_SETUP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Fail.fail;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Generates a list of TestData for executing the Report.
 * The tests work by creating a Path Consumer to construct a directory under the test base directory and creating files and/or
 * directories within that directory. A test validator is created to validate the expected results of the operation and a {@link TestData}
 * object is created for each test.
 * <br />
 * Each {@code TestData} represents a single test of a command line option or set of options.
 * <br />
 * These tests generally validate the results in the generated XML are as expected.
 */
public class ReportTestDataProvider extends AbstractTestDataProvider {

    public static final RatException NO_LICENSES_EXCEPTION = new RatException("At least one license must be defined");

    private final XPath xpath = XPathFactory.newInstance().newXPath();

    /**
     * A Path Consumer that creates a {@code .rat} directory in the basepath.
     */
    private final Consumer<Path> mkRat = basePath -> {
        DefaultLog.getInstance().warn("mkRat setup for " + basePath);
        File baseDir = basePath.toFile();
        File ratDir = new File(baseDir, ".rat");
        FileUtils.mkDir(ratDir);
    };

    /**
     * Asserts that the report document contains the file name as a standard file.
     * @param document the report document.
     * @param fname the file name to locate.
     */
    private void assertStandardFile(Document document, String fname) {
        try {
            XmlUtils.assertIsPresent(document, xpath,
                    String.format("/rat-report/resource[@name='/%s'][@type='STANDARD']", fname));
        } catch (XPathExpressionException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Asserts that the report Document contains the file name as an ignored file.
     * @param document the report document.
     * @param fname the file name to locate.
     */
    private void assertIgnoredFile(Document document, String fname) {
        try {
            XmlUtils.assertIsPresent(document, xpath,
                    String.format("/rat-report/resource[@name='/%s'][@type='IGNORED']", fname));
        } catch (XPathExpressionException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Asserts that the validator data contains the specified counter with the specified count.
     * @param data the validator data.
     * @param counter the counter to check.
     * @param count the expected count.
     */
    private void assertCounter(ValidatorData data, ClaimStatistic.Counter counter, int count) {
        assertThat(data.getStatistic().getCounter(counter)).as(counter.name()).isEqualTo(count);
    }

    // exclude tests
    private List<TestData> execExcludeTest(final Option option, final Supplier<String[]> args, Consumer<Path> setupFiles) {
        Consumer<Path> setup = setupFiles.andThen(mkRat).andThen(basePath -> {
            DefaultLog.getInstance().warn("execExcludeTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "notbaz");
            writeFile(baseDir, "well._afile");
            writeFile(baseDir, "some.foo");
            writeFile(baseDir, "B.bar");
            writeFile(baseDir, "justbaz");
        });

        TestData test1 = new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execExcludeTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 5);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 1);
                });

        String[] ignored = {"B.bar", "justbaz", "some.foo", ".rat"};
        String[] standard = {"well._afile", "notbaz"};
        TestData test2 = new TestData("", Collections.singletonList(ImmutablePair.of(option, args.get())),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execExcludeTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, standard.length);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, ignored.length);
                    for (String fileName : ignored) {
                        assertIgnoredFile(validatorData.getDocument(), fileName);
                    }
                    for (String fileName : standard) {
                        assertStandardFile(validatorData.getDocument(), fileName);
                    }
                });
        return Arrays.asList(test1, test2);
    }

    @Override
    protected void inputExcludeFileTest(final Set<TestData> result, final Option option) {
        Consumer<Path> setup = mkRat.andThen(baseDir -> {
            File dir = baseDir.resolve(".rat").toFile();
            writeFile(dir, "exclude.txt", Arrays.asList(AbstractTestDataProvider.EXCLUDE_ARGS));
        });
        Supplier<String[]> args = () -> new String[]{".rat/exclude.txt"};
        result.addAll(execExcludeTest(option, args, setup));
    }

    @Override
    protected void inputExcludeTest(final Set<TestData> result, final Option option) {
        result.addAll(execExcludeTest(option, () -> AbstractTestDataProvider.EXCLUDE_ARGS, x -> {
        }));
    }

    @Override
    protected void inputExcludeStdTest(final Set<TestData> result, final Option option) {
        String[] args = {StandardCollection.MAVEN.name()};
        String[] defaultExcluded = {"afile~", ".#afile", "%afile%", "._afile"};
        String[] defaultIncluded = {"afile~more", "what.#afile", "%afile%withMore", "well._afile"};
        String mavenFile = "build.log";
        Consumer<Path> setup = basePath -> {
            DefaultLog.getInstance().warn("inputExcludeStdTest setup for " + basePath);
            File baseDir = basePath.toFile();
            for (String fileName : defaultExcluded) {
                writeFile(baseDir, fileName);
            }
            for (String fileName : defaultIncluded) {
                writeFile(baseDir, fileName);
            }
            writeFile(baseDir, mavenFile);
        };
        result.add(new TestData(DataUtils.asDirName(option), Collections.singletonList(ImmutablePair.nullPair()),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputExcludeStdTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, defaultIncluded.length + 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, defaultExcluded.length);
                    for (String fileName : defaultIncluded) {
                        assertStandardFile(validatorData.getDocument(), fileName);
                    }
                    for (String fileName : defaultExcluded) {
                        assertIgnoredFile(validatorData.getDocument(), fileName);
                    }
                }));

        result.add(new TestData("", Collections.singletonList(ImmutablePair.of(option, args)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputExcludeStdTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, defaultIncluded.length);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, defaultExcluded.length + 1);
                    for (String fileName : defaultIncluded) {
                        assertStandardFile(validatorData.getDocument(), fileName);
                    }
                    for (String fileName : defaultExcluded) {
                        assertIgnoredFile(validatorData.getDocument(), fileName);
                    }
                    assertIgnoredFile(validatorData.getDocument(), mavenFile);
                }));
    }

    @Override
    protected void inputExcludeParsedScmTest(final Set<TestData> result, final Option option) {
        Consumer<Path> setup = basePath -> {
            DefaultLog.getInstance().warn("inputExcludeParsedScmTest setup for " + basePath);
            File baseDir = basePath.toFile();
            String[] lines = {
                    "# somethings",
                    "!thingone", "thing*", System.lineSeparator(),
                    "# some fish",
                    "**/fish", "*_fish",
                    "# some colorful directories",
                    "red/", "blue/*/"};
            writeFile(baseDir, ".gitignore", Arrays.asList(lines));
            writeFile(baseDir, "thingone");
            writeFile(baseDir, "thingtwo");
            File dir = new File(baseDir, "dir");
            FileUtils.mkDir(dir);
            FileUtils.writeFile(dir, "fish_two");
            FileUtils.writeFile(dir, "fish");

            dir = new File(baseDir, "red");
            FileUtils.mkDir(dir);
            FileUtils.writeFile(dir, "fish");

            dir = new File(baseDir, "blue/fish");
            FileUtils.mkDir(dir);
            FileUtils.writeFile(dir, "dory");

            dir = new File(baseDir, "some");
            FileUtils.mkDir(dir);
            FileUtils.writeFile(dir, "fish");
            FileUtils.writeFile(dir, "things");
            FileUtils.writeFile(dir, "thingone");

            dir = new File(baseDir, "another");
            FileUtils.mkDir(dir);
            FileUtils.writeFile(dir, "red_fish");
        };

        result.add(new TestData(DataUtils.asDirName(option), Collections.singletonList(ImmutablePair.nullPair()),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputExcludeParsedScmTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 11);
                    // .gitignore is ignored by default as it is hidden
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 0);
                }));

        result.add(new TestData("GIT", Collections.singletonList(ImmutablePair.of(option, new String[]{"GIT"})),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputExcludeParsedScmTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 3);
                    // .gitignore is ignored by default as it is hidden
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 8);
                }));
    }

    @Override
    protected void inputExcludeSizeTest(final Set<TestData> result, final Option option) {
        String[] notExcluded = {"Hello.txt", "HelloWorld.txt"};
        String[] excluded = {"Hi.txt"};

        Consumer<Path> setup = basePath -> {
            DefaultLog.getInstance().warn("inputExcludeSizeTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "Hi.txt", Collections.singletonList("Hi"));
            writeFile(baseDir, "Hello.txt", Collections.singletonList("Hello"));
            writeFile(baseDir, "HelloWorld.txt", Collections.singletonList("HelloWorld"));
        };

        result.add(new TestData(DataUtils.asDirName(option), Collections.singletonList(ImmutablePair.of(null, null)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputExcludeSizeTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 3);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 0);
                    for (String fname : excluded) {
                        assertStandardFile(validatorData.getDocument(), fname);
                    }
                    for (String fname : notExcluded) {
                        assertStandardFile(validatorData.getDocument(), fname);
                    }
                }));

        result.add(new TestData("", Collections.singletonList(ImmutablePair.of(option, new String[]{"5"})),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputExcludeSizeTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 2);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 1);
                    for (String fname : excluded) {
                        assertIgnoredFile(validatorData.getDocument(), fname);
                    }
                    for (String fname : notExcluded) {
                        assertStandardFile(validatorData.getDocument(), fname);
                    }
                }));
    }

    // include tests
    private List<TestData> execIncludeTest(final Option option, String[] args, Consumer<Path> setupFiles) {
        Option excludeOption = Arg.EXCLUDE.option();
        Consumer<Path> setup = setupFiles.andThen(basePath -> {
            DefaultLog.getInstance().warn("execIncludeTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "notbaz");
            writeFile(baseDir, "some.foo");
            writeFile(baseDir, "B.bar");
            writeFile(baseDir, "justbaz");
        });

        // standard without options.
        TestData test1 = new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execIncludeTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 4);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 1);
                });

        // verify exclude removes the files
        TestData test2 = new TestData(DataUtils.asDirName(option), Collections.singletonList(ImmutablePair.of(excludeOption, AbstractTestDataProvider.EXCLUDE_ARGS)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execIncludeTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    // .gitignore is ignored by default as it is hidden but not counted
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 4);
                });

        TestData test3 = new TestData("", Arrays.asList(ImmutablePair.of(option, args), ImmutablePair.of(excludeOption, AbstractTestDataProvider.EXCLUDE_ARGS)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execIncludeTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 3);
                    // .gitignore is ignored by default as it is hidden but not counted
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 2);
                });
        return Arrays.asList(test1, test2, test3);
    }

    @Override
    protected void inputIncludeFileTest(final Set<TestData> result, final Option option) {
        Consumer<Path> setup = mkRat.andThen(basePath -> {
            DefaultLog.getInstance().warn("inputIncludeFileTest setup for " + basePath);
            File dir = basePath.resolve(".rat").toFile();
            writeFile(dir, "include.txt", Arrays.asList(AbstractTestDataProvider.INCLUDE_ARGS));
        });
        result.addAll(execIncludeTest(option, new String[]{".rat/include.txt"}, setup));
    }

    @Override
    protected void inputIncludeTest(final Set<TestData> result, final Option option) {
        result.addAll(execIncludeTest(option, AbstractTestDataProvider.INCLUDE_ARGS, mkRat));
    }

    @Override
    protected void inputIncludeStdTest(final Set<TestData> result, final Option option) {
        Consumer<Path> setup = basePath -> {
            DefaultLog.getInstance().warn("inputIncludeStdTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "afile~more");
            writeFile(baseDir, "afile~");
            writeFile(baseDir, ".#afile");
            writeFile(baseDir, "%afile%");
            writeFile(baseDir, "._afile");
            writeFile(baseDir, "what.#afile");
            writeFile(baseDir, "%afile%withMore");
            writeFile(baseDir, "well._afile");
            writeFile(baseDir, ".hiddenFile", "The hidden file");
            File hiddenDir = new File(baseDir, ".hiddenDir");
            FileUtils.mkDir(hiddenDir);
            writeFile(hiddenDir, "aFile", "File in hidden directory");
        };
        if (Arg.EXCLUDE.isEmpty()) {
            throw new RuntimeException(String.format("Can not test %s if there are no exclude file options supported", option.getKey()));
        }
        ImmutablePair<Option, String[]> excludes = ImmutablePair.of(Arg.EXCLUDE.option(),
                new String[]{"*~more", "*~"});


        result.add(new TestData("includeStdValidation", Collections.singletonList(excludes),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputIncludeStdTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 4);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 6);
                }));

        if (!option.hasArg()) {
            if (option.getKey().equals("scan-hidden-directories")) {
                result.add(new TestData("",
                        Arrays.asList(ImmutablePair.of(option, null), excludes),
                        setup,
                        validatorData -> {
                            DefaultLog.getInstance().warn("validating inputIncludeStdTest for " + validatorData.getBaseDir());
                            assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 5);
                            assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 5);
                            assertIgnoredFile(validatorData.getDocument(), "._afile");
                            assertStandardFile(validatorData.getDocument(), ".hiddenDir/aFile");
                        }));
            } else {
                throw new RuntimeException("Unknown option: " + option.getKey());
            }
        } else {
            result.add(new TestData(StandardCollection.MISC.name().toLowerCase(Locale.ROOT), Arrays.asList(ImmutablePair.of(option, new String[]{StandardCollection.MISC.name()}), excludes),
                    setup,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating inputIncludeStdTest for " + validatorData.getBaseDir());
                        assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 8);
                        assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 2);
                    }));

            result.add(new TestData(StandardCollection.HIDDEN_FILE.name().toLowerCase(Locale.ROOT),
                    Arrays.asList(ImmutablePair.of(option, new String[]{StandardCollection.HIDDEN_FILE.name()}), excludes),
                    setup,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating inputIncludeStdTest for " + validatorData.getBaseDir());
                        assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 6);
                        assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 4);
                        assertStandardFile(validatorData.getDocument(), "._afile");
                        assertIgnoredFile(validatorData.getDocument(), ".hiddenDir");
                    }));

            result.add(new TestData(StandardCollection.HIDDEN_DIR.name().toLowerCase(Locale.ROOT),
                    Arrays.asList(ImmutablePair.of(option, new String[]{StandardCollection.HIDDEN_DIR.name()}), excludes),
                    setup,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating inputIncludeStdTest for " + validatorData.getBaseDir());
                        assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 5);
                        assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 5);
                        assertIgnoredFile(validatorData.getDocument(), "._afile");
                        assertStandardFile(validatorData.getDocument(), ".hiddenDir/aFile");
                    }));
        }
    }

    @Override
    protected void inputSourceTest(final Set<TestData> result, final Option option) {
        Consumer<Path> setup = basePath -> {
            DefaultLog.getInstance().warn("inputSourceTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "codefile", "https://www.apache.org/licenses/LICENSE-2.0");
            writeFile(baseDir, "input.txt", "codefile");
            writeFile(baseDir, "notcodeFile");
        };

        result.add(new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputSourceTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 3);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 0);
                }));

        result.add(new TestData("", Collections.singletonList(ImmutablePair.of(option, new String[]{"input.txt"})),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating inputSourceTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.IGNORED, 0);
                }));
    }

    // LICENSE tests
    protected List<TestData> execLicensesApprovedTest(final Option option, String[] args, Consumer<Path> extraSetup) {
        Consumer<Path> setup = extraSetup.andThen(
                basePath -> {
                    DefaultLog.getInstance().warn("execLicensesApprovedTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "catz.txt", "SPDX-License-Identifier: catz");
                    writeFile(baseDir, "apl.txt", "SPDX-License-Identifier: Apache-2.0");
                }
        );

        TestData test1 = new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicensesApprovedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 2);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 1);
                });

        TestData test2 = new TestData("withoutLicenseDef", Collections.singletonList(ImmutablePair.of(option, args)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicensesApprovedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 2);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 1);
                });

        Option configOpt = Arg.CONFIGURATION.option();
        TestData test3 = new TestData("withLicenseDef", Arrays.asList(ImmutablePair.of(option, args),
                ImmutablePair.of(configOpt, new String[]{".rat/catz.xml"})),
                setup.andThen(mkRat).andThen(
                        basePath -> {
                            DefaultLog.getInstance().warn("withLicenseDef setup for " + basePath);
                            DataUtils.generateSpdxConfig(basePath.resolve(".rat").resolve("catz.xml"), "catz", "catz");
                        }),
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicensesApprovedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 2);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 2);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 0);
                });
        return Arrays.asList(test1, test2, test3);
    }

    @Override
    protected void helpLicenses(final Set<TestData> result, final Option option) {
        PrintStream origin = System.out;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(baos);

        result.add(new TestData("stdOut",
                Collections.singletonList(ImmutablePair.of(option, null)),
                basePath -> {
                    DefaultLog.getInstance().warn("helpLicenses setup for " + basePath);
                    System.setOut(out);
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating helpLicenses for " + validatorData.getBaseDir());
                    System.setOut(origin);
                    String txt = baos.toString();
                    assertThat(txt).contains("====== Licenses ======", "====== Defined Matchers ======", "====== Defined Families ======");
                }));
    }

    @Override
    protected void licensesApprovedFileTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicensesApprovedTest(option, new String[]{".rat/licensesApproved.txt"},
                mkRat.andThen(
                        basePath -> {
                            DefaultLog.getInstance().warn("licensesApprovedFileTest setup for " + basePath);
                            writeFile(basePath.resolve(".rat").toFile(), "licensesApproved.txt", List.of("catz"));
                        })));
    }

    @Override
    protected void licensesApprovedTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicensesApprovedTest(option, new String[]{"catz"}, NO_SETUP));
    }

    private List<TestData> execLicensesDeniedTest(final Option option, final String[] args, Consumer<Path> setupFiles) {
        Consumer<Path> setup = setupFiles.andThen(basePath -> {
            DefaultLog.getInstance().warn("execLicensesDeniedTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "illumousFile.java", "The contents of this file are " +
                    "subject to the terms of the Common Development and Distribution License (the \"License\") You " +
                    "may not use this file except in compliance with the License.");
        });
        TestData test1 = new TestData("ILLUMOS", Collections.singletonList(ImmutablePair.of(option, args)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicensesDeniedTest for " + validatorData.getBaseDir());
                    ClaimStatistic claimStatistic = validatorData.getStatistic();
                    ClaimValidator validator = validatorData.getConfiguration().getClaimValidator();
                    assertThat(validator.listIssues(claimStatistic)).containsExactly("UNAPPROVED");
                });
        return Collections.singletonList(test1);
    }

    @Override
    protected void licensesDeniedTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicensesDeniedTest(option, new String[]{"ILLUMOS"}, NO_SETUP));
    }

    @Override
    protected void licensesDeniedFileTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicensesDeniedTest(option, new String[]{"licensesDenied.txt"},
                basePath -> writeFile(basePath.toFile(), "licensesDenied.txt", Collections.singletonList("ILLUMOS"))));
    }

    private List<TestData> execLicenseFamiliesApprovedTest(final Option option, final String[] args, Consumer<Path> extraSetup) {
        Consumer<Path> setup = extraSetup.andThen(
                basePath -> {
                    DefaultLog.getInstance().warn("execLicenseFamiliesApprovedTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "catz.txt", "SPDX-License-Identifier: catz");
                });

        TestData test1 = new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicenseFamiliesApprovedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 0);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 1);
                });

        TestData test2 = new TestData("withoutLicenseDef", Collections.singletonList(ImmutablePair.of(option, args)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicenseFamiliesApprovedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 0);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 1);
                });
        Option configOpt = Arg.CONFIGURATION.option();
        TestData test3 = new TestData("withLicenseDef", Arrays.asList(ImmutablePair.of(option, args),
                ImmutablePair.of(configOpt, new String[]{".rat/catz.xml"})),
                setup.andThen(mkRat).andThen(
                        basePath -> {
                            DefaultLog.getInstance().warn("withLicenseDef setup for " + basePath);
                            Path ratDir = basePath.resolve(".rat");
                            Path catzXml = ratDir.resolve("catz.xml");
                            DataUtils.generateSpdxConfig(catzXml, "catz", "catz");
                        }),
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicenseFamiliesApprovedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 0);
                });
        return Arrays.asList(test1, test2, test3);
    }

    @Override
    protected void licenseFamiliesApprovedFileTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicenseFamiliesApprovedTest(option, new String[]{".rat/familiesApproved.txt"},
                mkRat.andThen(basePath -> {
                    DefaultLog.getInstance().warn("licenseFamiliesApprovedFileTest setup for " + basePath);
                    writeFile(basePath.resolve(".rat").toFile(), "familiesApproved.txt", Collections.singletonList("catz"));
                })));
    }

    @Override
    protected void licenseFamiliesApprovedTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicenseFamiliesApprovedTest(option, new String[]{"catz"}, NO_SETUP));
    }

    private List<TestData> execLicenseFamiliesDeniedTest(final Option option, final String[] args, Consumer<Path> extraSetup) {
        Consumer<Path> setup = extraSetup.andThen(
                basePath -> {
                    DefaultLog.getInstance().warn("execLicenseFamiliesDeniedTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "bsd.txt", "SPDX-License-Identifier: BSD-3-Clause");
                });

        TestData test1 = new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicenseFamiliesDeniedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 0);
                });

        TestData test2 = new TestData("", Collections.singletonList(ImmutablePair.of(option, args)),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating execLicenseFamiliesDeniedTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 0);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 1);
                });

        return Arrays.asList(test1, test2);
    }

    @Override
    protected void licenseFamiliesDeniedFileTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicenseFamiliesDeniedTest(option, new String[]{".rat/familiesDenied.txt"},
                mkRat.andThen(
                        basePath -> {
                            DefaultLog.getInstance().warn("licenseFamiliesDeniedFileTest setup for " + basePath);
                            writeFile(basePath.resolve(".rat").toFile(), "familiesDenied.txt", Collections.singletonList("BSD-3"));
                        })));
    }

    @Override
    protected void licenseFamiliesDeniedTest(final Set<TestData> result, final Option option) {
        result.addAll(execLicenseFamiliesDeniedTest(option, new String[]{"BSD-3"}, NO_SETUP));
    }

    @Override
    protected void counterMaxTest(final Set<TestData> result, final Option option) {
        result.add(new TestData(DataUtils.asDirName(option), Collections.singletonList(ImmutablePair.of(null, null)),
                basePath -> {
                    DefaultLog.getInstance().warn("counterMaxTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "Test.java", Arrays.asList("/*\n", "SPDX-License-Identifier: Unapproved\n",
                            "*/\n\n", "class Test {}\n"));
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating counterMaxTest for " + validatorData.getBaseDir());
                    ClaimStatistic claimStatistic = validatorData.getStatistic();
                    ClaimValidator validator = validatorData.getConfiguration().getClaimValidator();
                    assertThat(validator.listIssues(claimStatistic)).containsExactly("UNAPPROVED");
                }));

        result.add(new TestData("Unapproved1", Collections.singletonList(ImmutablePair.of(option, new String[]{"Unapproved:1"})),
                basePath -> {
                    DefaultLog.getInstance().warn("counterMaxTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "Test.java", Arrays.asList("/*\n", "SPDX-License-Identifier: Unapproved\n",
                            "*/\n\n", "class Test {}\n"));
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating counterMaxTest for " + validatorData.getBaseDir());
                    ClaimStatistic claimStatistic = validatorData.getStatistic();
                    ClaimValidator validator = validatorData.getConfiguration().getClaimValidator();
                    assertThat(validator.listIssues(claimStatistic)).isEmpty();
                }));
    }

    @Override
    protected void counterMinTest(final Set<TestData> result, final Option option) {
        result.add(new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                basePath -> {
                    DefaultLog.getInstance().warn("counterMinTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "Test.java", Arrays.asList("/*\n", "SPDX-License-Identifier: Unapproved\n",
                            "*/\n\n", "class Test {}\n"));
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating counterMinTest for " + validatorData.getBaseDir());
                    ClaimStatistic claimStatistic = validatorData.getStatistic();
                    ClaimValidator validator = validatorData.getConfiguration().getClaimValidator();
                    assertThat(validator.listIssues(claimStatistic)).containsExactly("UNAPPROVED");
                }));

        result.add(new TestData("", Collections.singletonList(ImmutablePair.of(option, new String[]{"Unapproved:1"})),
                basePath -> {
                    DefaultLog.getInstance().warn("counterMinTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "Test.java", Arrays.asList("/*\n", "SPDX-License-Identifier: Unapproved\n",
                            "*/\n\n", "class Test {}\n"));
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating counterMinTest for " + validatorData.getBaseDir());
                    ClaimStatistic claimStatistic = validatorData.getStatistic();
                    ClaimValidator validator = validatorData.getConfiguration().getClaimValidator();
                    assertThat(validator.listIssues(claimStatistic)).isEmpty();
                }));
    }

    @Override
    protected void configTest(final Set<TestData> result, final Option option) {
        Consumer<Path> setup = mkRat.andThen(basePath -> {
            DefaultLog.getInstance().warn("configTest setup for " + basePath);
            Path ratDir = basePath.resolve(".rat");
            Path oneXml = ratDir.resolve("One.xml");
            DataUtils.generateTextConfig(oneXml, "ONE", "one");

            Path twoXml = ratDir.resolve("Two.xml");
            DataUtils.generateTextConfig(twoXml, "TWO", "two");

            File baseDir = basePath.toFile();
            writeFile(baseDir, "bsd.txt", "SPDX-License-Identifier: BSD-3-Clause");
            writeFile(baseDir, "one.txt", "one is the loneliest number");
        });
        String[] args = {".rat/One.xml", ".rat/Two.xml"};

        ImmutablePair<Option, String[]> underTest = ImmutablePair.of(option, args);

        result.add(new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating configTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 2);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNKNOWN, 1);
                }));

        result.add(new TestData("withDefaults", Collections.singletonList(underTest),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating configTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 2);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNKNOWN, 0);
                }));

        if (!Arg.CONFIGURATION_NO_DEFAULTS.isEmpty()) {
            result.add(new TestData("noDefaults", Arrays.asList(underTest,
                    ImmutablePair.of(Arg.CONFIGURATION_NO_DEFAULTS.find("configuration-no-defaults"), null)),
                    setup,
                    /* Make validator data a structure with counter counts and file checks. */
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating configTest for " + validatorData.getBaseDir());
                        assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 2);
                        assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 0);
                        assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 2);
                        assertCounter(validatorData, ClaimStatistic.Counter.UNKNOWN, 1);
                    }));
        }
    }

    @Override
    protected void configurationNoDefaultsTest(final Set<TestData> result, final Option option) {
        TestData test1 = new TestData("", Collections.singletonList(ImmutablePair.of(option, null)),
                basePath -> {
                    DefaultLog.getInstance().warn("configurationNoDefaultsTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "Test.java", Arrays.asList("/*\n", "SPDX-License-Identifier: Apache-2.0\n",
                            "*/\n\n", "class Test {}\n"));
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating configurationNoDefaultsTest for " + validatorData.getBaseDir());
                    assertThat(validatorData.getConfiguration().getLicenses(LicenseSetFactory.LicenseFilter.ALL)).isEmpty();
                });
        test1.setException(NO_LICENSES_EXCEPTION);
        result.add(test1);
    }

    @Override
    protected void dryRunTest(final Set<TestData> result, final Option option) {
        result.add(new TestData("stdRun", Collections.singletonList(ImmutablePair.of(option, null)),
                NO_SETUP,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating dryRunTest for " + validatorData.getBaseDir());
                    assertThat(validatorData.getConfiguration().isDryRun()).as("testing getConfiguration().isDryRun() flag").isTrue();
                }));

        result.add(new TestData(DataUtils.asDirName(option), NO_OPTIONS,
                NO_SETUP,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating dryRunTest for " + validatorData.getBaseDir());
                    assertThat(validatorData.getConfiguration().isDryRun()).as("testing getConfiguration().isDryRun() flag").isFalse();
                }));
    }

    @Override
    protected void editCopyrightTest(final Set<TestData> result, final Option option) {
        Consumer<Path> setup = basePath -> {
            DefaultLog.getInstance().warn("editCopyrightTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "Missing.java", Arrays.asList("/* no license */\n\n", "class Test {}\n"));
        };
        ImmutablePair<Option, String[]> copyright = ImmutablePair.of(option, new String[]{"MyCopyright"});
        if (Arg.EDIT_ADD.isEmpty()) {
            throw new RuntimeException("Can not execute copyright tests without an EDIT_ADD option available");
        }
        ImmutablePair<Option, String[]> editLicense = ImmutablePair.of(Arg.EDIT_ADD.option(), null);

        result.add(new TestData("noEditLicense", Collections.singletonList(copyright),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating editCopyrightTest for " + validatorData.getBaseDir());
                    try {
                        String actualText = TextUtils.readFile(validatorData.getBaseDir().resolve("Missing.java").toFile());
                        assertThat(actualText).doesNotContain("MyCopyright");
                    } catch (IOException ex) {
                        throw new RuntimeException(ex);
                    }
                }));

        result.add(new TestData(DataUtils.asDirName(editLicense.getLeft()), Arrays.asList(copyright, editLicense),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating editCopyrightTest for " + validatorData.getBaseDir());
                    try {
                        String actualText = TextUtils.readFile(validatorData.getBaseDir().resolve("Missing.java").toFile());
                        assertThat(actualText).doesNotContain("MyCopyright");
                        assertThat(validatorData.getBaseDir().resolve("Missing.java.new")).exists();
                        actualText = TextUtils.readFile(validatorData.getBaseDir().resolve("Missing.java.new").toFile());
                        assertThat(actualText).contains("MyCopyright");
                    } catch (IOException ex) {
                        throw new RuntimeException(ex);
                    }
                }));

        if (!Arg.DRY_RUN.isEmpty()) {
            Option dryRun = Arg.DRY_RUN.option();
            result.add(new TestData(DataUtils.asDirName(dryRun),
                    Arrays.asList(copyright, ImmutablePair.of(dryRun, null), editLicense),
                    setup,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating editCopyrightTest for " + validatorData.getBaseDir());
                        try {
                            String actualText = TextUtils.readFile(validatorData.getBaseDir().resolve("Missing.java").toFile());
                            assertThat(actualText).doesNotContain("MyCopyright");
                        } catch (IOException ex) {
                            throw new RuntimeException(ex);
                        }
                        assertThat(validatorData.getBaseDir().resolve("Missing.java.new")).doesNotExist();
                    }));
        }

        if (!Arg.EDIT_OVERWRITE.isEmpty()) {
            Option overwrite = Arg.EDIT_OVERWRITE.option();
            result.add(new TestData(DataUtils.asDirName(overwrite), Arrays.asList(copyright, editLicense, ImmutablePair.of(overwrite, null)),
                    setup,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating editCopyrightTest for " + validatorData.getBaseDir());
                        try {
                            String actualText = TextUtils.readFile(validatorData.getBaseDir().resolve("Missing.java").toFile());
                            assertThat(actualText).contains("MyCopyright");
                            assertThat(validatorData.getBaseDir().resolve("Missing.java.new")).doesNotExist();
                        } catch (IOException ex) {
                            throw new RuntimeException(ex);
                        }
                    }));
        }
    }

    @Override
    protected void editLicenseTest(final Set<TestData> result, final Option option) {
        result.add(new TestData("", Collections.singletonList(ImmutablePair.of(option, null)),
                basePath -> {
                    DefaultLog.getInstance().warn("editLicenseTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "NoLicense.java", "class NoLicense {}");
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating editLicenseTest for " + validatorData.getBaseDir());
                    try {
                        assertThat(validatorData.getStatistic()).isNotNull();
                        File javaFile = validatorData.getBaseDir().resolve("NoLicense.java").toFile();
                        String contents = String.join("\n", IOUtils.readLines(new FileReader(javaFile, StandardCharsets.UTF_8)));
                        assertThat(contents).isEqualTo("class NoLicense {}");
                        File resultFile = validatorData.getBaseDir().resolve("NoLicense.java.new").toFile();
                        assertThat(resultFile).exists();
                        contents = String.join("\n", IOUtils.readLines(new FileReader(resultFile, StandardCharsets.UTF_8)));
                        assertThat(contents).isEqualTo("""
                                /*
                                 * Licensed to the Apache Software Foundation (ASF) under one
                                 * or more contributor license agreements.  See the NOTICE file
                                 * distributed with this work for additional information
                                 * regarding copyright ownership.  The ASF licenses this file
                                 * to you under the Apache License, Version 2.0 (the
                                 * "License"); you may not use this file except in compliance
                                 * with the License.  You may obtain a copy of the License at
                                 *\s
                                 *   http://www.apache.org/licenses/LICENSE-2.0
                                 *\s
                                 * Unless required by applicable law or agreed to in writing,
                                 * software distributed under the License is distributed on an
                                 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
                                 * KIND, either express or implied.  See the License for the
                                 * specific language governing permissions and limitations
                                 * under the License.
                                 */
                                
                                class NoLicense {}""");
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }));
    }

    @Override
    protected void editOverwriteTest(final Set<TestData> result, final Option option) {
        result.add(new TestData("noEditLicense", Collections.singletonList(ImmutablePair.of(option, null)),
                NO_SETUP,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating editOverwriteTest for " + validatorData.getBaseDir());
                    assertThat(validatorData.getConfiguration().isAddingLicensesForced())
                            .describedAs("Without edit-license should be false").isFalse();
                }));

        if (!Arg.EDIT_ADD.isEmpty()) {
            result.add(new TestData("", Arrays.asList(ImmutablePair.of(option, null),
                    ImmutablePair.of(Arg.EDIT_ADD.find("edit-license"), null)),
                    NO_SETUP,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating editOverwriteTest for " + validatorData.getBaseDir());
                        assertThat(validatorData.getConfiguration().isAddingLicensesForced())
                                .as("testing getConfiguration().isAddingLicensesForced() flag").isTrue();
                    }));
        }
    }

    @Override
    protected void logLevelTest(final Set<TestData> result, final Option option) {
        final TestingLog testingLog = new TestingLog();

        Consumer<Path> setup = basePath -> {
            DefaultLog.getInstance().warn("logLevelTest setup for " + basePath);
            DefaultLog.setInstance(testingLog);
            testingLog.clear();
        };

        result.add(new TestData(Log.Level.INFO.name(),
                Collections.singletonList(ImmutablePair.of(option, new String[]{Log.Level.INFO.name()})),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating logLevelTest for " + validatorData.getBaseDir());
                    try {
                        assertThat(testingLog.getCaptured()).doesNotContain("DEBUG");
                    } finally {
                        DefaultLog.setInstance(null);
                    }
                }));

        result.add(new TestData(Log.Level.DEBUG.name(),
                Collections.singletonList(ImmutablePair.of(option, new String[]{Log.Level.DEBUG.name()})),
                setup,
                validatorData -> {
                    DefaultLog.getInstance().warn("validating logLevelTest for " + validatorData.getBaseDir());
                    try {
                        assertThat(testingLog.getCaptured()).contains("DEBUG");
                    } finally {
                        DefaultLog.setInstance(null);
                    }
                }));
    }

    @Override
    protected void outputArchiveTest(final Set<TestData> result, final Option option) {
        for (ReportConfiguration.Processing processing : ReportConfiguration.Processing.values()) {
            result.add(new TestData(processing.name().toLowerCase(Locale.ROOT),
                    Collections.singletonList(ImmutablePair.of(option, new String[]{processing.name()})),
                    basePath -> {
                        DefaultLog.getInstance().warn("outputArchiveTest setup for " + basePath);
                        File localArchive = new File(basePath.toFile(), "dummy.jar");
                        try (InputStream in = ReportTestDataProvider.class.getResourceAsStream("/tikaFiles/archive/dummy.jar");
                             OutputStream out = Files.newOutputStream(localArchive.toPath())) {
                            Objects.requireNonNull(in);
                            IOUtils.copy(in, out);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    },
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating outputArchiveTest for " + validatorData.getBaseDir());
                        Document document = validatorData.getDocument();
                        try {
                            XmlUtils.assertIsPresent(processing.name(), document, xpath, "/rat-report/resource[@name='/dummy.jar']");
                            switch (processing) {
                                case ABSENCE:
                                    XmlUtils.assertIsPresent(processing.name(), document, xpath, "/rat-report/resource[@name='/dummy.jar']/license[@family='AL   ']");
                                    XmlUtils.assertIsPresent(processing.name(), document, xpath, "/rat-report/resource[@name='/dummy.jar']/license[@family='?????']");
                                    break;
                                case PRESENCE:
                                    XmlUtils.assertIsPresent(processing.name(), document, xpath, "/rat-report/resource[@name='/dummy.jar']/license[@family='AL   ']");
                                    XmlUtils.assertIsNotPresent(processing.name(), document, xpath, "/rat-report/resource[@name='/dummy.jar']/license[@family='?????']");
                                    break;
                                case NOTIFICATION:
                                    XmlUtils.assertIsNotPresent(processing.name(), document, xpath, "/rat-report/resource[@name='/dummy.jar']/license[@family='AL   ']");
                                    XmlUtils.assertIsNotPresent(processing.name(), document, xpath, "/rat-report/resource[@name='/dummy.jar']/license[@family='?????']");
                                    break;
                                default:
                                    throw new IllegalArgumentException("Unexpected processing " + processing);
                            }
                        } catch (XPathExpressionException e) {
                            throw new RuntimeException(e);
                        }
                    })
            );
        }
    }

    @Override
    protected void outputFamiliesTest(final Set<TestData> result, final Option option) {
        for (LicenseSetFactory.LicenseFilter filter : LicenseSetFactory.LicenseFilter.values()) {
            result.add(new TestData(filter.name().toLowerCase(Locale.ROOT),
                    Collections.singletonList(ImmutablePair.of(option, new String[]{filter.name()})),
                    NO_SETUP,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating outputFamiliesTest for " + validatorData.getBaseDir());
                        Document document = validatorData.getDocument();
                        try {
                            switch (filter) {
                                case ALL:
                                    XmlUtils.assertIsPresent(filter.name(), document, xpath, "/rat-report/rat-config/families/family[@id='AL']");
                                    XmlUtils.assertIsPresent(filter.name(), document, xpath, "/rat-report/rat-config/families/family[@id='GPL']");
                                    break;
                                case APPROVED:
                                    XmlUtils.assertIsPresent(filter.name(), document, xpath, "/rat-report/rat-config/families/family[@id='AL']");
                                    XmlUtils.assertIsNotPresent(filter.name(), document, xpath, "/rat-report/rat-config/families/family[@id='GPL']");
                                    break;
                                case NONE:
                                    XmlUtils.assertIsNotPresent(filter.name(), document, xpath, "/rat-report/rat-config/families/family[@id='AL']");
                                    XmlUtils.assertIsNotPresent(filter.name(), document, xpath, "/rat-report/rat-config/families/family[@id='GPL']");
                                    break;
                                default:
                                    throw new IllegalArgumentException("Unexpected filter: " + filter);
                            }
                        } catch (XPathExpressionException e) {
                            throw new RuntimeException(e);
                        }
                    })
            );
        }
    }

    @Override
    protected void outputFileTest(final Set<TestData> result, final Option option) {
        result.add(new TestData("", Collections.singletonList(ImmutablePair.of(option, new String[]{"outexample"})),
                basePath -> {
                    DefaultLog.getInstance().warn("outputFileTest setup for " + basePath);
                    File baseDir = basePath.toFile();
                    writeFile(baseDir, "apl.txt", "SPDX-License-Identifier: Apache-2.0");
                },
                validatorData -> {
                    DefaultLog.getInstance().warn("validating outputFamiliesTest for " + validatorData.getBaseDir());
                    assertCounter(validatorData, ClaimStatistic.Counter.STANDARDS, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.APPROVED, 1);
                    assertCounter(validatorData, ClaimStatistic.Counter.UNAPPROVED, 0);
                    File outFile = validatorData.getBaseDir().resolve("outexample").toFile();

                    try {
                        String actualText = TextUtils.readFile(outFile);
                        assertThat(actualText).containsPattern("Apache License 2.0: \\d")
                                .containsPattern("STANDARD:\\s+\\d");
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
        );
    }

    @Override
    protected void outputLicensesTest(final Set<TestData> result, final Option option) {
        for (LicenseSetFactory.LicenseFilter filter : LicenseSetFactory.LicenseFilter.values()) {
            result.add(new TestData(filter.name(), Collections.singletonList(ImmutablePair.of(option, new String[]{filter.name()})),
                    NO_SETUP,
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating outputLicensesTest for " + validatorData.getBaseDir());
                        Document document = validatorData.getDocument();
                        try {
                            switch (filter) {
                                case ALL:
                                    XmlUtils.assertIsPresent(filter.name(), document, xpath, "/rat-report/rat-config/licenses/license[@id='AL2.0']");
                                    XmlUtils.assertIsPresent(filter.name(), document, xpath, "/rat-report/rat-config/licenses/license[@id='GPL1']");
                                    break;
                                case APPROVED:
                                    XmlUtils.assertIsPresent(filter.name(), document, xpath, "/rat-report/rat-config/licenses/license[@id='AL2.0']");
                                    XmlUtils.assertIsNotPresent(filter.name(), document, xpath, "/rat-report/rat-config/licenses/license[@id='GPL1']");
                                    break;
                                case NONE:
                                    XmlUtils.assertIsNotPresent(filter.name(), document, xpath, "/rat-report/rat-config/licenses/license[@id='AL2.0']");
                                    XmlUtils.assertIsNotPresent(filter.name(), document, xpath, "/rat-report/rat-config/licenses/license[@id='GPL1']");
                                    break;
                                default:
                                    throw new IllegalArgumentException("Unexpected filter: " + filter);
                            }
                        } catch (XPathExpressionException e) {
                            throw new RuntimeException(e);
                        }
                    }));
        }
    }

    @Override
    protected void outputStandardTest(final Set<TestData> result, final Option option) {
        for (ReportConfiguration.Processing proc : ReportConfiguration.Processing.values()) {
            result.add(new TestData(proc.name().toLowerCase(Locale.ROOT), Collections.singletonList(ImmutablePair.of(option, new String[]{proc.name()})),
                    basePath -> {
                        DefaultLog.getInstance().warn("outputStandardTest setup for " + basePath);
                        File baseDir = basePath.toFile();
                        writeFile(baseDir, "Test.java", Arrays.asList("/*\n", "SPDX-License-Identifier: Apache-2.0\n",
                                "*/\n\n", "class Test {}\n"));
                        writeFile(baseDir, "Missing.java", Arrays.asList("/* no license */\n\n", "class Test {}\n"));
                    },
                    validatorData -> {
                        DefaultLog.getInstance().warn("validating outputStandardTest for " + validatorData.getBaseDir());
                        Document document = validatorData.getDocument();
                        String testDoc = "/rat-report/resource[@name='/Test.java']";
                        String missingDoc = "/rat-report/resource[@name='/Missing.java']";
                        try {
                            XmlUtils.assertIsPresent(proc.name(), document, xpath, testDoc);
                            XmlUtils.assertIsPresent(proc.name(), document, xpath, missingDoc);

                            switch (proc) {
                                case ABSENCE:
                                    XmlUtils.assertIsPresent(proc.name(), document, xpath, testDoc + "/license[@family='AL   ']");
                                    XmlUtils.assertIsPresent(proc.name(), document, xpath, missingDoc + "/license[@family='?????']");
                                    break;
                                case PRESENCE:
                                    XmlUtils.assertIsPresent(proc.name(), document, xpath, testDoc + "/license[@family='AL   ']");
                                    XmlUtils.assertIsNotPresent(proc.name(), document, xpath, missingDoc + "/license[@family='?????']");
                                    break;
                                case NOTIFICATION:
                                    XmlUtils.assertIsNotPresent(proc.name(), document, xpath, testDoc + "/license[@family='AL   ']");
                                    XmlUtils.assertIsNotPresent(proc.name(), document, xpath, missingDoc + "/license[@family='?????']");
                                    break;
                                default:
                                    throw new IllegalArgumentException("Unexpected processing " + proc);
                            }
                        } catch (XPathExpressionException ex) {
                            throw new RuntimeException(ex);
                        }
                    }));
        }
    }

    @Override
    protected void outputStyleTest(final Set<TestData> result, final Option option) {
        Consumer<Path> createFile = basePath -> {
            DefaultLog.getInstance().warn("outputStyleTest setup for " + basePath);
            File baseDir = basePath.toFile();
            writeFile(baseDir, "Test.java", Arrays.asList("/*\n", "SPDX-License-Identifier: Apache-2.0\n",
                    "*/\n\n", "class Test {}\n"));
            writeFile(baseDir, "Missing.java", Arrays.asList("/* no license */\n\n", "class Test {}\n"));
        };

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        if (!option.hasArg()) {
            if (option.getLongOpt().equals("xml")) {
                result.add(new TestData("", Collections.singletonList(ImmutablePair.of(option, null)),
                        createFile,
                        validatorData -> {
                            DefaultLog.getInstance().warn("validating outputStyleTest for " + validatorData.getBaseDir());
                            try (InputStream expected = StyleSheets.XML.getStyleSheet().ioSupplier().get();
                                 InputStream actual = validatorData.getConfiguration().getStyleSheet().get()) {
                                assertThat(IOUtils.contentEquals(expected, actual)).as(() -> String.format("'%s' does not match", StyleSheets.XML)).isTrue();
                                baos.reset();
                                validatorData.getOutput().format(validatorData.getConfiguration().getStyleSheet(), () -> baos);
                                String actualText = baos.toString();
                                assertThat(actualText).containsOnlyOnce("<resource encoding=\"windows-1252\" mediaType=\"text/x-java-source\" name=\"/Test.java\" type=\"STANDARD\">")
                                                .containsOnlyOnce("<resource encoding=\"windows-1252\" mediaType=\"text/x-java-source\" name=\"/Missing.java\" type=\"STANDARD\">");
                            } catch (IOException | RatException e) {
                                throw new RuntimeException(e);
                            }
                        }));
            }
        } else {
            for (StyleSheets sheet : StyleSheets.values()) {
                result.add(new TestData(sheet.name().toLowerCase(Locale.ROOT), Collections.singletonList(ImmutablePair.of(option, new String[]{sheet.arg()})),
                        createFile,
                        validatorData -> {
                            DefaultLog.getInstance().warn("validating outputStyleTest for " + validatorData.getBaseDir());
                            try (InputStream expected = sheet.getStyleSheet().ioSupplier().get();
                                 InputStream actual = validatorData.getConfiguration().getStyleSheet().get()) {
                                assertThat(IOUtils.contentEquals(expected, actual)).as(() -> String.format("'%s' does not match", sheet)).isTrue();
                                baos.reset();
                                validatorData.getOutput().format(validatorData.getConfiguration().getStyleSheet(), () -> baos);
                                String actualText = baos.toString();
                                switch (sheet) {
                                    case MISSING_HEADERS:
                                        assertThat(actualText).containsOnlyOnce("Files with missing headers:" + System.lineSeparator() +
                                                "  /Missing.java");
                                        break;
                                    case PLAIN:
                                        assertThat(actualText).containsOnlyOnce("Unknown license: 1 ")
                                                        .containsOnlyOnce("?????: 1 ");
                                        break;
                                    case XML:
                                        assertThat(actualText).containsOnlyOnce("<resource encoding=\"windows-1252\" mediaType=\"text/x-java-source\" name=\"/Test.java\" type=\"STANDARD\">")
                                                .containsOnlyOnce("<resource encoding=\"windows-1252\" mediaType=\"text/x-java-source\" name=\"/Missing.java\" type=\"STANDARD\">");
                                        break;
                                    case UNAPPROVED_LICENSES:
                                        assertThat(actualText).containsOnlyOnce("Files with unapproved licenses:" + System.lineSeparator() + "  /Missing.java");
                                        break;
                                    case MARKDOWN:
                                        assertThat(actualText).containsOnlyOnce("## Files with unapproved licenses" + System.lineSeparator()
                                                + System.lineSeparator() + "- /Missing\\.java" + System.lineSeparator())
                                                .containsOnlyOnce("| ????? | 1 |");
                                        break;
                                    case XHTML5:
                                        assertThat(actualText).containsPattern("<td>Approved</td>\\s+<td>\\d+</td>\\s+<td>A count of approved licenses.</td>");
                                        break;
                                    default:
                                        fail("No test for stylesheet " + sheet);
                                        break;
                                }
                            } catch (IOException | RatException e) {
                                throw new RuntimeException(e);
                            }
                        }));
            }

            result.add(new TestData("fileStyleSheet",
                    Collections.singletonList(ImmutablePair.of(option, new String[]{"fileStyleSheet.xslt"})),
                    basePath -> {
                        DefaultLog.getInstance().warn("outputStyleTest setup for " + basePath);
                        DocumentName name = DocumentName.builder().setName("fileStyleSheet.xslt")
                                .setBaseName(basePath.toString()).build();
                        assertDoesNotThrow(() -> {
                            try (FileWriter fileWriter = new FileWriter(name.asFile(), StandardCharsets.UTF_8);
                                 XmlWriter writer = new XmlWriter(fileWriter)) {
                                writer.startDocument()
                                        .comment(DataUtils.ASF_TEXT)
                                        .startElement("xsl:stylesheet")
                                        .attribute("version", "1.0")
                                        .attribute("xmlns:xsl", "http://www.w3.org/1999/XSL/Transform")
                                        .startElement("xsl:template")
                                        .attribute("match", "@*|node()")
                                        .content("Hello World")
                                        .closeDocument();
                            }
                        });
                    },

                    validatorData -> {
                        DefaultLog.getInstance().warn("validating outputStyleTest for " + validatorData.getBaseDir());
                        try (InputStream expected = StyleSheets.getStyleSheet("fileStyleSheet.xslt", validatorData.getBaseName()).ioSupplier().get();
                             InputStream actual = validatorData.getConfiguration().getStyleSheet().get()) {
                            assertThat(IOUtils.contentEquals(expected, actual)).as(() -> "'fileStyleSheet.xslt' does not match").isTrue();
                            baos.reset();
                            validatorData.getOutput().format(validatorData.getConfiguration().getStyleSheet(), () -> baos);
                            String actualText = baos.toString();
                            assertThat(actualText).containsOnlyOnce("Hello World");
                        } catch (IOException | RatException e) {
                            throw new RuntimeException(e);
                        }
                    }));
        }
    }
}
