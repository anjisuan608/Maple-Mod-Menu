# Third-Party Notices

This project (`maplemodmenu` / Maple Mod Menu) is maintained by **anjisuan608** with contributions/credits to **luosangguichen**, and is licensed under the **GNU Lesser General Public License v2.1 (`LGPL-2.1-only`)** (see [LICENSE](LICENSE)).

The following third-party open-source projects were referenced, ported, or implemented for API compatibility:

## 1. NeoForge
- **Repository:** https://github.com/neoforged/NeoForge
- **License:** GNU Lesser General Public License v2.1 (`LGPL-2.1-only`)
- **Usage:** The Mod List Screen UI layout, `ModDisplayInfo`, `ImageResource`, `ChangelogScreen`, custom widgets (`BackgroundWithPipingWidget`, `ResizableTextureImageWidget`, `SolidColorWidget`), update indicator sprite (`update_indicator.png`), and `neoforge.screen.mods.*` localization keys are ported from NeoForge PR #3073 (`net.neoforged.neoforge.client.gui.modlist.*`).
- **License Text:** See [LICENSE](LICENSE).

## 2. Mod Menu (Fabric Edition Only)
- **Repository:** https://github.com/TerraformersMC/ModMenu
- **License:** MIT License
- **Usage:** The Fabric edition implements the public API contract (`com.terraformersmc.modmenu.api.*`: `ModMenuApi`, `ConfigScreenFactory`, `UpdateChecker`, `UpdateInfo`, `UpdateChannel`), reads Mod Menu-compatible `fabric.mod.json` metadata (`contact.homepage`, `contact.issues`, `custom.modmenu.badges`, `custom.modmenu.parent`, `modmenu.descriptionTranslation.*`), and mirrors Mod Menu's conventions for `Client` / `Library` badge classification (including `fabric-api:module-lifecycle` and `fabric-loom:generated`), parent/child mod folding, and library visibility (`showLibraries`) for interoperability with Fabric mods. No Mod Menu textures or UI widget code are copied.
- **License Text:** See [LICENSE_MODMENU](LICENSE_MODMENU).

## 3. Minecraft Forge Icon (Forge Edition Only)
- **Source:** https://github.com/MinecraftForge/MinecraftForge / https://minecraftforge.net/
- **Asset:** `forge/src/main/resources/assets/maplemodmenu/textures/gui/minecraftforge_icon.png`
- **Usage & Notice:** The Minecraft Forge anvil logo is used solely within the Forge edition of Maple Mod Menu to visually identify the official `forge` entry in the mod list screen when Forge does not supply its own `iconFile`. All trademark and brand rights belong to the Minecraft Forge project; this mod is not affiliated with or endorsed by Minecraft Forge. This fallback icon will be removed or replaced if Forge adds an official `iconFile` or requests removal.
