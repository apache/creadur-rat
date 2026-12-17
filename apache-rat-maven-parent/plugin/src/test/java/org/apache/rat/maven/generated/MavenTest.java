/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.rat.maven.generated;

import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.apache.maven.api.plugin.testing.Basedir;
import org.apache.maven.api.plugin.testing.InjectMojo;
import org.apache.maven.api.plugin.testing.MojoTest;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.rat.api.Document;
import org.apache.rat.maven.MavenOptionCollection;
import org.apache.rat.maven.RatCheckMojo;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.testhelpers.data.ReportTestDataProvider;
import org.apache.rat.testhelpers.data.TestData;
import org.apache.rat.testhelpers.data.ValidatorData;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests extracted from {@link ReportTestDataProvider}.
 * DO NOT EDIT - GENERATED FILE
 */
@MojoTest
public class MavenTest {

    static ReportTestDataProvider reportTestDataProvider = new ReportTestDataProvider();

    final Map<String, TestData> testDataMap = reportTestDataProvider.getOptionTestMap(new MavenOptionCollection());

    @AfterAll
    @EnabledOnOs(OS.WINDOWS)
    static void cleanup() {
        System.gc(); // hacky workaround for windows bug.
    }

    final Map<String, Map<Object, Integer>> adjustmentsFor = new HashMap<>();

    public MavenTest() {
        adjustmentsFor.put("configWithDefaults", Map.of(ClaimStatistic.Counter.APPROVED, 1));
        adjustmentsFor.put("inputExcludeIncludeStdValidation", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputExcludeParsedScmSetup", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputExcludeParsedScmGIT", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputExcludeSizeSetup", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputExcludeSize5", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputExcludeStdSetup", Map.of(ClaimStatistic.Counter.STANDARDS, -1, ClaimStatistic.Counter.IGNORED, 2));
        adjustmentsFor.put("inputExcludeStd", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputIncludeStdHIDDEN_DIR", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputIncludeStdHIDDEN_FILE", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputIncludeStdMISC", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputSourceSetup", Map.of(ClaimStatistic.Counter.IGNORED, 1));
        adjustmentsFor.put("inputSource", Map.of(ClaimStatistic.Counter.STANDARDS, -1));
        adjustmentsFor.put("licensesWithDefaults", Map.of(ClaimStatistic.Counter.APPROVED, 1));
        adjustmentsFor.put("scanHiddenDirectories", Map.of(ClaimStatistic.Counter.IGNORED, 1));
    }

    private void executeTestData(RatCheckMojo mojo, String testName, Path basePath) {
        TestData testData = testDataMap.get(testName);

        if (testData.getExpectedException() != null) {
            assertThatThrownBy(mojo::execute).hasMessageContaining(testData.getExpectedException().getMessage());
            return;
        } else {
            try {
                mojo.execute();
            } catch (MojoExecutionException e) {
                // possible so ignore it.
            }
        }

        ValidatorData.Editor validatorDataEditor = new ValidatorData(mojo.getOutput(), basePath.toString()).editor();

        // add pom.xml changes
        validatorDataEditor
            .increment(Document.Type.STANDARD)
            .increment(ClaimStatistic.Counter.APPROVED);

        // if the .rat directory was created add that to validation
        if (basePath.resolve(".rat").toFile().exists()) {
            validatorDataEditor.increment(Document.Type.IGNORED);
        }

        Map<Object, Integer> adjustments = adjustmentsFor.get(testName);
        if (adjustments != null) {
            for (Map.Entry<Object, Integer> entry : adjustments.entrySet()) {
                if (entry.getKey() instanceof Document.Type type) {
                    validatorDataEditor.increment(type, entry.getValue());
                } else if (entry.getKey() instanceof ClaimStatistic.Counter counter) {
                    validatorDataEditor.increment(counter, entry.getValue());
                }
            }
        }

        testData.getValidator().accept(validatorDataEditor.getData());
    }

    
/**
 * Generated test for addlicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/addlicense")
public void addlicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "addlicense", new File("src/test/resources/org/apache/rat/maven/generated/addlicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for configNoDefaults
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/config/noDefaults")
public void configNoDefaultsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "configNoDefaults", new File("src/test/resources/org/apache/rat/maven/generated/config/noDefaults").getAbsoluteFile().toPath());
}

/**
 * Generated test for configSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/configSetup")
public void configSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "configSetup", new File("src/test/resources/org/apache/rat/maven/generated/configSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for configWithDefaults
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/config/withDefaults")
public void configWithDefaultsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "configWithDefaults", new File("src/test/resources/org/apache/rat/maven/generated/config/withDefaults").getAbsoluteFile().toPath());
}

/**
 * Generated test for configurationNoDefaults
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/configurationNoDefaults")
public void configurationNoDefaultsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "configurationNoDefaults", new File("src/test/resources/org/apache/rat/maven/generated/configurationNoDefaults").getAbsoluteFile().toPath());
}

/**
 * Generated test for copyrightDryRunSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/copyright/dryRunSetup")
public void copyrightDryRunSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "copyrightDryRunSetup", new File("src/test/resources/org/apache/rat/maven/generated/copyright/dryRunSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for copyrightEditLicenseSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/copyright/editLicenseSetup")
public void copyrightEditLicenseSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "copyrightEditLicenseSetup", new File("src/test/resources/org/apache/rat/maven/generated/copyright/editLicenseSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for copyrightEditOverwriteSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/copyright/editOverwriteSetup")
public void copyrightEditOverwriteSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "copyrightEditOverwriteSetup", new File("src/test/resources/org/apache/rat/maven/generated/copyright/editOverwriteSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for copyrightNoEditLicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/copyright/noEditLicense")
public void copyrightNoEditLicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "copyrightNoEditLicense", new File("src/test/resources/org/apache/rat/maven/generated/copyright/noEditLicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for counterMaxSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/counterMaxSetup")
public void counterMaxSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "counterMaxSetup", new File("src/test/resources/org/apache/rat/maven/generated/counterMaxSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for counterMaxUnapproved1
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/counterMax/unapproved1")
public void counterMaxUnapproved1Test(RatCheckMojo mojo) {
    executeTestData(mojo, "counterMaxUnapproved1", new File("src/test/resources/org/apache/rat/maven/generated/counterMax/unapproved1").getAbsoluteFile().toPath());
}

/**
 * Generated test for counterMin
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/counterMin")
public void counterMinTest(RatCheckMojo mojo) {
    executeTestData(mojo, "counterMin", new File("src/test/resources/org/apache/rat/maven/generated/counterMin").getAbsoluteFile().toPath());
}

/**
 * Generated test for counterMinSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/counterMinSetup")
public void counterMinSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "counterMinSetup", new File("src/test/resources/org/apache/rat/maven/generated/counterMinSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for dryRunSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/dryRunSetup")
public void dryRunSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "dryRunSetup", new File("src/test/resources/org/apache/rat/maven/generated/dryRunSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for dryRunStdRun
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/dryRun/stdRun")
public void dryRunStdRunTest(RatCheckMojo mojo) {
    executeTestData(mojo, "dryRunStdRun", new File("src/test/resources/org/apache/rat/maven/generated/dryRun/stdRun").getAbsoluteFile().toPath());
}

/**
 * Generated test for editCopyrightDryRunSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/editCopyright/dryRunSetup")
public void editCopyrightDryRunSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "editCopyrightDryRunSetup", new File("src/test/resources/org/apache/rat/maven/generated/editCopyright/dryRunSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for editCopyrightEditLicenseSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/editCopyright/editLicenseSetup")
public void editCopyrightEditLicenseSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "editCopyrightEditLicenseSetup", new File("src/test/resources/org/apache/rat/maven/generated/editCopyright/editLicenseSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for editCopyrightEditOverwriteSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/editCopyright/editOverwriteSetup")
public void editCopyrightEditOverwriteSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "editCopyrightEditOverwriteSetup", new File("src/test/resources/org/apache/rat/maven/generated/editCopyright/editOverwriteSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for editCopyrightNoEditLicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/editCopyright/noEditLicense")
public void editCopyrightNoEditLicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "editCopyrightNoEditLicense", new File("src/test/resources/org/apache/rat/maven/generated/editCopyright/noEditLicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for editLicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/editLicense")
public void editLicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "editLicense", new File("src/test/resources/org/apache/rat/maven/generated/editLicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for editOverwriteWithEditLicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/editOverwrite/withEditLicense")
public void editOverwriteWithEditLicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "editOverwriteWithEditLicense", new File("src/test/resources/org/apache/rat/maven/generated/editOverwrite/withEditLicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for editOverwriteWithoutEditLicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/editOverwrite/withoutEditLicense")
public void editOverwriteWithoutEditLicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "editOverwriteWithoutEditLicense", new File("src/test/resources/org/apache/rat/maven/generated/editOverwrite/withoutEditLicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for excludeFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/excludeFileSetup")
public void excludeFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "excludeFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/excludeFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for excludeFileWithArgs
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/excludeFile/withArgs")
public void excludeFileWithArgsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "excludeFileWithArgs", new File("src/test/resources/org/apache/rat/maven/generated/excludeFile/withArgs").getAbsoluteFile().toPath());
}

/**
 * Generated test for excludeSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/excludeSetup")
public void excludeSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "excludeSetup", new File("src/test/resources/org/apache/rat/maven/generated/excludeSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for excludeWithArgs
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/exclude/withArgs")
public void excludeWithArgsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "excludeWithArgs", new File("src/test/resources/org/apache/rat/maven/generated/exclude/withArgs").getAbsoluteFile().toPath());
}

/**
 * Generated test for forceWithEditLicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/force/withEditLicense")
public void forceWithEditLicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "forceWithEditLicense", new File("src/test/resources/org/apache/rat/maven/generated/force/withEditLicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for forceWithoutEditLicense
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/force/withoutEditLicense")
public void forceWithoutEditLicenseTest(RatCheckMojo mojo) {
    executeTestData(mojo, "forceWithoutEditLicense", new File("src/test/resources/org/apache/rat/maven/generated/force/withoutEditLicense").getAbsoluteFile().toPath());
}

/**
 * Generated test for include
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/include")
public void includeTest(RatCheckMojo mojo) {
    executeTestData(mojo, "include", new File("src/test/resources/org/apache/rat/maven/generated/include").getAbsoluteFile().toPath());
}

/**
 * Generated test for includeSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/includeSetup")
public void includeSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "includeSetup", new File("src/test/resources/org/apache/rat/maven/generated/includeSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for includesFile
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/includesFile")
public void includesFileTest(RatCheckMojo mojo) {
    executeTestData(mojo, "includesFile", new File("src/test/resources/org/apache/rat/maven/generated/includesFile").getAbsoluteFile().toPath());
}

/**
 * Generated test for includesFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/includesFileSetup")
public void includesFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "includesFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/includesFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeFileSetup")
public void inputExcludeFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeFileWithArgs
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeFile/withArgs")
public void inputExcludeFileWithArgsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeFileWithArgs", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeFile/withArgs").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeIncludeSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExclude/includeSetup")
public void inputExcludeIncludeSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeIncludeSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExclude/includeSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeIncludeStdValidation
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExclude/includeStdValidation")
public void inputExcludeIncludeStdValidationTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeIncludeStdValidation", new File("src/test/resources/org/apache/rat/maven/generated/inputExclude/includeStdValidation").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeIncludesFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExclude/includesFileSetup")
public void inputExcludeIncludesFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeIncludesFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExclude/includesFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeInputIncludeFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExclude/inputIncludeFileSetup")
public void inputExcludeInputIncludeFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeInputIncludeFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExclude/inputIncludeFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeInputIncludeSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExclude/inputIncludeSetup")
public void inputExcludeInputIncludeSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeInputIncludeSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExclude/inputIncludeSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeParsedScmGIT
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeParsedScm/gIT")
public void inputExcludeParsedScmGITTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeParsedScmGIT", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeParsedScm/gIT").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeParsedScmSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeParsedScmSetup")
public void inputExcludeParsedScmSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeParsedScmSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeParsedScmSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeSetup")
public void inputExcludeSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeSize5
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeSize/5")
public void inputExcludeSize5Test(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeSize5", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeSize/5").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeSizeSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeSizeSetup")
public void inputExcludeSizeSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeSizeSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeSizeSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeStd
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeStd")
public void inputExcludeStdTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeStd", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeStd").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeStdSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExcludeStdSetup")
public void inputExcludeStdSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeStdSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputExcludeStdSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputExcludeWithArgs
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputExclude/withArgs")
public void inputExcludeWithArgsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputExcludeWithArgs", new File("src/test/resources/org/apache/rat/maven/generated/inputExclude/withArgs").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputInclude
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputInclude")
public void inputIncludeTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputInclude", new File("src/test/resources/org/apache/rat/maven/generated/inputInclude").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputIncludeFile
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputIncludeFile")
public void inputIncludeFileTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputIncludeFile", new File("src/test/resources/org/apache/rat/maven/generated/inputIncludeFile").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputIncludeFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputIncludeFileSetup")
public void inputIncludeFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputIncludeFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputIncludeFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputIncludeSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputIncludeSetup")
public void inputIncludeSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputIncludeSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputIncludeSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputIncludeStdHIDDEN_DIR
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputIncludeStd/hIDDEN_DIR")
public void inputIncludeStdHIDDEN_DIRTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputIncludeStdHIDDEN_DIR", new File("src/test/resources/org/apache/rat/maven/generated/inputIncludeStd/hIDDEN_DIR").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputIncludeStdHIDDEN_FILE
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputIncludeStd/hIDDEN_FILE")
public void inputIncludeStdHIDDEN_FILETest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputIncludeStdHIDDEN_FILE", new File("src/test/resources/org/apache/rat/maven/generated/inputIncludeStd/hIDDEN_FILE").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputIncludeStdMISC
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputIncludeStd/mISC")
public void inputIncludeStdMISCTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputIncludeStdMISC", new File("src/test/resources/org/apache/rat/maven/generated/inputIncludeStd/mISC").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputSource
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputSource")
public void inputSourceTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputSource", new File("src/test/resources/org/apache/rat/maven/generated/inputSource").getAbsoluteFile().toPath());
}

/**
 * Generated test for inputSourceSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/inputSourceSetup")
public void inputSourceSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "inputSourceSetup", new File("src/test/resources/org/apache/rat/maven/generated/inputSourceSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesApprovedFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedFileSetup")
public void licenseFamiliesApprovedFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesApprovedFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesApprovedFileWithLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedFile/withLicenseDef")
public void licenseFamiliesApprovedFileWithLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesApprovedFileWithLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedFile/withLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesApprovedFileWithoutLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedFile/withoutLicenseDef")
public void licenseFamiliesApprovedFileWithoutLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesApprovedFileWithoutLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedFile/withoutLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesApprovedSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedSetup")
public void licenseFamiliesApprovedSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesApprovedSetup", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApprovedSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesApprovedWithLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApproved/withLicenseDef")
public void licenseFamiliesApprovedWithLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesApprovedWithLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApproved/withLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesApprovedWithoutLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApproved/withoutLicenseDef")
public void licenseFamiliesApprovedWithoutLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesApprovedWithoutLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesApproved/withoutLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesDenied
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDenied")
public void licenseFamiliesDeniedTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesDenied", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDenied").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesDeniedFile
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDeniedFile")
public void licenseFamiliesDeniedFileTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesDeniedFile", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDeniedFile").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesDeniedFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDeniedFileSetup")
public void licenseFamiliesDeniedFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesDeniedFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDeniedFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licenseFamiliesDeniedSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDeniedSetup")
public void licenseFamiliesDeniedSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licenseFamiliesDeniedSetup", new File("src/test/resources/org/apache/rat/maven/generated/licenseFamiliesDeniedSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesApprovedFileSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesApprovedFileSetup")
public void licensesApprovedFileSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesApprovedFileSetup", new File("src/test/resources/org/apache/rat/maven/generated/licensesApprovedFileSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesApprovedFileWithLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesApprovedFile/withLicenseDef")
public void licensesApprovedFileWithLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesApprovedFileWithLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licensesApprovedFile/withLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesApprovedFileWithoutLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesApprovedFile/withoutLicenseDef")
public void licensesApprovedFileWithoutLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesApprovedFileWithoutLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licensesApprovedFile/withoutLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesApprovedSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesApprovedSetup")
public void licensesApprovedSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesApprovedSetup", new File("src/test/resources/org/apache/rat/maven/generated/licensesApprovedSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesApprovedWithLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesApproved/withLicenseDef")
public void licensesApprovedWithLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesApprovedWithLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licensesApproved/withLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesApprovedWithoutLicenseDef
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesApproved/withoutLicenseDef")
public void licensesApprovedWithoutLicenseDefTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesApprovedWithoutLicenseDef", new File("src/test/resources/org/apache/rat/maven/generated/licensesApproved/withoutLicenseDef").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesDeniedFileILLUMOS
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesDeniedFile/iLLUMOS")
public void licensesDeniedFileILLUMOSTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesDeniedFileILLUMOS", new File("src/test/resources/org/apache/rat/maven/generated/licensesDeniedFile/iLLUMOS").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesDeniedILLUMOS
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesDenied/iLLUMOS")
public void licensesDeniedILLUMOSTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesDeniedILLUMOS", new File("src/test/resources/org/apache/rat/maven/generated/licensesDenied/iLLUMOS").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesNoDefaults
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenses/noDefaults")
public void licensesNoDefaultsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesNoDefaults", new File("src/test/resources/org/apache/rat/maven/generated/licenses/noDefaults").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesSetup
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licensesSetup")
public void licensesSetupTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesSetup", new File("src/test/resources/org/apache/rat/maven/generated/licensesSetup").getAbsoluteFile().toPath());
}

/**
 * Generated test for licensesWithDefaults
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/licenses/withDefaults")
public void licensesWithDefaultsTest(RatCheckMojo mojo) {
    executeTestData(mojo, "licensesWithDefaults", new File("src/test/resources/org/apache/rat/maven/generated/licenses/withDefaults").getAbsoluteFile().toPath());
}

/**
 * Generated test for noDefaultLicenses
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/noDefaultLicenses")
public void noDefaultLicensesTest(RatCheckMojo mojo) {
    executeTestData(mojo, "noDefaultLicenses", new File("src/test/resources/org/apache/rat/maven/generated/noDefaultLicenses").getAbsoluteFile().toPath());
}

/**
 * Generated test for out
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/out")
public void outTest(RatCheckMojo mojo) {
    executeTestData(mojo, "out", new File("src/test/resources/org/apache/rat/maven/generated/out").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputArchiveAbsence
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputArchive/absence")
public void outputArchiveAbsenceTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputArchiveAbsence", new File("src/test/resources/org/apache/rat/maven/generated/outputArchive/absence").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputArchiveNotification
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputArchive/notification")
public void outputArchiveNotificationTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputArchiveNotification", new File("src/test/resources/org/apache/rat/maven/generated/outputArchive/notification").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputArchivePresence
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputArchive/presence")
public void outputArchivePresenceTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputArchivePresence", new File("src/test/resources/org/apache/rat/maven/generated/outputArchive/presence").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputFile
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputFile")
public void outputFileTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputFile", new File("src/test/resources/org/apache/rat/maven/generated/outputFile").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStandardAbsence
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStandard/absence")
public void outputStandardAbsenceTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStandardAbsence", new File("src/test/resources/org/apache/rat/maven/generated/outputStandard/absence").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStandardNotification
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStandard/notification")
public void outputStandardNotificationTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStandardNotification", new File("src/test/resources/org/apache/rat/maven/generated/outputStandard/notification").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStandardPresence
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStandard/presence")
public void outputStandardPresenceTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStandardPresence", new File("src/test/resources/org/apache/rat/maven/generated/outputStandard/presence").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStyleFileStyleSheet
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStyle/fileStyleSheet")
public void outputStyleFileStyleSheetTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStyleFileStyleSheet", new File("src/test/resources/org/apache/rat/maven/generated/outputStyle/fileStyleSheet").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStyleMissing_headers
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStyle/missing_headers")
public void outputStyleMissing_headersTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStyleMissing_headers", new File("src/test/resources/org/apache/rat/maven/generated/outputStyle/missing_headers").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStylePlain
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStyle/plain")
public void outputStylePlainTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStylePlain", new File("src/test/resources/org/apache/rat/maven/generated/outputStyle/plain").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStyleUnapproved_licenses
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStyle/unapproved_licenses")
public void outputStyleUnapproved_licensesTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStyleUnapproved_licenses", new File("src/test/resources/org/apache/rat/maven/generated/outputStyle/unapproved_licenses").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStyleXhtml5
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStyle/xhtml5")
public void outputStyleXhtml5Test(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStyleXhtml5", new File("src/test/resources/org/apache/rat/maven/generated/outputStyle/xhtml5").getAbsoluteFile().toPath());
}

/**
 * Generated test for outputStyleXml
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/outputStyle/xml")
public void outputStyleXmlTest(RatCheckMojo mojo) {
    executeTestData(mojo, "outputStyleXml", new File("src/test/resources/org/apache/rat/maven/generated/outputStyle/xml").getAbsoluteFile().toPath());
}

/**
 * Generated test for scanHiddenDirectories
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/scanHiddenDirectories")
public void scanHiddenDirectoriesTest(RatCheckMojo mojo) {
    executeTestData(mojo, "scanHiddenDirectories", new File("src/test/resources/org/apache/rat/maven/generated/scanHiddenDirectories").getAbsoluteFile().toPath());
}

/**
 * Generated test for stylesheetFileStyleSheet
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/stylesheet/fileStyleSheet")
public void stylesheetFileStyleSheetTest(RatCheckMojo mojo) {
    executeTestData(mojo, "stylesheetFileStyleSheet", new File("src/test/resources/org/apache/rat/maven/generated/stylesheet/fileStyleSheet").getAbsoluteFile().toPath());
}

/**
 * Generated test for stylesheetMissing_headers
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/stylesheet/missing_headers")
public void stylesheetMissing_headersTest(RatCheckMojo mojo) {
    executeTestData(mojo, "stylesheetMissing_headers", new File("src/test/resources/org/apache/rat/maven/generated/stylesheet/missing_headers").getAbsoluteFile().toPath());
}

/**
 * Generated test for stylesheetPlain
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/stylesheet/plain")
public void stylesheetPlainTest(RatCheckMojo mojo) {
    executeTestData(mojo, "stylesheetPlain", new File("src/test/resources/org/apache/rat/maven/generated/stylesheet/plain").getAbsoluteFile().toPath());
}

/**
 * Generated test for stylesheetUnapproved_licenses
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/stylesheet/unapproved_licenses")
public void stylesheetUnapproved_licensesTest(RatCheckMojo mojo) {
    executeTestData(mojo, "stylesheetUnapproved_licenses", new File("src/test/resources/org/apache/rat/maven/generated/stylesheet/unapproved_licenses").getAbsoluteFile().toPath());
}

/**
 * Generated test for stylesheetXhtml5
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/stylesheet/xhtml5")
public void stylesheetXhtml5Test(RatCheckMojo mojo) {
    executeTestData(mojo, "stylesheetXhtml5", new File("src/test/resources/org/apache/rat/maven/generated/stylesheet/xhtml5").getAbsoluteFile().toPath());
}

/**
 * Generated test for stylesheetXml
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/stylesheet/xml")
public void stylesheetXmlTest(RatCheckMojo mojo) {
    executeTestData(mojo, "stylesheetXml", new File("src/test/resources/org/apache/rat/maven/generated/stylesheet/xml").getAbsoluteFile().toPath());
}

/**
 * Generated test for xml
 */
@Test
@InjectMojo(goal = "check")
@Basedir("src/test/resources/org/apache/rat/maven/generated/xml")
public void xmlTest(RatCheckMojo mojo) {
    executeTestData(mojo, "xml", new File("src/test/resources/org/apache/rat/maven/generated/xml").getAbsoluteFile().toPath());
}

}
