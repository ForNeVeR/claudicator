<!--
SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>

SPDX-License-Identifier: MIT
-->

Contributor Guide
=================

Prerequisites
-------------
To build the plugin, nothing has to be installed: the JDK will be downloaded by the Gradle wrapper. To open the project in an IDE, you'll need JDK 25 or later.

Some of the infrastructure tasks require the following components:
- the [REUSE][reuse] tool,
- [.NET SDK][dotnet-sdk] 10 or later.

Build
-----
Use the following shell command. It will build a plugin ZIP archive in `build/distributions`.
```console
$ ./gradlew buildPlugin
```

Any warning in the Kotlin code or in the Gradle scripts is considered an error.

### Run IDE
To run a test instance of IntelliJ IDEA with the plugin, use the following shell command:
```console
$ ./gradlew runIde
```

Test
----
To run the tests and verify the plugin compatibility with the latest stable IntelliJ IDEA, use the following shell command:
```console
$ ./gradlew check
```

The tests don't need Claude Code: they use mock output from `src/test/resources`.

Upgrade the IDE Version
-----------------------
Update the following versions in the `gradle/libs.versions.toml`:
1. `intellij`;
2. `kotlin` (see the comment there for the link to the corresponding documentation);
3. `kotlinxCoroutines`: should be the same as in the target IntelliJ version.

If the minimal supported version has changed, then also update `sinceBuild` in the `build.gradle.kts`.

GitHub Actions
--------------
If you want to update the GitHub Actions used in the project, edit the file that generated them: `scripts/github-actions.fsx`.

Then run the following shell command:
```console
$ dotnet fsi scripts/github-actions.fsx
```

License Automation
------------------
<!-- REUSE-IgnoreStart -->
If the CI asks you to update the file licenses, follow one of these:
1. Update the headers manually (look at the existing files), something like this:
   ```kotlin
   // SPDX-FileCopyrightText: %year% %your name% <%your contact info, e.g. email%>
   //
   // SPDX-License-Identifier: MIT
   ```
   (accommodate to the file's comment style if required).
2. Alternately, use the [REUSE][reuse] tool:
   ```console
   $ reuse annotate --license MIT --copyright '%your name% <%your contact info, e.g. email%>' %file names to annotate%
   ```

(Feel free to attribute the changes to "claudicator contributors <https://github.com/ForNeVeR/claudicator>" instead of your name in a multi-author file, or if you don't want your name to be mentioned in the project's source: this doesn't mean you'll lose the copyright.)
<!-- REUSE-IgnoreEnd -->

[dotnet-sdk]: https://dotnet.microsoft.com/en-us/download
[reuse]: https://reuse.software/
