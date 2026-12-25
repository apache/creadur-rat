<!-- SPDX-License-Identifier: Apache-2.0 -->
# Agent guidance

This file is read by automated agents (security scanners, code
analyzers, AI assistants) operating on this repository. It
points them at the human-authored references they should
consult before producing output.

# SECURITY
- Before reporting any security finding, consult [`SECURITY.md`](SECURITY.md)
  and the full threat model in [`THREAT_MODEL.md`](THREAT_MODEL.md).
- `THREAT_MODEL.md` defines RAT's scope, trust boundaries, the security
  properties RAT provides and disclaims, the adversary model, and the
  known non-findings used to triage scanner output.
- Report suspected vulnerabilities privately to security@apache.org; do not
  open public issues for them.

# CODE STYLE
- Use consistent naming conventions
- Follow language-specific style guides
- Keep functions small and focused
- Use meaningful variable and function names
- Add comments for complex logic
- Add package-info.java to each new package in the source tree
- Use assertj assertions in tests
- Do not use star imports in classes.
- String multiline concatenation should be replaced with Text Blocks java:S6126

# BEST PRACTICES
- **DRY (Don't Repeat Yourself)**: Avoid code duplication
- **SOLID Principles**: Follow object-oriented design principles
- **Error Handling**: Always handle potential errors gracefully
- **Security**: Consider security implications in your code
- **Version Control**: Write clear commit messages, referencing Apache Creadur Jira tickets if possible

# COMMUNICATION
- Explain your approach before implementing
- Break down complex solutions into steps
- Provide examples when helpful
- Ask clarifying questions when requirements are unclear

# PULL REQUESTS
- Start the commit message and pull request title with the RAT Jira key,
  for example `RAT-123: Skip the scan for pull requests from forks`.
- Keep each pull request focused on one Jira issue.
- Add an entry for each change to `src/changes/changes.xml`, in the
  current SNAPSHOT `<release>`:
  - Order the entries by issue number, highest first. Do not add every
    entry at the top: entries added in the same place conflict with each
    other, so each merge breaks the other open pull requests.
  - List `issue` first, then `type`. The types are `add`, `fix`, `update`
    and `remove`, as defined in
    [changes-2.0.0.xsd](https://maven.apache.org/xsd/changes-2.0.0.xsd).
  - `dev` must be a developer `<id>` from the root `pom.xml`: the changes
    report links it to `team.html#<id>`. Credit an author who is not
    listed there with `due-to`, and use the committer who handles the
    change as `dev`.
- Run `./mvnw -e -B -V -ntp clean install` before pushing; CI runs the
  same build on Linux, macOS and Windows, each with several JDKs.
- Then build the site, which CI also builds: a change can break the
  documentation RAT generates from its own code. Run
  `./mvnw -B clean package site site:stage` after the install, which puts
  the `apache-rat-core` tests jar in the local repository for the site
  reports. The helper script `.buildtools/site` runs the same command and
  then opens the staged site in a browser. Use JDK 21 or later: JDK 17,
  18 and 19 fail the site build (RAT-497).
- Pull requests from forks get no repository secrets, so the SonarQube
  `Build and analyze` job is skipped for them (RAT-599).

# RESTRICTIONS
- Always ask before making breaking changes
- Don't add unnecessary dependencies
- Follow the existing codebase patterns and conventions
- Test your solutions when possible with unit or integration tests
