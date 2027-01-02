/*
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
 */
package org.apache.rat.documentation.options;

import java.io.File;
import java.util.Locale;
import java.util.function.Function;

import org.apache.commons.cli.Option;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.text.WordUtils;
import org.apache.rat.commandline.Converters;
import org.apache.rat.document.DocumentName;
import org.apache.rat.report.claim.ClaimStatistic;
import org.apache.rat.ui.UIOption;
import org.apache.rat.utils.CasedString;

import static java.lang.String.format;

/**
 * A representation of a CLI option for a Gradle plugin extension and task property.
 */
public final class GradleOption extends UIOption<GradleOption> {

    /**
     * Constructor.
     *
     * @param builder The GradleOption builder.
     */
    private GradleOption(final GradleOptionBuilder builder) {
        super(builder);
    }

    @Override
    protected String cleanupName(final Option option) {
        String name = GradleOptionBuilder.createName(optionCollection.rename(option)).toString();
        return !option.hasArgs() || name.endsWith("s") || name.endsWith("Approved") || name.endsWith("Denied") ? name : name + "s";
    }

    @Override
    public String getText() {
        return cleanupName(option);
    }

    private boolean isFile() {
        return option.getType() == File.class || option.getType() == DocumentName.class;
    }

    private String quotedKey() {
        return format("\"%s\"", keyValue());
    }

    public String getPropertyFunctionName() {
        return "get" + WordUtils.capitalize(getText());
    }

    public String getMethodSignature(final String indent) {
        StringBuilder sb = new StringBuilder();
        if (isDeprecated()) {
            sb.append(format("%s@Deprecated%n", indent));
        }

        Class<?> optionType = (Class<?>) option.getType();
        if (isFile()) {
            String propertyType = "RegularFileProperty";
            if (option.hasArgs()) {
                propertyType = "ConfigurableFileCollection";
            }
            return sb.append(format("%1$s%3$s %2$s()",
                            indent, getPropertyFunctionName(), propertyType))
                    .toString();
        } else {

            String propertyType = "Property";
            if (option.hasArgs()) {
                propertyType = "ListProperty";
            }

            String argType;
            if (option.hasArg()) {
                if (optionType.isEnum()) {
                    argType = optionType.getName();
                } else if (optionType == Integer.class) {
                    argType = "Integer";
                } else if (optionType == Long.class) {
                    argType = "Long";
                } else if (optionType == Pair.class && option.getConverter() == Converters.COUNTER_CONVERTER) {
                    argType = ClaimStatistic.Counter.class.getName().replace('$', '.') + ", Integer";
                    propertyType = "MapProperty";
                } else {
                    argType = "String";
                }
            } else {
                argType = "Boolean";
            }

            return sb.append(format("%1$s%3$s<%4$s> %2$s()",
                            indent, getPropertyFunctionName(), propertyType, argType))
                    .toString();
        }
    }

    public String getConverterBody(final String indent) {
        StringBuilder sb = new StringBuilder();

        String propFunc = format("options.%1$s()", getPropertyFunctionName());
        if (option.hasArg()) {
            if (isFile()) {
                String propertyType = "RegularFileProperty";
                if (option.hasArgs()) {
                    // ConfigurableFileCollection
                    sb.append(indent).append(format("for (File file : %1$s.getFiles()) {", propFunc)).append(System.lineSeparator());
                    sb.append(indent).append(format("  addArg(%1$s, file.getAbsolutePath());", quotedKey())).append(System.lineSeparator());
                } else {
                    // RegularFileProperty
                    sb.append(indent).append(format("if (%1$s.isPresent()) {",
                            propFunc)).append(System.lineSeparator());
                    sb.append(indent).append(format("    setArg(%1$s, %2$s.get().getAsFile().getAbsolutePath());",
                            quotedKey(), propFunc)).append(System.lineSeparator());
                }
                sb.append(indent).append("}").append(System.lineSeparator());
            } else {
                sb.append(indent).append(format("if (%1$s.isPresent()) {",
                        propFunc)).append(System.lineSeparator());
                if (option.hasArgs()) {
                    if (option.getType() == Pair.class && option.getConverter() == Converters.COUNTER_CONVERTER) {
                        // Gradle: MapProperty<X, Y>
                        sb.append(indent).append(format("    for (Map.Entry<?, ?> entry : %1$s.get().entrySet()) {",
                                propFunc)).append(System.lineSeparator());
                        sb.append(indent).append(format("        addArg(%1$s, entry.getKey().toString() + ':' + entry.getValue());",
                                quotedKey())).append(System.lineSeparator());
                        sb.append(indent).append("    }").append(System.lineSeparator());
                    } else {
                        // Gradle: ListProperty<X>
                        sb.append(indent).append(format("    for (Object elem : %1$s.get()) {",
                                propFunc)).append(System.lineSeparator());
                        sb.append(indent).append(format("        addArg(%1$s, elem.toString());",
                                quotedKey())).append(System.lineSeparator());
                        sb.append(indent).append("    }").append(System.lineSeparator());
                    }
                } else {
                    // Gradle: Property<X>
                    sb.append(indent).append(format("    setArg(%1$s, %2$s.get().toString());",
                            quotedKey(), propFunc)).append(System.lineSeparator());
                }
                sb.append(indent).append("}").append(System.lineSeparator());
            }
        } else {
            // Gradle: Property<Boolean>
            sb.append(indent).append(format("if (%1$s.isPresent() && %1$s.get()) {",
                    propFunc)).append(System.lineSeparator());
            sb.append(indent).append(format("    setArg(%1$s, null);",
                    quotedKey())).append(System.lineSeparator());
            sb.append(indent).append("} else {").append(System.lineSeparator());
            sb.append(indent).append(format("    removeArg(%1$s);",
                    quotedKey())).append(System.lineSeparator());
            sb.append(indent).append("}").append(System.lineSeparator());
        }

        return sb.toString();
    }

    public String getTaskBaseOverride(final String indent) {
        StringBuilder sb = new StringBuilder();

        sb.append(indent).append("@Override")
                .append(System.lineSeparator());
        String inputAnnotation = "@Input";
        if (isFile()) {
            sb.append(indent).append("@PathSensitive(PathSensitivity.RELATIVE)")
                    .append(System.lineSeparator());
            if (option.hasArgs()) {
                inputAnnotation = "@InputFiles";
            } else {
                inputAnnotation = "@InputFile";
            }
        }
        sb.append(indent).append(inputAnnotation)
                .append(System.lineSeparator());
        sb.append(indent).append("@Optional")
                .append(System.lineSeparator());
        sb.append(getMethodSignature(indent)).append(";").append(System.lineSeparator());

        return sb.toString();
    }

    @Override
    public String getExample() {
        if (!option.hasArg()) {
            return format("%s.set(true)", getText());
        }
        Class<?> type = (Class<?>) option.getType();
        if (type == Pair.class) {
            return format("%s.put(ClaimStatistic.Counter.UNAPPROVED, 1)", getText());
        }
        String value;
        if (isFile()) {
            value = format("file(\"%s\")", getArgName());
        } else if (type.isEnum()) {
            value = format("%s.%s", type.getSimpleName(), type.getEnumConstants()[0]);
        } else if (type == Integer.class || type == Long.class) {
            value = "1";
        } else {
            value = format("\"%s\"", getArgName());
        }
        String method = "set";
        if (option.hasArgs()) {
            method = isFile() ? "from" : "add";
        }
        return format("%s.%s(%s)", getText(), method, value);
    }

    /**
     * The builder for the GradleOptions.
     */
    public static final class GradleOptionBuilder extends UIOption.Builder<GradleOption, GradleOptionBuilder> {

        @Override
        protected Function<Option, CasedString> getNameFactory() {
            return o -> createName(optionCollection().rename(o));
        }

        @Override
        protected GradleOption doBuild() {
            return new GradleOption(this);
        }

        /**
         * Creates the Gradle property name, for example {@code inputExclude}, which {@code StringCase} calls PASCAL.
         * @param key the renamed key from the collection.
         * @return the name for the key.
         * @see GradleOptionCollection#rename(Option)
         */
        static CasedString createName(final String key) {
            return new CasedString(CasedString.StringCase.KEBAB, key.toLowerCase(Locale.ROOT)).as(CasedString.StringCase.PASCAL);
        }
    }
}
