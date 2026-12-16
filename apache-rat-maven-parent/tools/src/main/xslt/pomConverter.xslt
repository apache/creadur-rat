<xsl:transform xmlns:xsl="http://www.w3.org/1999/XSL/Transform" version="2.0">

    <!--***********************************************************
     *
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
     *
     ***********************************************************-->

    <!-- This style sheet converts any rat-report.xml file.  -->

    <xsl:output method='xml'/>

    <xsl:template match="/">
        <xsl:apply-templates />
    </xsl:template>

    <xsl:template match="reporting/plugins/plugin[groupId='org.apache.rat']/version">
        <version>1.0.0-SNAPSHOT</version>
    </xsl:template>

    <xsl:template match="reporting/plugins/plugin[groupId='org.apache.rat']/version">
        <version>1.0.0-SNAPSHOT</version>
    </xsl:template>

    <xsl:template match="reporting/plugins/plugin[groupId='org.apache.rat']/version">
        <version>1.0.0-SNAPSHOT</version>
    </xsl:template>

    <xsl:template match="reporting/plugins/plugin[groupId='org.apache.rat']/configure">
        <configure>
            <xsl:apply-templates mode='rat'/>
        </configure>
    </xsl:template>

    <xsl:template mode="rat" match="inputExcludeStd">
        <inputExcludeStds><xsl:copy-of select="."/>></inputExcludeStds>
    </xsl:template>

</xsl:transform>
