<div align="center">
  <img src="../icon/icon-256x256.png" alt="Maple Mod Menu" width="128" height="128" />
  <h1>Maple Mod Menu</h1>
  <p><strong>English</strong> | <a href="README_zh.md">简体中文</a> | <a href="README_zh_Hant.md">繁體中文</a></p>
  <p>A client-only mod for <strong>Fabric</strong> and <strong>Forge</strong> that ports the overhauled mod list screen from <a href="https://github.com/neoforged/NeoForge/pull/3073">NeoForge PR #3073</a>, with Mod Menu compatibility on Fabric.</p>
</div>

## Build

### Prerequisites

- **JDK 25** (configured via Gradle Java Toolchain; CI uses BellSoft Liberica JDK 25)
- **Gradle**: Use the bundled Gradle Wrapper (`./gradlew` on Linux/macOS, `.\gradlew.bat` on Windows; Gradle 9.9.4 with SHA-256 verification)
- **Network**: Required on the first build to download Gradle, Minecraft, and loader dependencies

### Build Commands

#### Build All Platforms

```bash
# Linux / macOS
./gradlew :fabric:build :forge:build

# Windows
.\gradlew.bat :fabric:build :forge:build
```

#### Build a Single Platform

```bash
./gradlew :fabric:build
./gradlew :forge:build
```

#### Override Build Version (Optional)

```bash
./gradlew :fabric:build :forge:build -Pmod_version=26-custom
```

### Output Artifacts

After a successful build, the main mod JAR files (excluding `*-sources.jar`) are located at:

- **Fabric**: `fabric/build/libs/maplemodmenu-fabric-<version>.jar`
- **Forge**: `forge/build/libs/maplemodmenu-forge-<version>.jar`

The default local `<version>` in `gradle.properties` is `26-SNAPSHOT`.

## Project Structure

- `common/` — Shared mod list UI, localization (`en_us`, `zh_cn`, `zh_tw`, `zh_hk`), and runtime compatibility helpers
- `fabric/` — Fabric entrypoint, JSON config (`config/maplemodmenu.json`), badges/parent folding, and Mod Menu API compatibility
- `forge/` — Forge entrypoint, TOML config (`config/maplemodmenu-client.toml`), native config screen, and Forge fallback icon
- `icon/` — Icon and banner assets (see [../icon/README.md](../icon/README.md))

## Acknowledgements & Notices

This project references and adapts components from the following third-party projects (see [../THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)):

- **[NeoForge](https://github.com/neoforged/NeoForge)** (`LGPL-2.1-only`) — Mod list screen layout, `ModDisplayInfo`, `ImageResource`, `ChangelogScreen`, widgets, update indicator sprite, and `neoforge.screen.mods.*` localization keys from PR #3073.
- **[Mod Menu](https://github.com/TerraformersMC/ModMenu)** (`MIT`) — Public API contract (`com.terraformersmc.modmenu.api.*`), metadata compatibility, badge classification, and parent/child folding conventions on Fabric (see [../LICENSE_MODMENU](../LICENSE_MODMENU)).
- **[Minecraft Forge](https://github.com/MinecraftForge/MinecraftForge)** — Forge anvil logo used exclusively in the Forge edition to identify the official `forge` entry when Forge does not provide an `iconFile`.

## License

- **Source Code**: Licensed under **GNU Lesser General Public License v2.1 (`LGPL-2.1-only`)** (see [../LICENSE](../LICENSE)).
- **Images & Icons (`icon/`)**: Licensed under **[CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/)** (see [../icon/README.md](../icon/README.md)).
- **Documentation (`docs/`)**: Licensed under **[CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)**.
