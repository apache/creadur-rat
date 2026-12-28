/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.rat.config.exclusion.fileprocessors;

import org.apache.rat.config.exclusion.MatcherSet;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class BazaarIgnoreBuilderTest extends AbstractIgnoreBuilderTest {

    @Test
    public void processExampleFileTest() throws IOException {
        String[] lines = {
                "# a comment", "*.elc", "*.pyc", "*~", System.lineSeparator(),
                "# switch to regexp syntax.",  "RE:^\\.pc" };

        List<String> matching = Arrays.asList("test.elc", "test.pyc", "test.thing~", ".pc");
        List<String> notMatching = Arrays.asList("test.foo", ".pc/stuff", "subidr/test.elc");

        writeFile(".bzrignore", Arrays.asList(lines));

        assertCorrect(new BazaarIgnoreBuilder(), matching, notMatching);
    }

    @Test
    public void negatedEntryIsNotAnInclusion() throws IOException {
        writeFile(".bzrignore", Arrays.asList("*.log", "!demo.log"));

        List<MatcherSet> matcherSets = new BazaarIgnoreBuilder().build(baseName);
        assertThat(matcherSets).allSatisfy(matcherSet -> assertThat(matcherSet.includes()).isEmpty());
        assertCorrect(matcherSets, baseName, Arrays.asList("other.log"), Arrays.asList("demo.log"));
    }

}
