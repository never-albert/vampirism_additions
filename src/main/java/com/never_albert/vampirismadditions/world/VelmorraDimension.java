package com.never_albert.vampirismadditions.world;

import com.never_albert.vampirismadditions.VampirismAdditions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Optional;

public final class VelmorraDimension {
    public static final ResourceKey<Level> VELMORRA_LEVEL = ResourceKey.create(
        Registries.DIMENSION,
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "velmorra")
    );

    // Exact spawn point from Vampirism 2.0.0 VelmorraDimension.java
    public static final BlockPos SPAWN_POINT = new BlockPos(9, 197, -148);
    private static final int STRUCTURE_WIDTH = 271;
    private static final int STRUCTURE_DEPTH = 271;
    private static final int CASTLE_BASE_Y = 150;

    private VelmorraDimension() {}

    public static class CastleState extends SavedData {
        private static final String NAME = "vampirism_additions_velmorra_castle";
        private boolean placed = false;

        public static CastleState get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(CastleState::load, CastleState::new, NAME);
        }

        public static CastleState load(CompoundTag tag) {
            CastleState s = new CastleState();
            s.placed = tag.getBoolean("Placed");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("Placed", placed);
            return tag;
        }

        public boolean isPlaced() {
            return placed;
        }

        public void markPlaced() {
            this.placed = true;
            setDirty();
        }
    }

    /**
     * Places the real 60-piece Dracula's Castle from Vampirism 2.0.0 using StructureTemplateManager.
     */
    public static void ensureCastle(ServerLevel level) {
        CastleState state = CastleState.get(level);
        if (state.isPlaced()) return;

        StructureTemplateManager mgr = level.getStructureManager();
        BlockPos origin = new BlockPos(-STRUCTURE_WIDTH / 2 + 5, CASTLE_BASE_Y, -STRUCTURE_DEPTH / 2 + 5);
        StructurePlaceSettings settings = new StructurePlaceSettings()
            .setRotation(Rotation.NONE)
            .setMirror(Mirror.NONE)
            .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);

        int placedCount = 0;
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                for (int y = -1; y < 2; y++) {
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                        VampirismAdditions.MOD_ID, "dracula_castle/" + x + "_" + z + "_" + y);
                    Optional<StructureTemplate> tpl = mgr.get(id);
                    if (tpl.isPresent()) {
                        BlockPos piecePos = origin.offset(z * 48, y * 48, x * 48);
                        tpl.get().placeInWorld(level, piecePos, piecePos, settings, level.getRandom(), 2);
                        placedCount++;
                    }
                }
            }
        }
        VampirismAdditions.LOGGER.info("Placed {} Dracula Castle pieces in Velmorra.", placedCount);
        state.markPlaced();
    }

    public static void ensureArena(ServerLevel level) {
        ensureCastle(level);
    }

    public static boolean teleportToVelmorra(ServerPlayer player) {
        ServerLevel target = player.server.getLevel(VELMORRA_LEVEL);
        if (target == null) return false;
        ensureCastle(target);
        player.teleportTo(target, SPAWN_POINT.getX() + 0.5D, SPAWN_POINT.getY(), SPAWN_POINT.getZ() + 0.5D, 0.0F, 0.0F);
        return true;
    }

    public static boolean teleportToOverworld(ServerPlayer player) {
        ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
        if (overworld == null) return false;
        BlockPos spawn = overworld.getSharedSpawnPos();
        player.teleportTo(overworld, spawn.getX() + 0.5D, spawn.getY() + 1.0D, spawn.getZ() + 0.5D, player.getYRot(), player.getXRot());
        return true;
    }
}
