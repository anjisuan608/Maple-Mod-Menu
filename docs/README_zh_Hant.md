<div align="center">
  <img src="../icon/icon-256x256.png" alt="Maple Mod Menu" width="128" height="128" />
  <h1>楓糖模組選單（Maple Mod Menu）</h1>
  <p><a href="README.md">English</a> | <a href="README_zh.md">简体中文</a> | <strong>繁體中文</strong></p>
  <p>一個面向 <strong>Fabric</strong> 與 <strong>Forge</strong> 平台的純用戶端模組目錄模組，移植 <a href="https://github.com/neoforged/NeoForge/pull/3073">NeoForge PR #3073</a> 的模組清單介面，並在 Fabric 端相容 Mod Menu 介面。</p>
</div>

## 建置

### 先決條件

- **JDK 25**（專案透過 Gradle Java Toolchain 指定 Java 25；CI 環境使用 BellSoft Liberica JDK 25）
- **Gradle**：使用儲存庫內建的 Gradle Wrapper（Linux/macOS 使用 `./gradlew`，Windows 使用 `.\gradlew.bat`；對應 Gradle 9.9.4，已啟用 SHA-256 校驗）
- **網路環境**：首次建置需聯網下載 Gradle、Minecraft 及各載入器相依套件

### 建置命令

#### 建置所有平台

```bash
# Linux / macOS
./gradlew :fabric:build :forge:build

# Windows
.\gradlew.bat :fabric:build :forge:build
```

#### 建置指定平台

```bash
./gradlew :fabric:build
./gradlew :forge:build
```

#### 自訂建置版本號（可選）

```bash
./gradlew :fabric:build :forge:build -Pmod_version=26-custom
```

### 產物位置

建置完成後，各平台模組主 JAR 檔案（不包含 `*-sources.jar`）位於：

- **Fabric**：`fabric/build/libs/maplemodmenu-fabric-<version>.jar`
- **Forge**：`forge/build/libs/maplemodmenu-forge-<version>.jar`

`gradle.properties` 中預設本地 `<version>` 為 `26-SNAPSHOT`。

## 目錄結構

- `common/` — 共用模組目錄介面、本地化資源（`en_us`、`zh_cn`、`zh_tw`、`zh_hk`）與執行時期相容層
- `fabric/` — Fabric 入口、JSON 設定（`config/maplemodmenu.json`）、徽標/子模組摺疊及 Mod Menu API 相容實作
- `forge/` — Forge 入口、TOML 設定（`config/maplemodmenu-client.toml`）、原生設定介面及 Forge 回退圖示
- `icon/` — 模組圖示與橫幅資源（見 [../icon/README.md](../icon/README.md)）

## 致謝與聲明

本專案基於並參考了以下第三方專案（詳見 [../THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)）：

- **[NeoForge](https://github.com/neoforged/NeoForge)**（`LGPL-2.1-only`）— 移植了 PR #3073 中的模組目錄版面、`ModDisplayInfo`、`ImageResource`、`ChangelogScreen`、自訂元件、更新標記與 `neoforge.screen.mods.*` 本地化鍵值。
- **[Mod Menu](https://github.com/TerraformersMC/ModMenu)**（`MIT`）— 在 Fabric 端實作其公開 API 契約（`com.terraformersmc.modmenu.api.*`）、中繼資料相容、徽標識別與子模組摺疊約定（詳見 [../LICENSE_MODMENU](../LICENSE_MODMENU)）。
- **[Minecraft Forge](https://github.com/MinecraftForge/MinecraftForge)** — Forge 版內建的鐵砧圖示僅用於在 Forge 本體未提供 `iconFile` 時標識 `forge` 條目。

## 授權條款

- **原始碼**：依據 **GNU 寬通用公共授權條款第 2.1 版（`LGPL-2.1-only`）** 授權，完整條款請參閱 [../LICENSE](../LICENSE)。
- **圖片與圖示（`icon/`）**：依據 **[創用 CC 姓名標示-非商業性-相同方式分享 4.0 國際授權條款（CC BY-NC-SA 4.0）](https://creativecommons.org/licenses/by-nc-sa/4.0/)** 授權（見 [../icon/README.md](../icon/README.md)）。
- **文件（`docs/`）**：依據 **[創用 CC 姓名標示-相同方式分享 4.0 國際授權條款（CC BY-SA 4.0）](https://creativecommons.org/licenses/by-sa/4.0/)** 授權。
