# Chat Tweaks

Client-side chat enhancements for Minecraft 1.8.9 Forge, integrated with OneConfig.

## Usage

Install the jar with Forge 1.8.9 and OneConfig. Open the OneConfig settings page to configure the mod; its tabs, search controls, and jump-to-bottom controls are movable HUD elements. Use `/chattweaks export` to export chat.

## Features

- Configurable chat history up to 32,000 lines.
- Regex and player-name filters, with consecutive, time-window, or recent-history duplicate detection.
- Filter settings use a dedicated editor with one regex or player name per row; Enter adds a row.
- Right-click actions for copying a complete message or wrapped line, translating on demand, hiding, and pinning. Pinned messages preserve formatting, wrap across lines, and can be positioned as a OneConfig HUD with configurable prefix, colors, opacity, text scale, and wrap width.
- Search (`Ctrl+F`) with movable/scalable OneConfig controls; filtering applies to All.
- Party, Guild, and DM tabs can be dragged off the tab bar into floating chat panes and dragged back to dock. Pane positions and detached state last for the current game session only.
- Selecting Party or Guild routes plain messages through `/pc` or `/gc`. The DM recipient chooser stays inside a detached DM pane, or appears below the docked tabs when DM is active. It uses chat history for `/msg` recipients; slash commands you enter yourself are left unchanged.
- Unread counts, hover timestamps, tab-list player heads, chat opacity, and additional text scale.
- Export to `.minecraft\tarot\chatlogs\`.

## Translation

Translation uses Google's keyless Translate endpoint only after the user selects **Translate message**. The selected message's plain text is sent to that endpoint.

## Build

Use Java 8 or newer and run `gradlew.bat build`. The remapped Forge mod jar is written to `build\libs`.
