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
package org.apache.rat.anttasks;

import java.io.File;
import java.io.OutputStream;
import java.io.PrintStream;

import org.apache.tools.ant.BuildEvent;
import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.BuildListener;
import org.apache.tools.ant.MagicNames;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.ProjectHelper;
import org.apache.tools.ant.util.ProcessUtil;

/**
 * Configures an Ant project from a build file, runs its targets and captures their log and output.
 * <p>
 * Follows {@code org.apache.tools.ant.BuildFileRule} from ant-testutil, without its JUnit 4
 * {@code ExternalResource} base class.
 */
public final class AntBuildFile {
    /** Ant test property that holds the process id, as {@code MagicTestNames.TEST_PROCESS_ID}. */
    static final String TEST_PROCESS_ID = "ant.processid";
    /** Ant test property that holds the thread name, as {@code MagicTestNames.TEST_THREAD_NAME}. */
    static final String TEST_THREAD_NAME = "ant.threadname";
    /** System property that clears the basedir property, as {@code MagicTestNames.TEST_BASEDIR_IGNORE}. */
    private static final String TEST_BASEDIR_IGNORE = "ant.test.basedir.ignore";
    /** System property that holds the root directory of build files, as {@code MagicTestNames.TEST_ROOT_DIRECTORY}. */
    private static final String TEST_ROOT_DIRECTORY = "root";

    private Project project;
    private StringBuffer logBuffer;
    private StringBuffer outputBuffer;

    /**
     * Sets up the project from the named build file, logging at debug level.
     * @param filename the build file, relative to the {@code root} system property when that is set.
     * @throws BuildException if the build file cannot be parsed.
     */
    public void configureProject(final String filename) throws BuildException {
        logBuffer = new StringBuffer();
        project = new Project();
        if (Boolean.getBoolean(TEST_BASEDIR_IGNORE)) {
            System.clearProperty(MagicNames.PROJECT_BASEDIR);
        }
        project.init();
        File antFile = new File(System.getProperty(TEST_ROOT_DIRECTORY), filename);
        project.setProperty(TEST_PROCESS_ID, ProcessUtil.getProcessId("<Process>"));
        project.setProperty(TEST_THREAD_NAME, Thread.currentThread().getName());
        project.setUserProperty(MagicNames.ANT_FILE, antFile.getAbsolutePath());
        project.addBuildListener(new LogListener());
        ProjectHelper.configureProject(project, antFile);
    }

    /**
     * Executes a target of the configured project, capturing what it writes to {@code System.out}.
     * @param targetName the target to run.
     */
    public void executeTarget(final String targetName) {
        outputBuffer = new StringBuffer();
        PrintStream out = new PrintStream(new BufferOutputStream(outputBuffer));
        PrintStream err = new PrintStream(new BufferOutputStream(new StringBuffer()));
        logBuffer = new StringBuffer();
        synchronized (System.out) {
            PrintStream sysOut = System.out;
            PrintStream sysErr = System.err;
            sysOut.flush();
            sysErr.flush();
            try {
                System.setOut(out);
                System.setErr(err);
                project.executeTarget(targetName);
            } finally {
                System.setOut(sysOut);
                System.setErr(sysErr);
            }
        }
    }

    /**
     * @return the INFO, WARN and ERROR messages logged since the last configuration or target run.
     */
    public String getLog() {
        return logBuffer.toString();
    }

    /**
     * @return what the last target run wrote to {@code System.out}, without carriage returns.
     */
    public String getOutput() {
        return outputBuffer.toString().replace("\r", "");
    }

    /**
     * @return the configured project.
     */
    public Project getProject() {
        return project;
    }

    /** An output stream that appends each byte, as a character, to a buffer. */
    private static final class BufferOutputStream extends OutputStream {
        private final StringBuffer buffer;

        BufferOutputStream(final StringBuffer buffer) {
            this.buffer = buffer;
        }

        @Override
        public void write(final int b) {
            buffer.append((char) b);
        }
    }

    /** Collects INFO, WARN and ERROR messages into the log buffer. */
    private final class LogListener implements BuildListener {
        @Override
        public void buildStarted(final BuildEvent event) {
            // not recorded
        }

        @Override
        public void buildFinished(final BuildEvent event) {
            // not recorded
        }

        @Override
        public void targetStarted(final BuildEvent event) {
            // not recorded
        }

        @Override
        public void targetFinished(final BuildEvent event) {
            // not recorded
        }

        @Override
        public void taskStarted(final BuildEvent event) {
            // not recorded
        }

        @Override
        public void taskFinished(final BuildEvent event) {
            // not recorded
        }

        @Override
        public void messageLogged(final BuildEvent event) {
            int priority = event.getPriority();
            if (priority == Project.MSG_INFO || priority == Project.MSG_WARN || priority == Project.MSG_ERR) {
                logBuffer.append(event.getMessage());
            }
        }
    }
}
