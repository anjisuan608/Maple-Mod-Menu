# 枫糖模组菜单（Maple Mod Menu）

语言：[English](README.md) | **简体中文** | [繁體中文](README_zh_Hant.md)

**枫糖模组菜单（`maplemodmenu`）** 将 [NeoForge PR #3073](https://github.com/neoforged/NeoForge/pull/3073) 中重构的模组目录界面移植到 **Forge** 与 **Fabric** 平台，并在 Fabric 端兼容 Mod Menu 的配置界面、主页/问题反馈元数据以及更新检查器接口。

## 支持平台

- **Fabric**
- **Forge**

> 两个平台共用 `common` 界面与兼容层代码，分别构建为独立的 JAR 文件。

## 构建方式

### 环境要求

- **JDK 25**（需正确配置 `JAVA_HOME` 或加入系统 `PATH`）
- **Gradle Wrapper**（仓库已内置并配置 SHA-256 校验，无需预先安装全局 Gradle）

### 同时构建双端

**Linux / macOS：**
```bash
chmod +x gradlew
./gradlew :fabric:build :forge:build
```

**Windows（PowerShell）：**
```powershell
.\gradlew.bat :fabric:build :forge:build
```

### 单独构建某一平台

```bash
# 仅构建 Fabric 版
./gradlew :fabric:build

# 仅构建 Forge 版
./gradlew :forge:build
```

### 自定义构建版本号（可选）

`gradle.properties` 中默认本地构建版本为 `26-SNAPSHOT`，也可以通过参数临时覆盖：

```bash
./gradlew :fabric:build :forge:build -Pmod_version=26-custom
```

### 构建产物位置

构建完成后，生成的 JAR 位于：

- **Fabric 版**：`fabric/build/libs/maplemodmenu-fabric-<version>.jar`
- **Forge 版**：`forge/build/libs/maplemodmenu-forge-<version>.jar`

（同目录下会同步生成对应的 `-sources.jar`。）

## 目录结构

- `common/` — 共享模组目录界面、内置配置界面、本地化资源（`en_us`、`zh_cn`、`zh_tw`、`zh_hk`）与运行时兼容层
- `fabric/` — Fabric 入口、JSON 配置（`config/maplemodmenu.json`）及 Mod Menu API 兼容实现
- `forge/` — Forge 入口、TOML 配置（`config/maplemodmenu-client.toml`）、原生配置界面注册及 Forge 回退图标

## 许可与合规说明

本项目遵循 **LGPL-2.1-only** 协议（见 [../LICENSE](../LICENSE)）。关于引用的第三方项目（NeoForge、Mod Menu `MIT` 协议及 Forge 图标说明），请查阅 [../THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
