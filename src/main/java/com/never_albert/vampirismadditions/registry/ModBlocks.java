package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.BloodAltarBlock;
import com.never_albert.vampirismadditions.block.ChaliceBlock;
import com.never_albert.vampirismadditions.block.EndAltarPillarBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, VampirismAdditions.MOD_ID);

    public static final RegistryObject<Block> CHALICE = BLOCKS.register("chalice",
        () -> new ChaliceBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .lightLevel(s -> s.getValue(ChaliceBlock.FILLED) ? 7 : 0)
            .noOcclusion()));

    public static final RegistryObject<Block> END_ALTAR_PILLAR = BLOCKS.register("end_altar_pillar",
        () -> new EndAltarPillarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(0.9F)
            .noOcclusion()));

    public static final RegistryObject<Block> BLOOD_ALTAR = BLOCKS.register("blood_altar",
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
