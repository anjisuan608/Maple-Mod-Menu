# Maple Mod Menu

Languages: **English** | [简体中文](README_zh.md) | [繁體中文](README_zh_Hant.md)

**Maple Mod Menu** (`maplemodmenu`) brings the overhauled mod list screen from [NeoForge PR #3073](https://github.com/neoforged/NeoForge/pull/3073) to **Forge** and **Fabric**, with built-in compatibility for Mod Menu's configuration screen, homepage/issues metadata, and update checker interfaces on Fabric.

## Supported Platforms

- **Fabric**
- **Forge**

> Each platform is built as its own separate JAR from a shared `common` UI codebase.

## Build Instructions

### Prerequisites

- **JDK 25** (configured via `JAVA_HOME` or available in `PATH`)
- **Gradle Wrapper** (bundled in this repository with SHA-256 checksum verification; no global Gradle installation required)

### Build Both Platforms

**Linux / macOS:**
```bash
chmod +x gradlew
./gradlew :fabric:build :forge:build
```

**Windows (PowerShell):**
```powershell
.\gradlew.bat :fabric:build :forge:build
```

### Build a Single Platform

```bash
# Fabric only
./gradlew :fabric:build

# Forge only
./gradlew :forge:build
```

### Override Build Version (Optional)

The default local version in `gradle.properties` is `26-SNAPSHOT`. You can override it from the command line:

```bash
./gradlew :fabric:build :forge:build -Pmod_version=26-custom
```

### Output Artifacts

After a successful build, the generated JARs are located at:

- **Fabric:** `fabric/build/libs/maplemodmenu-fabric-<version>.jar`
- **Forge:** `forge/build/libs/maplemodmenu-forge-<version>.jar`

(Matching `-sources.jar` files are generated in the same directories.)

## Project Structure

- `common/` — Shared mod list UI, config screen, localization (`en_us`, `zh_cn`, `zh_tw`, `zh_hk`), and runtime compatibility helpers
- `fabric/` — Fabric entrypoint, JSON config (`config/maplemodmenu.json`), and Mod Menu API compatibility
- `forge/` — Forge entrypoint, TOML config (`config/maplemodmenu-client.toml`), native config screen registration, and Forge fallback icon

## License & Notices

Licensed under **LGPL-2.1-only** (see [../LICENSE](../LICENSE)). For third-party attributions including NeoForge, Mod Menu (`MIT`), and the Forge icon notice, see [../THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md).
