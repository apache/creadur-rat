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

// the POM files that a report lists as standard files, relative to the checked module
def poms = { String module, String report ->
    def text = new File(basedir, "${module}/target/${report}").text
    (text =~ /(?m)^  (\/\S*pom\.xml)\s+S /).collect { it[1] } as Set
}

// each module, and the modules below it
def modules = [
        '.'              : ['/moduleA', '/moduleA/moduleC', '/moduleA/moduleD', '/moduleB', '/moduleB/moduleE', '/moduleB/moduleF'],
        'moduleA'        : ['/moduleC', '/moduleD'],
        'moduleA/moduleC': [],
        'moduleA/moduleD': [],
        'moduleB'        : ['/moduleE', '/moduleF'],
        'moduleB/moduleE': [],
        'moduleB/moduleF': []
]
for (module in modules) {
    // by default, the modules below are excluded at every level
    assert poms(module.key, 'rat.txt') == ['/pom.xml'] as Set

    // with excludeSubProjects=false, the report lists all of them
    assert poms(module.key, 'rat-with-subprojects.txt') == ['/pom.xml', *module.value.collect { it + '/pom.xml' }] as Set
}
