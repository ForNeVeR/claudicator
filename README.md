<!--
SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>

SPDX-License-Identifier: MIT
-->

claudicator [![Download][badge.plugin]][marketplace.plugin]
===========================================================
claudicator is a plugin for IntelliJ-based IDEs that shows your remaining Claude usage limits in the status bar.

![Screenshot][screenshot]

Requirements
------------
- Any IntelliJ-based IDE, version 2026.3 or later.
- [Claude Code][claude-code], signed in with a Claude subscription.

How to Use
----------
Open a project, and look at the status bar. There are two progress bars there: the upper one is for the 5-hour limit, the lower one is for the weekly limit. Both show how much is **left**.

- Hover over the widget to see the exact numbers, the time left until each limit resets, and how recent the data is.
- Click the widget to refresh the data immediately.
- To hide the widget, use the context menu of the status bar.

The percent text changes its color when there's 25% or less left, and then again at 10% or less.

The plugin runs `claude` in the project directory, so if your Claude configuration depends on the directory, then every project will show the limits of the corresponding account. The plugin does not run `claude` in projects that are not trusted.

The widget is hidden if the account has no usage limits (e.g., if Claude uses an API key in the project directory).

If the widget says **Cannot load usage**, hover over it to see the reason.

### Settings
Navigate to **Settings → Tools → claudicator**.

1. **5-hour limit percent** and **Weekly limit percent**: where to show the percent text — on the left, on the right, or nowhere. The **Prefix** is shown before the number (`h:` and `w:` by default), and may be empty.
2. **Refresh interval**: 5 minutes by default.
3. **Path to Claude**: leave empty to find `claude` in `PATH`.

Documentation
-------------
- [Changelog][docs.changelog]
- [Contributor Guide][docs.contributing]
- [Maintainer Guide][docs.maintaining]

License
-------
The project is distributed under the terms of [the MIT license][docs.license].

The license indication in the project's sources is compliant with the [REUSE specification v3.3][reuse.spec].

[badge.plugin]: https://img.shields.io/jetbrains/plugin/v/37779.svg
[claude-code]: https://code.claude.com/
[docs.changelog]: CHANGELOG.md
[docs.contributing]: CONTRIBUTING.md
[docs.license]: LICENSE.txt
[docs.maintaining]: MAINTAINING.md
[marketplace.plugin]: https://plugins.jetbrains.com/plugin/37779-claudicator
[reuse.spec]: https://reuse.software/spec-3.3/
[screenshot]: docs/screenshot.png
