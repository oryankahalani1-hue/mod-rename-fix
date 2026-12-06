# Mod Rename (Fabric 1.21.11)

A client-side starter mod that stores local display-name overrides for installed Fabric mods.

## Build

Run `gradle build` with JDK 21 and Gradle 8.14+, or push this repository to GitHub and use Actions > Build Mod Rename. The JAR is uploaded as the `mod-rename` artifact.

## Use

Install the built JAR alongside Fabric API. In Minecraft, open Controls and search for `Mod Rename` to assign a key. Open the editor, enter an installed mod ID (for example `sodium`), enter a custom display name, and save.

## Current limitation

This starter stores overrides in `config/mod-rename.properties` and displays the custom names in its own editor list. It does **not** patch third-party Mods-menu screens or replace their icons. The PNG path is stored as a setting only; icon rendering and Mod Menu integration are not implemented yet. It does not alter the original mod JARs.
