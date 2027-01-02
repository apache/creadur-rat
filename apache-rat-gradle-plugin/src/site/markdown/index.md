<!---
 Licensed to the Apache Software Foundation (ASF) under one or more
 contributor license agreements.  See the NOTICE file distributed with
 this work for additional information regarding copyright ownership.
 The ASF licenses this file to You under the Apache License, Version 2.0
 (the "License"); you may not use this file except in compliance with
 the License.  You may obtain a copy of the License at

      http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
-->

# Apache RAT Gradle Plugin

The plugin adds a `rat` extension and a `rat` task. If the plugin that provides the `check` task, such as `java`, comes before `org.apache.rat` in the `plugins` block, `check` also runs `rat`. Otherwise add that yourself with `tasks.named("check") { dependsOn("rat") }`. The plugin needs Gradle 8.8 and Java 17, or later versions.

Each run writes a plain text, an HTML and an XML report to `build/reports/rat`. Set `reportOutputDirectory` to use another directory, but choose one that holds nothing else, because every run deletes its contents first.

```kotlin
import org.apache.rat.config.exclusion.StandardCollection

plugins {
  id("org.apache.rat") version "VERSION"
}

rat {
  inputExcludeStds.addAll(StandardCollection.GRADLE, StandardCollection.IDEA)
  inputExcludes.add("gradle/wrapper/gradle-wrapper.jar")
}
```

The plugin is published to Maven Central, so add that repository to `settings.gradle.kts`:

```kotlin
pluginManagement {
  repositories {
    mavenCentral()
    gradlePluginPortal()
  }
}
```

Every option is described in [Gradle Options](gradle_options.html).
