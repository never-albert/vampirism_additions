package com.never_albert.vampirismadditions.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.Nullable;

public final class ClientHelper {
    private ClientHelper() {}

    @Nullable
    public static HolderLookup.Provider getClientRegistryAccess() {
        var mc = Minecraft.getInstance();
        return mc.level != null ? mc.level.registryAccess() : null;
    }
}
