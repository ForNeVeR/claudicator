<!--
SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>

SPDX-License-Identifier: MIT
-->

Maintainer Guide
================

Rotate the Dependency Update Token
----------------------------------
This project uses a special GitHub application to manage the IntelliJ-based dependencies, as documented in [intellij-updater][].

To update the token:
1. Go to the [application settings][github.apps.intellij-updater].
2. Generate a new private key.
3. Copy the **App ID** to the `IJ_UPDATER_APP_ID` variable in [GitHub Actions secrets][github.secrets].
4. Copy the new private key to the `IJ_UPDATER_PRIVATE_KEY` variable in [GitHub Actions secrets][github.secrets].

[github.apps.intellij-updater]: https://github.com/settings/apps/intellij-updater
[github.secrets]: https://github.com/ForNeVeR/claudicator/settings/secrets/actions
[intellij-updater]: https://github.com/ForNeVeR/intellij-updater
