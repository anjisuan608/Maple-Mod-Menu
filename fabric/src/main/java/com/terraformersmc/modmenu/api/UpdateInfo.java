package com.terraformersmc.modmenu.api;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public interface UpdateInfo {
    boolean isUpdateAvailable();

    default Component getUpdateMessage() {
        return Component.translatable("neoforge.screen.mods.info.update", "").withStyle(ChatFormatting.GRAY);
    }

    String getDownloadLink();

    UpdateChannel getUpdateChannel();
}
