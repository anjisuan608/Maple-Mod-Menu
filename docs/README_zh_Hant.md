# 楓糖模組選單（Maple Mod Menu）

語言：[English](README.md) | [简体中文](README_zh.md) | **繁體中文**

**楓糖模組選單（`maplemodmenu`）** 將 [NeoForge PR #3073](https://github.com/neoforged/NeoForge/pull/3073) 中重構的模組目錄介面移植至 **Forge** 與 **Fabric** 平台，並在 Fabric 端相容 Mod Menu 的設定介面、主頁/問題回報中繼資料以及更新檢查器介面。

## 支援平台

- **Fabric**
- **Forge**

> 兩個平台共用 `common` 介面與相容層程式碼，分別建置為獨立的 JAR 檔案。

## 建置方式

### 環境需求

- **JDK 25**（需正確設定 `JAVA_HOME` 或加入系統 `PATH`）
- **Gradle Wrapper**（儲存庫已內建並設定 SHA-256 校驗，無需預先安裝全域 Gradle）

### 同時建置雙端

**Linux / macOS：**
```bash
chmod +x gradlew
./gradlew :fabric:build :forge:build
```

**Windows（PowerShell）：**
```powershell
.\gradlew.bat :fabric:build :forge:build
```

### 單獨建置單一平台

```bash
# 僅建置 Fabric 版
./gradlew :fabric:build

# 僅建置 Forge 版
./gradlew :forge:build
```

### 自訂建置版本號（可選）

`gradle.properties` 中的預設本地建置版本為 `26-SNAPSHOT`，亦可透過參數臨時覆寫：

```bash
./gradlew :fabric:build :forge:build -Pmod_version=26-custom
```

### 建置產物位置

建置完成後，產生的 JAR 位於：

- **Fabric 版**：`fabric/build/libs/maplemodmenu-fabric-<version>.jar`
- **Forge 版**：`forge/build/libs/maplemodmenu-forge-<version>.jar`

（同目錄下會同步產生對應的 `-sources.jar`。）

## 目錄結構

- `common/` — 共用模組目錄介面、內建設定介面、本地化資源（`en_us`、`zh_cn`、`zh_tw`、`zh_hk`）與執行時期相容層
- `fabric/` — Fabric 入口、JSON 設定（`config/maplemodmenu.json`）及 Mod Menu API 相容實作
- `forge/` — Forge 入口、TOML 設定（`config/maplemodmenu-client.toml`）、原生設定介面註冊及 Forge 回退圖示

## 授權與合規說明

本專案遵循 **LGPL-2.1-only** 授權條款（見 [../LICENSE](../LICENSE)）。關於引用的第三方專案（NeoForge、Mod Menu `MIT` 授權及 Forge 圖示說明），請參閱 [../THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
