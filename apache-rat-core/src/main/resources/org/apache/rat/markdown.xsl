<?xml version='1.0' ?>
<!--
 Licensed to the Apache Software Foundation (ASF) under one   *
 or more contributor license agreements.  See the NOTICE file *
 distributed with this work for additional information        *
 regarding copyright ownership.  The ASF licenses this file   *
 to you under the Apache License, Version 2.0 (the            *
 "License"); you may not use this file except in compliance   *
 with the License.  You may obtain a copy of the License at   *
                                                              *
   http://www.apache.org/licenses/LICENSE-2.0                 *
                                                              *
 Unless required by applicable law or agreed to in writing,   *
 software distributed under the License is distributed on an  *
 "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 KIND, either express or implied.  See the License for the    *
 specific language governing permissions and limitations      *
 under the License.                                           *
-->
<xsl:stylesheet version="1.0"
                xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method='text'/>

    <xsl:variable name="newline">
        <xsl:text>&#xa;</xsl:text>
    </xsl:variable>
    <!-- The characters that Markdown or a Markdown table can interpret and that a backslash escapes. -->
    <xsl:variable name="special">\`*_[]|~</xsl:variable>

    <xsl:template match='/'>
        <xsl:text># Release Audit Tool report&#xa;&#xa;Generated at </xsl:text>
        <xsl:value-of select="rat-report/@timestamp"/>
        <xsl:text> by </xsl:text>
        <xsl:call-template name="escape">
            <xsl:with-param name="text" select='concat(rat-report/version/@product, " ", rat-report/version/@version, " (", rat-report/version/@vendor, ")")'/>
        </xsl:call-template>
        <xsl:value-of select="$newline"/>

        <xsl:if test="descendant::resource[license/@approval='false']">
            <xsl:text>&#xa;## Files with unapproved licenses&#xa;&#xa;</xsl:text>
            <xsl:apply-templates select="descendant::resource[license/@approval='false']" mode="list"/>
        </xsl:if>

        <xsl:text>&#xa;## Counters&#xa;&#xa;| Counter | Count | Within limits | Description |&#xa;| --- | ---: | --- | --- |&#xa;</xsl:text>
        <xsl:for-each select="descendant::statistic">
            <xsl:text>| </xsl:text>
            <xsl:call-template name="escape"><xsl:with-param name="text" select="@name"/></xsl:call-template>
            <xsl:value-of select='concat(" | ", @count, " | ")'/>
            <xsl:choose>
                <xsl:when test="@approval='false'">**no**</xsl:when>
                <xsl:otherwise>yes</xsl:otherwise>
            </xsl:choose>
            <xsl:text> | </xsl:text>
            <xsl:call-template name="escape"><xsl:with-param name="text" select="@description"/></xsl:call-template>
            <xsl:text> |&#xa;</xsl:text>
        </xsl:for-each>

        <xsl:call-template name="counts">
            <xsl:with-param name="title">Licenses detected</xsl:with-param>
            <xsl:with-param name="column">License</xsl:with-param>
            <xsl:with-param name="entries" select="descendant::licenseName"/>
        </xsl:call-template>
        <xsl:call-template name="counts">
            <xsl:with-param name="title">License categories detected</xsl:with-param>
            <xsl:with-param name="column">Category</xsl:with-param>
            <xsl:with-param name="entries" select="descendant::licenseCategory"/>
        </xsl:call-template>
        <xsl:call-template name="counts">
            <xsl:with-param name="title">Document types detected</xsl:with-param>
            <xsl:with-param name="column">Type</xsl:with-param>
            <xsl:with-param name="entries" select="descendant::documentType"/>
        </xsl:call-template>

        <xsl:if test="descendant::resource[@type='ARCHIVE']">
            <xsl:text>&#xa;## Archives&#xa;&#xa;</xsl:text>
            <xsl:apply-templates select="descendant::resource[@type='ARCHIVE']" mode="list"/>
        </xsl:if>

        <xsl:if test="descendant::resource">
            <xsl:text>&#xa;## Documents&#xa;&#xa;| Document | Type | Media type | Encoding | Licenses |&#xa;| --- | --- | --- | --- | --- |&#xa;</xsl:text>
            <xsl:for-each select="descendant::resource">
                <xsl:text>| </xsl:text>
                <xsl:call-template name="escape"><xsl:with-param name="text" select="@name"/></xsl:call-template>
                <xsl:if test="@isDirectory='true'"> (directory)</xsl:if>
                <xsl:value-of select='concat(" | ", @type, " | ")'/>
                <xsl:call-template name="escape"><xsl:with-param name="text" select="@mediaType"/></xsl:call-template>
                <xsl:value-of select='concat(" | ", @encoding, " | ")'/>
                <xsl:for-each select="license">
                    <xsl:if test="position() &gt; 1">, </xsl:if>
                    <xsl:call-template name="escape"><xsl:with-param name="text" select="@name"/></xsl:call-template>
                    <xsl:if test="@approval='false'"> **(unapproved)**</xsl:if>
                </xsl:for-each>
                <xsl:text> |&#xa;</xsl:text>
            </xsl:for-each>
        </xsl:if>
    </xsl:template>

    <xsl:template match="resource" mode="list">
        <xsl:text>- </xsl:text>
        <xsl:call-template name="escape"><xsl:with-param name="text" select="@name"/></xsl:call-template>
        <xsl:value-of select="$newline"/>
    </xsl:template>

    <xsl:template name="counts">
        <xsl:param name="title"/>
        <xsl:param name="column"/>
        <xsl:param name="entries"/>
        <xsl:if test="$entries">
            <xsl:value-of select='concat($newline, "## ", $title, $newline, $newline, "| ", $column, " | Count |", $newline, "| --- | ---: |", $newline)'/>
            <xsl:for-each select="$entries">
                <xsl:text>| </xsl:text>
                <xsl:call-template name="escape"><xsl:with-param name="text" select="@name"/></xsl:call-template>
                <xsl:value-of select='concat(" | ", @count, " |", $newline)'/>
            </xsl:for-each>
        </xsl:if>
    </xsl:template>

    <!-- Puts a backslash before each special character, writes the characters < > and & as entities, which Markdown
         renders as the character, and replaces line breaks, which would end a table row. -->
    <xsl:template name="escape">
        <xsl:param name="text"/>
        <xsl:variable name="first" select="substring($text, 1, 1)"/>
        <xsl:choose>
            <xsl:when test="translate($text, concat($special, '&lt;&gt;&amp;&#xa;&#xd;'), '') = $text">
                <xsl:value-of select="$text"/>
            </xsl:when>
            <xsl:otherwise>
                <xsl:choose>
                    <xsl:when test="$first = '&lt;'">&amp;lt;</xsl:when>
                    <xsl:when test="$first = '&gt;'">&amp;gt;</xsl:when>
                    <xsl:when test="$first = '&amp;'">&amp;amp;</xsl:when>
                    <xsl:otherwise>
                        <xsl:if test="contains($special, $first)">\</xsl:if>
                        <xsl:value-of select="translate($first, '&#xa;&#xd;', '  ')"/>
                    </xsl:otherwise>
                </xsl:choose>
                <xsl:call-template name="escape"><xsl:with-param name="text" select="substring($text, 2)"/></xsl:call-template>
            </xsl:otherwise>
        </xsl:choose>
    </xsl:template>
</xsl:stylesheet>
