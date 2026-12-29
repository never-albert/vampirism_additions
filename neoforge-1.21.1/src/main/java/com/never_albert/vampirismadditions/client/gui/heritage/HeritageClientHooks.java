package com.never_albert.vampirismadditions.client.gui.heritage;

import com.never_albert.vampirismadditions.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Client-side entry points for Heritage UI & packets (isolates client classes from common code).
 */
public final class HeritageClientHooks {
    private HeritageClientHooks() {}

    public static void openBookScreen(String targetName) {
        Minecraft.getInstance().setScreen(new HeritageScreen(null, targetName));
    }

    public static void openOwnScreen(@Nullable Screen backScreen) {
        Minecraft.getInstance().setScreen(new HeritageScreen(backScreen, null));
    }

    public static void handleHeritageData(ModNetwork.HeritageDataPacket packet) {
        if (Minecraft.getInstance().screen instanceof HeritageScreen screen) {
            screen.setHeritage(packet);
        }
    }

    public static void handleOpenLectern(BlockPos pos, boolean canTakeBook) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof HeritageScreen screen && screen.isShowingLectern(pos)) {
            if (canTakeBook) screen.allowTakingBook();
        } else {
            mc.setScreen(HeritageScreen.forLectern(pos, canTakeBook));
        }
    }

    public static void handleConfirmRunAway(BlockPos pos) {
        Minecraft.getInstance().setScreen(new HeritageRunAwayScreen(pos));
    }
}
