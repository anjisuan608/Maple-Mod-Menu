package org.anjisuan608.modmenu.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.anjisuan608.modmenu.MapleModMenu;

/**
 * Forge mod entry point. Safely no-ops on dedicated servers so server installs never fail to boot.
 */
@Mod(MapleModMenu.MOD_ID)
public class MapleModMenuForge {
    public MapleModMenuForge(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist.isClient()) {
            ForgeClientEntry.init(context);
        }
    }
}
