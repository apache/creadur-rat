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
package org.apache.rat.maven;

import org.apache.maven.api.plugin.testing.InjectMojo;
import org.apache.maven.api.plugin.testing.MojoTest;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.rat.api.Document;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.testhelpers.data.ReportTestDataProvider;
import org.apache.rat.testhelpers.data.TestData;
import org.apache.rat.testhelpers.data.ValidatorData;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

@MojoTest
@Disabled
public class MojoTest2 {
    static ReportTestDataProvider reportTestDataProvider = new ReportTestDataProvider();

    final Map<String, TestData> testDataMap = reportTestDataProvider.getOptionTestMap(new MavenOptionCollection());

    @Test
    @InjectMojo(goal = "check", pom = "target/test-classes/org/apache/rat/maven/stubs/licenses-denied/ILLUMOS/pom.xml")
    public void licensesDeniedILLUMOSTest(RatCheckMojo mojo) throws MojoExecutionException {
        String testName = "licenses-denied/ILLUMOS";
        TestData testData = testDataMap.get(testName);
        //testData.setupFiles(Paths.get(baseDir));
        if (testData.getExpectedException() != null) {
            assertThatThrownBy(mojo::execute).hasMessageContaining(testData.getExpectedException().getMessage());
        } else {
            try {
                mojo.execute();
            } catch (MojoExecutionException e) {
                // possible so ignore it.
            }
        }

        ValidatorData validatorData = new ValidatorData(mojo.getOutput(), mojo.getProjectBaseDir().getAbsolutePath()).editor()
                .increment(Document.Type.STANDARD)
                .increment(ClaimStatistic.Counter.APPROVED)
                .getData();
        testData.getValidator().accept(validatorData);

    }
}
