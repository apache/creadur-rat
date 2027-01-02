/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.rat.configuration;

import org.apache.rat.ConfigurationException;
import org.apache.rat.analysis.IHeaderMatcher;
import org.apache.rat.config.parameters.ComponentType;
import org.apache.rat.config.parameters.Description;
import org.apache.rat.config.parameters.DescriptionBuilder;
import org.apache.rat.configuration.builders.AbstractBuilder;
import org.apache.rat.configuration.builders.AllBuilder;
import org.apache.rat.configuration.builders.AnyBuilder;
import org.apache.rat.configuration.builders.CopiedFromBuilder;
import org.apache.rat.configuration.builders.CopyrightBuilder;
import org.apache.rat.configuration.builders.MatcherRefBuilder;
import org.apache.rat.configuration.builders.NotBuilder;
import org.apache.rat.configuration.builders.OtherCopyrightBuilder;
import org.apache.rat.configuration.builders.RegexBuilder;
import org.apache.rat.configuration.builders.SpdxBuilder;
import org.apache.rat.configuration.builders.TextBuilder;
import org.apache.rat.test.utils.Resources;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests and constants for XML reader tests.
 */
public class XMLConfigurationReaderTest {

    /**
     * The expected IDs for the default configuration.
     */
    public static final String[] EXPECTED_IDS = {"AGPL", "AL", "BSD-3", "CDDL1", "EUPL", "GPL", "LGPL", "MIT", "OASIS",
            "W3C", "W3CD"};

    /**
     * The approved IDs for the default configuration.
     */
    public static final String[] APPROVED_IDS = {"AL", "BSD-3", "CDDL1", "MIT", "OASIS",
            "W3C", "W3CD"};

    /**
     * The expected licenses for the default configuration.
     */
    public static final String[] EXPECTED_LICENSES = {"AGPL-3.0", "AL1.0", "AL1.1", "AL2.0", "BSD-3", "DOJO", "TMF", "CDDL1", "ILLUMOS",
            "EUPL-1.0", "EUPL-1.1", "EUPL-1.2", "GPL1", "GPL2", "GPL3", "LGPL-2.0", "LGPL-2.1", "LGPL-3.0", "MIT", "OASIS", "W3C", "W3CD"};

    /**
     * The approved licenses for the default configuration.
     */
    public static final String[] APPROVED_LICENSES = { "AL1.0", "AL1.1", "AL2.0", "BSD-3", "DOJO", "TMF", "CDDL1", "ILLUMOS",
            "MIT", "OASIS", "W3C", "W3CD" };


    @Test
    void approvedLicenseIdTest() throws URISyntaxException {
        XMLConfigurationReader reader = new XMLConfigurationReader();
        URL url = XMLConfigurationReaderTest.class.getResource("/org/apache/rat/default.xml");
        assertThat(url).isNotNull();
        reader.read(url.toURI());

        Collection<String> actual = reader.approvedLicenseId();
        assertThat(actual).containsExactlyInAnyOrder(APPROVED_IDS);
    }

    @Test
    void approvedLicenseIdWithoutApprovedSectionTest() throws IOException {
        XMLConfigurationReader reader = new XMLConfigurationReader();
        reader.read(Resources.getResourceFile("OptionTools/One.xml").toURI());

        assertThat(reader.approvedLicenseId()).isEmpty();
    }

    @Test
    void LicensesTest() throws URISyntaxException {
        XMLConfigurationReader reader = new XMLConfigurationReader();
        URL url = XMLConfigurationReaderTest.class.getResource("/org/apache/rat/default.xml");
        assertThat(url).isNotNull();
        reader.read(url.toURI());
        assertThat(reader.readLicenses().stream().map(IHeaderMatcher::getId).toArray(String[]::new))
                .containsExactly(EXPECTED_LICENSES);
    }

    @Test
    void LicenseFamiliesTest() throws URISyntaxException {
        XMLConfigurationReader reader = new XMLConfigurationReader();
        URL url = XMLConfigurationReaderTest.class.getResource("/org/apache/rat/default.xml");
        assertThat(url).isNotNull();
        reader.read(url.toURI());

        Collection<String> actual = reader.readFamilies().stream().map(lf -> lf.getFamilyCategory().trim())
                .toList();
        assertThat(actual).containsExactlyInAnyOrder(EXPECTED_IDS);
    }

    /**
     * Checks if a matcher built from the class name is an instance of the provided class.
     * @param name the matcher name from the tracker.
     * @param clazz the expected class type.
     */
    private void checkMatcher(String name, Class<? extends AbstractBuilder> clazz) {
        AbstractBuilder builder = MatcherBuilderTracker.getMatcherBuilder(name);
        assertThat(builder).isNotNull();
        assertThat(clazz.isAssignableFrom(builder.getClass())).as(() -> name + " is not an instanceof " + clazz.getName())
                .isTrue();
    }

    @Test
    void checkSystemMatcherTest() throws URISyntaxException {
        XMLConfigurationReader reader = new XMLConfigurationReader();
        URL url = XMLConfigurationReaderTest.class.getResource("/org/apache/rat/default.xml");
        assertThat(url).isNotNull();
        URI uri = url.toURI();
        assertThat(uri).isNotNull();
        reader.read(uri);
        reader.readMatcherBuilders();
        checkMatcher("all", AllBuilder.class);
        checkMatcher("any", AnyBuilder.class);
        checkMatcher("copiedFrom", CopiedFromBuilder.class);
        checkMatcher("copyright", CopyrightBuilder.class);
        checkMatcher("matcherRef", MatcherRefBuilder.class);
        checkMatcher("not", NotBuilder.class);
        checkMatcher("otherCopyright", OtherCopyrightBuilder.class);
        checkMatcher("regex", RegexBuilder.class);
        checkMatcher("spdx", SpdxBuilder.class);
        checkMatcher("text", TextBuilder.class);
    }

    @Test
    void matcherWithoutNameAttributeHasDeclaredName() {
        String config = """
                <rat-config>
                  <families><family id="DECL" name="Declared"/></families>
                  <licenses><license family="DECL" id="DECL" name="Declared"><declaredMatcher>text</declaredMatcher></license></licenses>
                  <matchers><matcher class="%s"/><matcher class="%s"/><matcher class="%s"/></matchers>
                </rat-config>
                """.formatted(OtherNameBuilder.class.getName(), InheritingBuilder.class.getName(),
                        CompanyBuilder.class.getName());
        XMLConfigurationReader reader = new XMLConfigurationReader();
        reader.read(new StringReader(config));
        reader.readMatcherBuilders();

        checkMatcher("declaredMatcher", OtherNameBuilder.class);
        checkMatcher("otherName", OtherNameBuilder.class);
        checkMatcher("inheriting", InheritingBuilder.class);
        checkMatcher("company", CompanyBuilder.class);
        assertThat(MatcherBuilderTracker.getMatcherBuilder("text")).isExactlyInstanceOf(TextBuilder.class);
        assertThat(reader.readLicenses()).extracting(license -> license.getMatcher().getClass().getSimpleName())
                .containsExactly("DeclaredMatcher");
        assertThat(MatcherBuilderTracker.instance().getClasses()).doesNotHaveDuplicates();

        // another builder for the same matcher, in the same test because the tracker keeps the names
        MatcherBuilderTracker.addBuilder(DeclaredMatcherBuilder.class.getName(), null);

        assertThat(MatcherBuilderTracker.getMatcherBuilder("otherName")).isExactlyInstanceOf(OtherNameBuilder.class);
        assertThat(MatcherBuilderTracker.getMatcherBuilder("declaredMatcher")).isExactlyInstanceOf(DeclaredMatcherBuilder.class);

        MatcherBuilderTracker.addBuilder(OtherNameBuilder.class.getName(), null);
        assertThat(MatcherBuilderTracker.getMatcherBuilder("declaredMatcher")).isExactlyInstanceOf(DeclaredMatcherBuilder.class);
    }

    @Test
    void nameAttributeIsUsedForAnnotatedMatcher() {
        MatcherBuilderTracker.addBuilder(OtherNameBuilder.class.getName(), "explicitName");

        assertThat(MatcherBuilderTracker.getMatcherBuilder("explicitName")).isExactlyInstanceOf(OtherNameBuilder.class);
    }

    @Test
    void descriptionTest() throws SecurityException, URISyntaxException {
        XMLConfigurationReader reader = new XMLConfigurationReader();
        URL url = XMLConfigurationReaderTest.class.getResource("/org/apache/rat/default.xml");
        assertThat(url).isNotNull();
        URI uri = url.toURI();
        assertThat(uri).isNotNull();
        reader.read(uri);
        reader.readMatcherBuilders();

        IHeaderMatcher.Builder builder = MatcherBuilderTracker.getMatcherBuilder("copyright");
        Description desc = DescriptionBuilder.buildMap(builder.getClass());
        assertThat(desc).as(() -> "did not build description for 'copyright'").isNotNull();
        assertThat(desc.getCommonName()).isEqualTo("copyright");
        assertThat(desc.getType()).isEqualTo(ComponentType.MATCHER);
        assertThat(desc.isCollection()).isFalse();
        assertThat(desc.getChildType()).isNull();
        assertThat(desc.getDescription()).isEqualTo("A matcher that matches Copyright text. Uses regular expressions and so should only " +
                "be used when looking for copyrights with specific patterns that are not caught by a standard text " +
                "matcher. This matcher will match \"(C)\", \"copyright\", or \"©\". (text is not case sensitive). " +
                "It will also match things like Copyright (c) joe 1995 as well as Copyright (C) 1995 joe and " +
                "Copyright (C) joe 1995.");
        assertThat(desc.getChildren()).hasSize(4);
        assertThat(desc.getChildren()).containsKey("end");
        assertThat(desc.getChildren()).containsKey("start");
        assertThat(desc.getChildren()).containsKey("owner");
        assertThat(desc.getChildren()).containsKey("id");
    }

    @Test
    void checkWithXXETest() throws SecurityException {
        // as DOCTYPE is configured to be disallowed, we expect an error here
        final String contents = """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE user [
                    <!ENTITY xxe SYSTEM "file:///etc/passwd">
                ]>
                <user>
                    <name>John Doe</name>
                    <bio>&xxe;</bio>
                </user>
                """;

        final XMLConfigurationReader reader = new XMLConfigurationReader();
        final StringReader xml = new StringReader(contents);

       assertThatThrownBy(()->reader.read(xml))
               .isInstanceOf(ConfigurationException.class)
               .hasMessageContaining("Unable to read inputSource");
    }

}
