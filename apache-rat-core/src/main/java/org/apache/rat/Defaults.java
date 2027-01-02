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
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import org.apache.rat.config.exclusion.StandardCollection;
import org.apache.rat.configuration.Format;
import org.apache.rat.configuration.LicenseReader;
import org.apache.rat.configuration.MatcherReader;
import org.apache.rat.configuration.XMLConfig;
import org.apache.rat.configuration.XMLConfigurationReader;
import org.apache.rat.license.ILicense;
import org.apache.rat.license.ILicenseFamily;
import org.apache.rat.license.LicenseSetFactory;
import org.apache.rat.license.LicenseSetFactory.LicenseFilter;
import org.apache.rat.utils.DefaultLog;
import org.apache.rat.utils.StandardXmlFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static java.lang.String.format;

/**
 * A class that provides the standard system defaults for the ReportConfiguration.
 * Properties in this class may be overridden or added to by configuration options in the various UIs.
 * See the specific UI for details.
 */
public final class Defaults {
    /** The default configuration file from the package. */
    private static final URI DEFAULT_CONFIG_URI;
    /** The path to the default configuration file. */
    // sonar wants this to be configurable.
    private static final String DEFAULT_CONFIG_PATH = "/org/apache/rat/default.xml"; // NOSONAR
    /** The default ARCHIVES processing style. */
    public static final ReportConfiguration.Processing ARCHIVE_PROCESSING = ReportConfiguration.Processing.NOTIFICATION;
    /** The default STANDARD processing style. */
    public static final ReportConfiguration.Processing STANDARD_PROCESSING = ReportConfiguration.Processing.ABSENCE;
    /** The default license families to list. */
    public static final LicenseFilter LIST_FAMILIES = LicenseFilter.NONE;
    /** The default licenses to list. */
    public static final LicenseFilter LIST_LICENSES = LicenseFilter.NONE;

    /** The license set factory to build license sets based upon default options */
    private final LicenseSetFactory setFactory;

    // TODO look at this static block with respect to the init() static method and figure out if we need both.
    static {
         URL url = Defaults.class.getResource(DEFAULT_CONFIG_PATH);
         URI uri = null;
         if (url == null) {
             DefaultLog.getInstance().error(format("Unable to read '%s'", DEFAULT_CONFIG_PATH));
         } else {
             try {
                 uri = url.toURI();
             } catch (URISyntaxException e) {
                 DefaultLog.getInstance().error("Unable to read " + url, e);
             }
         }
         DEFAULT_CONFIG_URI = uri;
    }
    /**
     * Initialize the system configuration reader.
     */
    public static void init() {
        Format fmt = Format.from(DEFAULT_CONFIG_URI);
        MatcherReader mReader = fmt.matcherReader();
        if (mReader != null) {
            mReader.addMatchers(DEFAULT_CONFIG_URI);
            mReader.readMatcherBuilders();
        } else {
            DefaultLog.getInstance().error("Unable to construct MatcherReader from " + DEFAULT_CONFIG_URI);
        }
    }

    /**
     * Builder constructs instances.
     * @param uris The set of URIs to read.
     */
    private Defaults(final Set<URI> uris) {
        this.setFactory = Defaults.readConfigFiles(uris);
    }

    /**
     * Gets a builder for a Defaults object.
     * @return the Builder.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Reads the configuration files.
     * @param uris the URIs to read.
     */
    private static LicenseSetFactory readConfigFiles(final Collection<URI> uris) {

        SortedSet<ILicense> licenses = new TreeSet<>();

        SortedSet<String> approvedLicenseCategories = new TreeSet<>();

        Map<URI, SortedSet<ILicenseFamily>> families = readFamilies(uris);

        for (URI uri : uris) {
            Format fmt = Format.from(uri);
            MatcherReader mReader = fmt.matcherReader();
            if (mReader != null) {
                mReader.addMatchers(uri);
                mReader.readMatcherBuilders();
            }

            LicenseReader lReader = fmt.licenseReader();
            if (lReader != null) {
                lReader.addLicenses(uri);
                if (lReader instanceof XMLConfigurationReader xmlReader) {
                    xmlReader.add(familiesFromOtherFiles(uri, families));
                }
                licenses.addAll(lReader.readLicenses());
                lReader.approvedLicenseId().stream().map(ILicenseFamily::makeCategory).forEach(approvedLicenseCategories::add);
            }
        }

        LicenseSetFactory result = new LicenseSetFactory(licenses);
        approvedLicenseCategories.forEach(result::approveLicenseCategory);
        return result;
    }

    /**
     * Reads the license families of each configuration file.
     * @param uris the URIs to read.
     * @return the families by file, in the order of the URIs.
     */
    private static Map<URI, SortedSet<ILicenseFamily>> readFamilies(final Collection<URI> uris) {
        Map<URI, SortedSet<ILicenseFamily>> result = new LinkedHashMap<>();
        for (URI uri : uris) {
            LicenseReader reader = Format.from(uri).licenseReader();
            if (reader != null) {
                reader.addLicenses(uri);
                result.put(uri, reader.readFamilies());
            }
        }
        return result;
    }

    /**
     * Creates a configuration with the license families that a file does not define itself. Only families are shared
     * between files: the matchers of one file must not replace those of another.
     * @param uri the file.
     * @param families the families by file.
     * @return the configuration with the families from the other files.
     */
    private static Document familiesFromOtherFiles(final URI uri, final Map<URI, SortedSet<ILicenseFamily>> families) {
        SortedSet<ILicenseFamily> others = new TreeSet<>();
        families.values().forEach(others::addAll);
        others.removeAll(families.get(uri));

        Document document = StandardXmlFactory.documentBuilder().newDocument();
        Element root = document.createElement(XMLConfig.FAMILIES);
        document.appendChild(root);
        for (ILicenseFamily family : others) {
            Element element = document.createElement(XMLConfig.FAMILY);
            element.setAttribute(XMLConfig.ATT_ID, family.getFamilyCategory());
            element.setAttribute(XMLConfig.ATT_NAME, family.getFamilyName());
            root.appendChild(element);
        }
        return document;
    }

    /**
     * Gets the default license set factory.
     * @return the default license set factory.
     */
    public LicenseSetFactory getLicenseSetFactory() {
        return setFactory;
    }

    /**
     * Gets the default exclusion processor.
     * @return the default exclusion processor.
     */
    public Collection<StandardCollection> getStandardExclusion() {
        return Arrays.asList(StandardCollection.MISC, StandardCollection.HIDDEN_DIR);
    }


    /**
     * The Defaults builder.
     */
    public static final class Builder {
        /** The list of URIs that we wil read to configure the Defaults */
        private final Set<URI> fileNames = new TreeSet<>();

        private Builder() {
            if (DEFAULT_CONFIG_URI == null) {
                DefaultLog.getInstance().error("Unable to read default.xml");
            } else {
               fileNames.add(DEFAULT_CONFIG_URI);
            }
        }

        /**
         * Adds a URL to a configuration file to be read.
         * @param uri the URI to add
         * @return this Builder for chaining
         */
        public Builder add(final URI uri) {
            fileNames.add(uri);
            return this;
        }

        /**
         * Adds the name of a configuration file to be read.
         * @param fileName the name of the file to add.
         * @return this Builder for chaining
         */
        public Builder add(final String fileName) {
            return add(new File(fileName));
        }

        /**
         * Adds a configuration file to be read.
         * @param file the File to add.
         * @return this Builder for chaining
         */
        public Builder add(final File file) {
            return add(file.toURI());
        }

        /**
         * Removes a file from the list of configuration files to process.
         * @param uri the URI of the file to remove.
         * @return this Builder for chaining
         */
        public Builder remove(final URI uri) {
            fileNames.remove(uri);
            return this;
        }

        /**
         * Removes a file name from the list of configuration files to process.
         * @param fileName the fileName of the file to remove.
         * @return this Builder for chaining
         */
        public Builder remove(final String fileName) {
            return remove(new File(fileName));
        }

        /**
         * Removes a file from the list of configuration files to process.
         * @param file the File of the file to remove.
         * @return this Builder for chaining
         */
        public Builder remove(final File file) {
            return remove(file.toURI());
        }

        /**
         * Removes the default definitions from the list of files to process.
         * @return this Builder for chaining
         */
        public Builder noDefault() {
            return remove(DEFAULT_CONFIG_URI);
        }

        /**
         * Builds the defaults object.
         * @return the current defaults object.
         */
        public Defaults build() {
            return new Defaults(fileNames);
        }
    }
}
