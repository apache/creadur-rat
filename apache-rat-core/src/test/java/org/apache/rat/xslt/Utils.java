/*
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   https://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 */
package org.apache.rat.xslt;

import org.apache.rat.api.Document;
import org.apache.rat.report.xml.writer.XmlWriter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public class Utils {
    private Utils() {
        // do not instantiate
    }

    static void startReport(XmlWriter writer) throws IOException {
        writer.startDocument()
                .startElement("rat-report")
                .attribute("timestamp", "2024-03-29T15:04:42+01:00")
                .startElement("version")
                .attribute("product", "Apache RAT")
                .attribute("vendor", "Apache Software Foundation")
                .attribute("version", "XSLT testing version")
                .closeElement();
    }

    static void resource(XmlWriter writer, String name, Document.Type type, String mediaType, String encoding, boolean isDirectory, License... licenses) throws IOException {
        new Resource(name, type, mediaType, encoding, isDirectory, licenses).write(writer);
    }

    public static record License(String name, String id, String family, boolean approval, String note) {
        public void write(XmlWriter writer) throws IOException {
            writer.startElement("license")
                    .attribute("name", name)
                    .attribute("id", id)
                    .attribute("family", family)
                    .attribute("approval", Boolean.toString(approval));
            if (note != null) {
                writer.startElement("note")
                        .cdata(note)
                        .closeElement();
            }
            writer.closeElement();
        }
    }

    public static class Resource {
        private final String name;
        private final String type;
        private final String mediaType;
        private final String encoding;
        private final boolean isDirectory;
        private final List<License> licenses;

        Resource(String name, Document.Type type, String mediaType, String encoding, boolean isDirectory, License... licenses) {
            this.name = name;
            this.type = type.name();
            this.mediaType = mediaType;
            this.encoding = encoding;
            this.isDirectory = isDirectory;
            this.licenses = Arrays.asList(licenses);
        }

        public void write(XmlWriter writer) throws IOException {
            writer.startElement("resource")
                    .attribute("name", name)
                    .attribute("type", type)
                    .attribute("mediaType", mediaType);
            if (encoding != null) {
                writer.attribute("encoding", encoding);
            }
            if (isDirectory) {
                writer.attribute("isDirectory", "true");
            }
            for (License license : licenses) {
                license.write(writer);
            }
            writer.closeElement();
        }
    }
}
