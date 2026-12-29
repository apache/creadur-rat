/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
import org.apache.rat.testhelpers.TextUtils

// excludeSubProjects=false covers only modules below the base directory
report = new File(basedir, 'target/rat.txt').text
assert TextUtils.isMatching("^  /pom.xml\\s+S ", report)
assert !report.contains('module1')
assert !report.contains('module2')

// with the common root as base directory, the report covers all modules
report = new File(basedir, 'target/rat-common-root.txt').text
assert TextUtils.isMatching("^  /parent/pom.xml\\s+S ", report)
assert TextUtils.isMatching("^  /module1/pom.xml\\s+S ", report)
assert TextUtils.isMatching("^  /module2/pom.xml\\s+S ", report)
