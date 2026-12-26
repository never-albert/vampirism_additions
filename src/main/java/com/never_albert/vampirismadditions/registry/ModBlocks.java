package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.ChaliceBlock;
import com.never_albert.vampirismadditions.block.VelmorraAltarBlock;
import com.never_albert.vampirismadditions.block.VelmorraPortalArchBlock;
import com.never_albert.vampirismadditions.block.VelmorraPortalBlock;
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

    public static final RegistryObject<Block> VELMORRA_ALTAR = BLOCKS.register("velmorra_altar",
        () -> new VelmorraAltarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE)
            .strength(4.0F, 1200.0F)
            .sound(SoundType.DEEPSLATE_BRICKS)
            .noOcclusion()));

    public static final RegistryObject<Block> VELMORRA_PORTAL_ARCH = BLOCKS.register("velmorra_portal_arch",
        () -> new VelmorraPortalArchBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE)
            .strength(4.0F, 1200.0F)
            .sound(SoundType.DEEPSLATE_BRICKS)
            .noOcclusion()));

    public static final RegistryObject<Block> VELMORRA_PORTAL = BLOCKS.register("velmorra_portal",
        () -> new VelmorraPortalBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED)
            .noCollission()
            .strength(-1.0F, 3600000.0F)
            .lightLevel(s -> 11)
            .noLootTable()));

    public static final RegistryObject<Block> CHALICE = BLOCKS.register("chalice",
        () -> new ChaliceBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .lightLevel(s -> s.getValue(ChaliceBlock.FILLED) ? 7 : 0)
            .noOcclusion()));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
