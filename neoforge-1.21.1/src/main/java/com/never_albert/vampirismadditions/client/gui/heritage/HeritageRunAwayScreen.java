package com.never_albert.vampirismadditions.client.gui.heritage;

import com.never_albert.vampirismadditions.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Confirmation screen before running away from one's heritage using an Oblivion Potion on a lectern.
 */
public class HeritageRunAwayScreen extends ConfirmScreen {
    public HeritageRunAwayScreen(BlockPos lecternPos) {
        super(confirmed -> {
            if (confirmed) {
                ModNetwork.sendRunAway(lecternPos);
            }
            Minecraft.getInstance().setScreen(null);
        },
            Component.translatable("gui.vampirism_additions.heritage_run_away.title"),
            Component.translatable("gui.vampirism_additions.heritage_run_away.warning"));
    }
}
