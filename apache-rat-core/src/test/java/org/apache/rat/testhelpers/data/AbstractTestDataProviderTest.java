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

import org.apache.rat.testhelpers.BaseOptionCollection;
import org.apache.rat.ui.UIOptionCollection;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class OptionTestDataProviderTest {

    protected UIOptionCollection<?> getUIOptionCollection() {
        return new BaseOptionCollection();
    }

    protected AbstractTestDataProvider getDataProvider() { return new OptionTestDataProvider(); }
    @Test
    void verifyTestNamesUnique() {
        OptionTestDataProvider underTest = new OptionTestDataProvider();
        Set<String> nameSet = new TreeSet<>();
        Set<TestData> testDataSet = underTest.getOptionTests(getUIOptionCollection());
        for (TestData testData : testDataSet) {
            assertThat(nameSet.add(testData.getTestName())).as(testData.getTestName() + "is a duplicate").isTrue();
        }
        Set<String> unwantedNames = nameSet.stream().filter(s -> s.contains(File.separator))
                .map(slashName -> slashName.substring(0, slashName.indexOf(File.separator)))
                .collect(Collectors.toSet());
        if (!unwantedNames.isEmpty()) {
            assertThat(nameSet).as("prefix must have suffix where prefix as been used with a suffix").doesNotContainAnyElementsOf(unwantedNames);
        }
    }
}
