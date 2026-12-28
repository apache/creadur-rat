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
package org.apache.rat.document;

import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.SortedSet;
import java.util.TreeSet;

import org.apache.rat.api.Document;
import org.apache.rat.config.exclusion.ExclusionUtils;
import org.apache.rat.utils.DefaultLog;

/**
 * Document wrapping a File object.
 */
public class FileDocument extends Document {

    /** The wrapped file */
    private final File file;

    /**
     * Creates a File document.
     * @param basedir the base directory for this document.
     * @param file the file to wrap.
     * @param nameMatcher the path matcher to filter files/directories with.
     */
    public FileDocument(final DocumentName basedir, final File file, final DocumentNameMatcher nameMatcher) {
        super(DocumentName.builder(file).setBaseName(basedir.getBaseName()).build(), nameMatcher);
        this.file = file;
    }

    /**
     * Creates a File document where the baseDir is the root directory.
     * @param file the file to wrap.
     * @param nameMatcher the path matcher to filter files/directories with.
     */
    public FileDocument(final File file, final DocumentNameMatcher nameMatcher) {
        super(DocumentName.builder(file).setBaseName(File.separator).build(), nameMatcher);
        this.file = file;
    }

    @Override
    public boolean isDirectory() {
        return file.isDirectory();
    }

    /**
     * {@inheritDoc}
     * @throws UncheckedIOException if the directory cannot be listed, for example because it is not readable.
     */
    @Override
    public SortedSet<Document> listChildren() {
        if (isDirectory()) {
            SortedSet<Document> result = new TreeSet<>();
            File[] files = file.listFiles();
            if (files == null) {
                throw new UncheckedIOException(String.format("Cannot list directory %s", file),
                        new IOException("The directory is not readable or an I/O error occurred"));
            }
            FileFilter fileFilter = ExclusionUtils.asFileFilter(name, nameMatcher);
            for (File child : files) {
                result.add(createChild(fileFilter, child));
            }
            return result;
        }
        return Collections.emptySortedSet();
    }

    /**
     * Creates the document for a child of this directory. Excluded files, symbolic links that do not resolve,
     * which have no content to check, and links that lead back to a directory being walked are ignored.
     * @param fileFilter the exclusion filter.
     * @param child the child file.
     * @return the document for the child.
     */
    private Document createChild(final FileFilter fileFilter, final File child) {
        if (!fileFilter.accept(child)) {
            return new IgnoredDocument(name, child, nameMatcher);
        }
        if (Files.isSymbolicLink(child.toPath())) {
            if (!child.exists()) {
                DefaultLog.getInstance().warn(String.format("Ignoring broken symbolic link: %s", child));
                return new IgnoredDocument(name, child, nameMatcher);
            }
            if (child.isDirectory() && leadsToAncestor(child)) {
                DefaultLog.getInstance().warn(String.format("Ignoring symbolic link cycle: %s", child));
                return new IgnoredDocument(name, child, nameMatcher);
            }
        }
        return new FileDocument(name, child, nameMatcher);
    }

    /**
     * Determines whether a symbolic link to a directory leads to one of the directories on the path to the link.
     * Following such a link would walk the same files again, without end if there is more than one.
     * @param link the symbolic link.
     * @return {@code true} if the target of the link is a directory that contains the link.
     */
    private static boolean leadsToAncestor(final File link) {
        try {
            Path target = link.toPath().toRealPath();
            for (File parent = link.getAbsoluteFile().getParentFile(); parent != null; parent = parent.getParentFile()) {
                if (target.equals(parent.toPath().toRealPath())) {
                    return true;
                }
            }
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException(String.format("Cannot resolve symbolic link %s", link), e);
        }
    }

    @Override
    public InputStream inputStream() throws IOException {
        return Files.newInputStream(file.toPath());
    }

    /**
     * Gets the file underlying this document.
     * @return the file underlying this document.
     */
    public File getFile() {
        return file;
    }
}
