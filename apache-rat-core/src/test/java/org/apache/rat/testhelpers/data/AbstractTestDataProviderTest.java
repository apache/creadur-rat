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

import org.apache.rat.ui.UIOptionCollection;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.platform.commons.util.ExceptionUtils;
import org.junit.platform.commons.util.StringUtils;
import org.junit.platform.commons.util.UnrecoverableExceptions;
import org.opentest4j.AssertionFailedError;

import java.io.File;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.AssertionFailureBuilder.assertionFailure;

/**
 * The abstract base for test data providers.
 */
public abstract class AbstractTestDataProviderTest {

    /**
     * Gets the UIOptionCollection that is being tested.
     * @return an instanceof the UIOptionCollection.
     */
    abstract protected UIOptionCollection<?> getUIOptionCollection();

    /**
     * Gets the AbstractTestDataProvider instance that is being tested.
     * @return the AbstractTestDataProvider instance that is being tested.
     */
    abstract protected AbstractTestDataProvider getTestDataProvider();

    @Test
    protected final void verifyTestNamesUnique() {
        AbstractTestDataProvider underTest = getTestDataProvider();
        Set<String> nameSet = new TreeSet<>();
        Set<TestData> testDataSet = underTest.getOptionTests(getUIOptionCollection());
        for (TestData testData : testDataSet) {
            assertThat(nameSet.add(testData.getTestName())).as(testData.getTestName() + "is a duplicate").isTrue();
        }
        Set<String> unwantedNames = nameSet.stream().filter(s -> s.contains("/") || s.contains("\\"))
                .collect(Collectors.toSet());
        assertThat(unwantedNames).isEmpty();
    }

    @Test
    protected final void verifyDirNamesUnique() {
        AbstractTestDataProvider underTest = getTestDataProvider();
        Set<String> nameSet = new TreeSet<>();
        Set<TestData> testDataSet = underTest.getOptionTests(getUIOptionCollection());
        for (TestData testData : testDataSet) {
            assertThat(nameSet.add(testData.getDirName("/"))).as(testData.getTestName() + "is a duplicate").isTrue();
        }
        Set<String> unwantedNames = nameSet.stream().filter(s -> s.contains("/")).map( s -> s.substring(0, s.lastIndexOf("/")))
                .collect(Collectors.toSet());
        if (!unwantedNames.isEmpty()) {
            assertThat(nameSet).as("named directory must not have named child").doesNotContainAnyElementsOf(unwantedNames);
        }
    }

}
