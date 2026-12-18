
/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
*
 * This software is copyright (c) 2015 by Alex Heneveld and Cloudsoft Corporation.
 * 
 * code lifted from https://github.com/ahgittin/license-audit-maven-plugin
 */
package org.apache.rat.mp;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.apache.maven.DefaultMaven;
import org.apache.maven.Maven;
import org.apache.maven.artifact.Artifact;
import org.apache.maven.artifact.DefaultArtifact;
import org.apache.maven.artifact.handler.DefaultArtifactHandler;
import org.apache.maven.execution.DefaultMavenExecutionRequest;
import org.apache.maven.execution.DefaultMavenExecutionResult;
import org.apache.maven.execution.MavenExecutionRequest;
import org.apache.maven.execution.MavenExecutionRequestPopulator;
import org.apache.maven.execution.MavenExecutionResult;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.lifecycle.internal.MojoDescriptorCreator;
import org.apache.maven.model.Plugin;
import org.apache.maven.plugin.Mojo;
import org.apache.maven.plugin.MojoExecution;
import org.apache.maven.plugin.PluginParameterExpressionEvaluator;
import org.apache.maven.plugin.descriptor.MojoDescriptor;
import org.apache.maven.plugin.descriptor.Parameter;
import org.apache.maven.plugin.descriptor.PluginDescriptor;
import org.apache.maven.plugin.descriptor.PluginDescriptorBuilder;
import org.apache.maven.project.MavenProject;
import org.apache.maven.project.ProjectBuilder;
import org.apache.maven.project.ProjectBuildingRequest;
import org.codehaus.plexus.ContainerConfiguration;
import org.codehaus.plexus.DefaultContainerConfiguration;
import org.codehaus.plexus.DefaultPlexusContainer;
import org.codehaus.plexus.PlexusConstants;
import org.codehaus.plexus.PlexusContainer;
import org.codehaus.plexus.classworlds.ClassWorld;
import org.codehaus.plexus.component.configurator.ComponentConfigurator;
import org.codehaus.plexus.component.configurator.expression.ExpressionEvaluator;
import org.codehaus.plexus.component.repository.ComponentDescriptor;
import org.codehaus.plexus.component.repository.exception.ComponentLookupException;
import org.codehaus.plexus.configuration.xml.XmlPlexusConfiguration;
import org.codehaus.plexus.util.InterpolationFilterReader;
import org.codehaus.plexus.util.xml.Xpp3Dom;
import org.eclipse.aether.DefaultRepositorySystemSession;
import org.eclipse.aether.internal.impl.SimpleLocalRepositoryManagerFactory;
import org.eclipse.aether.repository.LocalRepository;

/**
 * Creates configured {@link Mojo} instances from a POM file in the way Maven does, without a test framework.
 * <p>
 * It boots a Plexus container, registers this plugin's descriptor from {@code META-INF/maven/plugin.xml},
 * builds the {@link MavenProject} with the real {@link ProjectBuilder} and configures the mojo from the
 * project's plugin configuration. Unlike the harness's {@code AbstractMojoTestCase}, it sets the standard
 * Maven defaults: local repository and repository session, default remote repositories (not ~/.m2
 * settings) and a copy of the system properties.
 * <p>
 * The container and mojo configuration follow {@code AbstractMojoTestCase} from
 * maven-plugin-testing-harness 3.5.1, which extends JUnit 3's {@code TestCase}.
 */
public abstract class BetterAbstractMojoTestCase {

    private static final String PLUGIN_DESCRIPTOR = "META-INF/maven/plugin.xml";

    private PlexusContainer container;

    private Map<String, MojoDescriptor> mojoDescriptors;

    /**
     * Starts the container and registers the plugin descriptor.
     * @throws Exception if the container cannot start or the descriptor cannot be read.
     */
    protected void setUp() throws Exception {
        getContainer();
        Map<Object, Object> context = container.getContext().getContextData();
        try (InputStream is = getClass().getResourceAsStream("/" + PLUGIN_DESCRIPTOR);
             Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8);
             Reader interpolated = new InterpolationFilterReader(reader, context, "${", "}")) {
            PluginDescriptor pluginDescriptor = new PluginDescriptorBuilder().build(interpolated);
            Artifact artifact = new DefaultArtifact(pluginDescriptor.getGroupId(), pluginDescriptor.getArtifactId(),
                    pluginDescriptor.getVersion(), null, "jar", null, new DefaultArtifactHandler("jar"));
            artifact.setFile(pluginArtifactFile());
            pluginDescriptor.setPluginArtifact(artifact);
            pluginDescriptor.setArtifacts(Collections.singletonList(artifact));
            for (ComponentDescriptor<?> desc : pluginDescriptor.getComponents()) {
                container.addComponentDescriptor(desc);
            }
            mojoDescriptors = new HashMap<>();
            for (MojoDescriptor mojoDescriptor : pluginDescriptor.getMojos()) {
                mojoDescriptors.put(mojoDescriptor.getGoal(), mojoDescriptor);
            }
        }
    }

    /** The directory holding {@code META-INF/maven/plugin.xml}, or the working directory. */
    private File pluginArtifactFile() throws Exception {
        URL resource = getClass().getResource("/" + PLUGIN_DESCRIPTOR);
        if (resource != null && "file".equalsIgnoreCase(resource.getProtocol())) {
            String path = resource.getPath();
            if (path.endsWith(PLUGIN_DESCRIPTOR)) {
                File file = new File(path.substring(0, path.length() - PLUGIN_DESCRIPTOR.length()));
                if (file.exists()) {
                    return file.getCanonicalFile();
                }
            }
        }
        return new File(System.getProperty("basedir", ".")).getCanonicalFile();
    }

    protected PlexusContainer getContainer() throws Exception {
        if (container == null) {
            ClassWorld classWorld = new ClassWorld("plexus.core", Thread.currentThread().getContextClassLoader());
            ContainerConfiguration cc = new DefaultContainerConfiguration()
                    .setClassWorld(classWorld)
                    .setClassPathScanning(PlexusConstants.SCANNING_INDEX)
                    .setAutoWiring(true)
                    .setName("maven");
            container = new DefaultPlexusContainer(cc);
        }
        return container;
    }

    protected <T> T lookup(final Class<T> role) throws Exception {
        return getContainer().lookup(role);
    }

    protected MavenSession newMavenSession() {
        try {
            MavenExecutionRequest request = new DefaultMavenExecutionRequest();
            MavenExecutionResult result = new DefaultMavenExecutionResult();

            // populate sensible defaults, including repository basedir and remote repos
            MavenExecutionRequestPopulator populator = getContainer().lookup(MavenExecutionRequestPopulator.class);
            populator.populateDefaults(request);

            // needed to resolve Java version based profiles during project builds
            request.setSystemProperties(System.getProperties());

            // gives the repository session a local repository manager pointing at the local repository
            DefaultMaven maven = (DefaultMaven) getContainer().lookup(Maven.class);
            DefaultRepositorySystemSession repoSession = (DefaultRepositorySystemSession) maven
                    .newRepositorySession(request);
            repoSession.setLocalRepositoryManager(new SimpleLocalRepositoryManagerFactory().newInstance(repoSession,
                    new LocalRepository(request.getLocalRepository().getBasedir())));

            return new MavenSession(getContainer(), repoSession, request, result);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    protected MavenSession newMavenSession(final MavenProject project) {
        MavenSession session = newMavenSession();
        session.setCurrentProject(project);
        session.setProjects(Collections.singletonList(project));
        return session;
    }

    /**
     * Builds the {@link MavenProject} for the pom file and returns the configured mojo for the goal.
     */
    protected <T extends Mojo> T lookupConfiguredMojo(final File pom, final String goal) throws Exception {
        if (pom == null || !pom.exists()) {
            throw new IllegalArgumentException("POM file does not exist: " + pom);
        }
        ProjectBuildingRequest buildingRequest = newMavenSession().getProjectBuildingRequest();
        MavenProject project = lookup(ProjectBuilder.class).build(pom, buildingRequest).getProject();
        return lookupConfiguredMojo(project, goal);
    }

    @SuppressWarnings("unchecked")
    protected <T extends Mojo> T lookupConfiguredMojo(final MavenProject project, final String goal) throws Exception {
        MavenSession session = newMavenSession(project);
        MojoExecution execution = newMojoExecution(goal);
        MojoDescriptor mojoDescriptor = execution.getMojoDescriptor();

        T mojo = (T) getContainer().lookup(mojoDescriptor.getRole(), mojoDescriptor.getRoleHint());
        ExpressionEvaluator evaluator = new PluginParameterExpressionEvaluator(session, execution);

        Xpp3Dom configuration = null;
        Plugin plugin = project.getPlugin(mojoDescriptor.getPluginDescriptor().getPluginLookupKey());
        if (plugin != null) {
            configuration = (Xpp3Dom) plugin.getConfiguration();
        }
        if (configuration == null) {
            configuration = new Xpp3Dom("configuration");
        }
        configuration = Xpp3Dom.mergeXpp3Dom(configuration, execution.getConfiguration());

        String configuratorHint = mojoDescriptor.getComponentConfigurator() != null
                ? mojoDescriptor.getComponentConfigurator() : "basic";
        ComponentConfigurator configurator = getContainer().lookup(ComponentConfigurator.class, configuratorHint);
        configurator.configureComponent(mojo, new XmlPlexusConfiguration(configuration), evaluator,
                getContainer().getContainerRealm());
        return mojo;
    }

    private MojoExecution newMojoExecution(final String goal) throws ComponentLookupException {
        MojoDescriptor mojoDescriptor = mojoDescriptors.get(goal);
        if (mojoDescriptor == null) {
            throw new IllegalArgumentException("No MojoDescriptor for goal " + goal);
        }
        MojoExecution execution = new MojoExecution(mojoDescriptor);
        finalizeMojoConfiguration(execution);
        return execution;
    }

    /** As DefaultLifecycleExecutionPlanCalculator.finalizeMojoConfiguration(MojoExecution) in maven-core. */
    private static void finalizeMojoConfiguration(final MojoExecution mojoExecution) {
        MojoDescriptor mojoDescriptor = mojoExecution.getMojoDescriptor();
        Xpp3Dom executionConfiguration = mojoExecution.getConfiguration();
        if (executionConfiguration == null) {
            executionConfiguration = new Xpp3Dom("configuration");
        }
        Xpp3Dom defaultConfiguration = new Xpp3Dom(MojoDescriptorCreator.convert(mojoDescriptor));
        Xpp3Dom finalConfiguration = new Xpp3Dom("configuration");
        if (mojoDescriptor.getParameters() != null) {
            for (Parameter parameter : mojoDescriptor.getParameters()) {
                Xpp3Dom parameterConfiguration = executionConfiguration.getChild(parameter.getName());
                if (parameterConfiguration == null) {
                    parameterConfiguration = executionConfiguration.getChild(parameter.getAlias());
                }
                Xpp3Dom parameterDefaults = defaultConfiguration.getChild(parameter.getName());
                parameterConfiguration = Xpp3Dom.mergeXpp3Dom(parameterConfiguration, parameterDefaults, Boolean.TRUE);
                if (parameterConfiguration != null) {
                    parameterConfiguration = new Xpp3Dom(parameterConfiguration, parameter.getName());
                    String implementation = parameterConfiguration.getAttribute("implementation");
                    if ((implementation == null || implementation.isEmpty())
                            && parameter.getImplementation() != null && !parameter.getImplementation().isEmpty()) {
                        parameterConfiguration.setAttribute("implementation", parameter.getImplementation());
                    }
                    finalConfiguration.addChild(parameterConfiguration);
                }
            }
        }
        mojoExecution.setConfiguration(finalConfiguration);
    }
}
