<div align="center">
  <img src="../icon/icon-256x256.png" alt="Maple Mod Menu" width="128" height="128" />
  <h1>枫糖模组菜单（Maple Mod Menu）</h1>
  <p><a href="README.md">English</a> | <strong>简体中文</strong> | <a href="README_zh_Hant.md">繁體中文</a></p>
  <p>一个面向 <strong>Fabric</strong> 与 <strong>Forge</strong> 平台的纯客户端模组目录模组，移植 <a href="https://github.com/neoforged/NeoForge/pull/3073">NeoForge PR #3073</a> 的模组列表界面，并在 Fabric 端兼容 Mod Menu 接口。</p>
</div>

## 构建

### 先决条件

- **JDK 25**（项目通过 Gradle Java Toolchain 指定 Java 25；CI 环境使用 BellSoft Liberica JDK 25）
- **Gradle**：使用仓库内置的 Gradle Wrapper（Linux/macOS 使用 `./gradlew`，Windows 使用 `.\gradlew.bat`；对应 Gradle 9.9.4，已启用 SHA-256 校验）
- **网络环境**：首次构建需联网下载 Gradle、Minecraft 及各加载器依赖

### 构建命令

#### 构建所有平台

```bash
# Linux / macOS
./gradlew :fabric:build :forge:build

# Windows
.\gradlew.bat :fabric:build :forge:build
```

#### 构建指定平台

```bash
./gradlew :fabric:build
./gradlew :forge:build
```

#### 自定义构建版本号（可选）

```bash
./gradlew :fabric:build :forge:build -Pmod_version=26-custom
```

### 产物位置

构建完成后，各平台模组主 JAR 文件（不包含 `*-sources.jar`）位于：

- **Fabric**：`fabric/build/libs/maplemodmenu-fabric-<version>.jar`
- **Forge**：`forge/build/libs/maplemodmenu-forge-<version>.jar`

`gradle.properties` 中默认本地 `<version>` 为 `26-SNAPSHOT`。

## 目录结构

- `common/` — 共享模组目录界面、本地化资源（`en_us`、`zh_cn`、`zh_tw`、`zh_hk`）与运行时兼容层
- `fabric/` — Fabric 入口、JSON 配置（`config/maplemodmenu.json`）、徽标/子模组折叠及 Mod Menu API 兼容实现
- `forge/` — Forge 入口、TOML 配置（`config/maplemodmenu-client.toml`）、原生配置界面及 Forge 回退图标
- `icon/` — 模组图标与横幅资源（见 [../icon/README.md](../icon/README.md)）

## 致谢与声明

本项目基于并参考了以下第三方项目（详见 [../THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)）：

- **[NeoForge](https://github.com/neoforged/NeoForge)**（`LGPL-2.1-only`）— 移植了 PR #3073 中的模组目录布局、`ModDisplayInfo`、`ImageResource`、`ChangelogScreen`、自定义组件、更新角标与 `neoforge.screen.mods.*` 本地化键值。
- **[Mod Menu](https://github.com/TerraformersMC/ModMenu)**（`MIT`）— 在 Fabric 端实现其公共 API 契约（`com.terraformersmc.modmenu.api.*`）、元数据兼容、徽标识别与子模组折叠约定（详见 [../LICENSE_MODMENU](../LICENSE_MODMENU)）。
- **[Minecraft Forge](https://github.com/MinecraftForge/MinecraftForge)** — Forge 版内置的铁砧图标仅用于在 Forge 本体未提供 `iconFile` 时标识 `forge` 条目。

## 许可证

- **源代码**：依据 **GNU 宽通用公共许可证第 2.1 版（`LGPL-2.1-only`）** 授权，完整条款请参阅 [../LICENSE](../LICENSE)。
- **图片与图标（`icon/`）**：依据 **[知识共享 署名-非商业性使用-相同方式共享 4.0 国际许可协议（CC BY-NC-SA 4.0）](https://creativecommons.org/licenses/by-nc-sa/4.0/)** 授权（见 [../icon/README.md](../icon/README.md)）。
- **文档（`docs/`）**：依据 **[知识共享 署名-相同方式共享 4.0 国际许可协议（CC BY-SA 4.0）](https://creativecommons.org/licenses/by-sa/4.0/)** 授权。
