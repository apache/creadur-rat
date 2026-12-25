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
package org.apache.rat.tools;

import org.apache.rat.documentation.options.AntOption;
import org.apache.rat.documentation.options.AntOptionCollection;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AntGeneratorTest {

    @Test
    public void testGenerateAntProject() throws IOException {
        AntGenerator.main( new String[]{"com.example", "AntExample", "target"});
        File f = new File("target/com/example/AntExample.java");
        assertTrue(f.exists());
    }

    @Test
    public void testGenerationWithoutParameters() {
        assertDoesNotThrow(() -> AntGenerator.main(null));
        assertDoesNotThrow(() -> AntGenerator.main(new String[]{}));
        assertDoesNotThrow(() -> AntGenerator.main(new String[]{"one"}));
        assertDoesNotThrow(() -> AntGenerator.main(new String[]{"one", "two"}));
    }

    @Test
    public void nestedElementMethodIsGeneratedForEveryOption() {
        for (AntOption option : new AntOptionCollection().getMappedOptions().toList()) {
            assertDoesNotThrow(() -> AntGenerator.getGenerateType(option).getMethod(option), option::getName);
        }
    }

    @Test
    public void optionWithoutSpecificTypeTakesNestedText() {
        AntOption option = new AntOptionCollection().getMappedOptions()
                .filter(o -> "editCopyright".equals(o.getName())).findFirst().orElseThrow();
        assertThat(AntGenerator.getGenerateType(option).getMethod(option))
                .contains("public void addConfiguredArg(Txt arg) {")
                .contains("addArg(\"" + option.keyValue() + "\", arg.value);");
    }
}
