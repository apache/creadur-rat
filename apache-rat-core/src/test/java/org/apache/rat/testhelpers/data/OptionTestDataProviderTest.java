package org.apache.rat.testhelpers.data;

import org.apache.rat.testhelpers.BaseOptionCollection;
import org.apache.rat.ui.UIOptionCollection;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class ReportTestDataProviderTest {

    protected UIOptionCollection<?> getUIOptionCollection() {
        return new BaseOptionCollection();
    }

    @Test
    void verifyTestNamesUnique() {
        ReportTestDataProvider underTest = new ReportTestDataProvider();
        Set<String> nameSet = new TreeSet<>();
        Set<TestData> testDataSet = underTest.getOptionTests(getUIOptionCollection());
        for (TestData testData : testDataSet) {
            assertThat(nameSet.add(testData.getTestName())).as(testData.getTestName() + "is a duplicate").isTrue();
        }
        Set<String> unwantedNames = nameSet.stream().filter(s -> s.contains(File.separator))
                .map(slashName -> slashName.substring(0, slashName.indexOf(File.separator)))
                .collect(Collectors.toSet());

        assertThat(nameSet).as("prefix must have suffix where prefix as been used with a suffix").doesNotContainAnyElementsOf(unwantedNames);
    }
}
