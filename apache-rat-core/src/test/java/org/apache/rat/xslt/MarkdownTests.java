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
import org.apache.rat.commandline.StyleSheets;
import org.apache.rat.report.xml.writer.XmlWriter;
import org.apache.rat.utils.StandardXmlFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class MarkdownTests {
    private static final String MARKDOWN_CHARS = "\\`*_{}[]<>()#+-.!|";
    private static final String XML_ESCAPED_CHARS = "&'\"";

    private Transformer transformer;

    @BeforeEach
    void setup() throws TransformerConfigurationException, IOException {
        InputStream stream = StyleSheets.MARKDOWN.getStyleSheet().ioSupplier().get();
        transformer = StandardXmlFactory.createTransformer(stream);
    }

    @Test
    void escapeTest() throws IOException, TransformerException {
        Utils.License goodLicense = new Utils.License("goodLicense", "lic1", "lic", false, "This is a <<Good>> license");
        Utils.License badLicense = new Utils.License("badLicense", "lic2", "lic", false, "This is a <<Bad>> license");

        List<String> expected = new ArrayList<>();
        StringWriter document = new StringWriter();
        try (XmlWriter writer = new XmlWriter(document)) {
            Utils.startReport(writer);
            for (char c : MARKDOWN_CHARS.toCharArray()) {
                Utils.resource(writer, "Grin" + c + "Barret", Document.Type.STANDARD, "plain/text", "UTF-8", false, goodLicense, badLicense);
                expected.add("Grin\\" + c + "Barret");
            }
            for (char c : XML_ESCAPED_CHARS.toCharArray()) {
                String name = "Grin" + c + "Barret";
                Utils.resource(writer, name, Document.Type.STANDARD, "plain/text", "UTF-8", false, goodLicense, badLicense);
                expected.add("Grin" + c + "Barret");
            }
            writer.closeDocument();
        }

        StringWriter result = new StringWriter();
        transformer.transform(new StreamSource(new StringReader(document.toString())),
                new StreamResult(result));
        assertThat(result.toString()).contains(expected);
    }

}
