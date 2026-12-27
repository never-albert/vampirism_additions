package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.BloodAltarBlock;
import com.never_albert.vampirismadditions.block.ChaliceBlock;
import com.never_albert.vampirismadditions.block.EndAltarPillarBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
        DeferredRegister.createBlocks(VampirismAdditions.MOD_ID);

    public static final DeferredBlock<Block> CHALICE = BLOCKS.register("chalice",
        () -> new ChaliceBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .lightLevel(s -> s.getValue(ChaliceBlock.FILLED) ? 7 : 0)
            .noOcclusion()));

    public static final DeferredBlock<Block> END_ALTAR_PILLAR = BLOCKS.register("end_altar_pillar",
        () -> new EndAltarPillarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(0.9F)
            .noOcclusion()));

    public static final DeferredBlock<Block> BLOOD_ALTAR = BLOCKS.register("blood_altar",
        () -> new BloodAltarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(8.0F, 1200.0F)
            .sound(SoundType.STONE)
            .lightLevel(s -> s.getValue(BloodAltarBlock.ACTIVE) ? 12 : 0)
            .noOcclusion()));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
