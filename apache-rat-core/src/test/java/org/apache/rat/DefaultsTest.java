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
package org.apache.rat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.TreeSet;

import org.apache.commons.collections4.set.UnmodifiableSortedSet;
import org.apache.rat.analysis.matchers.SimpleRegexMatcher;
import org.apache.rat.analysis.matchers.SimpleTextMatcher;
import org.apache.rat.configuration.XMLConfigurationReaderTest;
import org.apache.rat.configuration.builders.RegexBuilder;
import org.apache.rat.configuration.builders.TextBuilder;
import org.apache.rat.license.ILicense;
import org.apache.rat.license.LicenseSetFactory;
import org.apache.rat.license.LicenseSetFactory.LicenseFilter;
import org.apache.rat.test.utils.Resources;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultsTest {
    private static final String[] FAMILIES = { "BSD-3", "GPL  ", "AL   ", "OASIS", "W3CD ", "W3C  ", "MIT  ", "CDDL1", "EUPL ",
            "AGPL ", "LGPL " };

    @Test
    void defaultConfigTest() {
        Defaults defaults = Defaults.builder().build();

        UnmodifiableSortedSet<ILicense> licenses = defaults.getLicenseSetFactory().getLicenses(LicenseFilter.ALL);

        TreeSet<String> names = new TreeSet<>();
        licenses.forEach(x -> names.add(x.getLicenseFamily().getFamilyCategory()));
        assertThat(names).hasSize(FAMILIES.length);
        Arrays.asList(FAMILIES).forEach(names::remove);
        assertThat(names).isEmpty();
    }

    @Test
    void licenseFromFileWithoutApprovedSectionIsNotApproved() throws IOException {
        LicenseSetFactory factory = Defaults.builder().add(extraLicense().toURI()).build().getLicenseSetFactory();

        assertThat(factory.getLicenses(LicenseFilter.ALL)).extracting(ILicense::getId).contains("ONE");
        assertThat(factory.getLicenses(LicenseFilter.APPROVED)).extracting(ILicense::getId)
                .containsExactlyInAnyOrder(XMLConfigurationReaderTest.APPROVED_LICENSES);
    }

    @Test
    void nothingIsApprovedWithoutDefaultsAndApprovedSection() throws IOException {
        LicenseSetFactory factory = Defaults.builder().noDefault().add(extraLicense().toURI()).build().getLicenseSetFactory();

        assertThat(factory.getLicenses(LicenseFilter.APPROVED)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"--licenses-approved", "--license-families-approved"})
    void commandLineApprovesLicenseFromFileWithoutApprovedSection(final String option, @TempDir final Path dir)
            throws IOException {
        String[] args = {"--config", extraLicense().getAbsolutePath(), "--configuration-no-defaults", option, "ONE", "--", "."};

        ReportConfiguration config = OptionCollection.parseCommands(dir.toFile(), args, o -> { }, true);

        assertThat(config.getLicenses(LicenseFilter.APPROVED)).extracting(ILicense::getId).containsExactly("ONE");
    }

    @Test
    void licenseUsesFamilyFromDefaults(@TempDir final Path dir) throws IOException {
        Path license = writeConfig(dir, "license.xml", license("AL"));

        LicenseSetFactory factory = Defaults.builder().add(license.toFile()).build().getLicenseSetFactory();

        assertThat(factory.getLicenses(LicenseFilter.APPROVED)).extracting(ILicense::getId).contains("EXTRA");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a.xml", "z.xml"})
    void licenseUsesFamilyFromOtherFile(final String familyFile, @TempDir final Path dir) throws IOException {
        Path license = writeConfig(dir, "license.xml", license("FAM"));
        Path family = writeConfig(dir, familyFile, "<families><family id='FAM' name='Other family'/></families>");

        LicenseSetFactory factory = Defaults.builder().noDefault().add(license.toFile()).add(family.toFile()).build()
                .getLicenseSetFactory();

        assertThat(factory.getLicenses(LicenseFilter.ALL)).extracting(x -> x.getLicenseFamily().getFamilyName())
                .containsExactly("Other family");
        assertThat(factory.getLicenses(LicenseFilter.APPROVED)).isEmpty();
    }

    @Test
    void familyInOwnFileWins(@TempDir final Path dir) throws IOException {
        Path own = writeConfig(dir, "own.xml", "<families><family id='AL' name='Own name'/></families>" + license("AL"));

        LicenseSetFactory factory = Defaults.builder().add(own.toFile()).build().getLicenseSetFactory();

        assertThat(factory.getLicenses(LicenseFilter.ALL)).filteredOn(x -> "EXTRA".equals(x.getId()))
                .extracting(x -> x.getLicenseFamily().getFamilyName()).containsExactly("Own name");
        assertThat(factory.getLicenses(LicenseFilter.ALL)).filteredOn(x -> "AL2.0".equals(x.getId()))
                .extracting(x -> x.getLicenseFamily().getFamilyName()).containsExactly("Apache License");
    }

    @Test
    void matcherNameStaysInItsFile(@TempDir final Path dir) throws IOException {
        Path first = writeConfig(dir, "a.xml", "<matchers><matcher class='" + TextBuilder.class.getName()
                + "' name='shared'/></matchers><licenses><license family='AL' id='FIRST' name='First'><shared>first</shared>"
                + "</license></licenses>");
        Path second = writeConfig(dir, "z.xml", "<matchers><matcher class='" + RegexBuilder.class.getName()
                + "' name='shared'/></matchers><licenses><license family='AL' id='SECOND' name='Second'><shared expression='second'/>"
                + "</license></licenses>");

        LicenseSetFactory factory = Defaults.builder().add(first.toFile()).add(second.toFile()).build().getLicenseSetFactory();

        assertThat(factory.getLicenses(LicenseFilter.ALL)).filteredOn(x -> "FIRST".equals(x.getId()))
                .extracting(ILicense::getMatcher).hasExactlyElementsOfTypes(SimpleTextMatcher.class);
        assertThat(factory.getLicenses(LicenseFilter.ALL)).filteredOn(x -> "SECOND".equals(x.getId()))
                .extracting(ILicense::getMatcher).hasExactlyElementsOfTypes(SimpleRegexMatcher.class);
    }

    private static String license(final String family) {
        return "<licenses><license family='" + family + "' id='EXTRA' name='Extra'><text>extra</text></license></licenses>";
    }

    private static Path writeConfig(final Path dir, final String name, final String content) throws IOException {
        return Files.writeString(dir.resolve(name), "<rat-config>" + content + "</rat-config>");
    }

    private static File extraLicense() throws IOException {
        return Resources.getResourceFile("OptionTools/One.xml");
    }
}
