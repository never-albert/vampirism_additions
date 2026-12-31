package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.BloodAltarBlock;
import com.never_albert.vampirismadditions.block.BloodHourglassBlock;
import com.never_albert.vampirismadditions.block.ChaliceBlock;
import com.never_albert.vampirismadditions.block.ColoredCandleHolderBlock;
import com.never_albert.vampirismadditions.block.EndAltarPillarBlock;
import com.never_albert.vampirismadditions.block.GildedIronAltarPillarBlock;
import com.never_albert.vampirismadditions.block.VampireSoulLanternBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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

    public static final RegistryObject<Block> GILDED_IRON_BLOCK = BLOCKS.register("gilded_iron_block",
        () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD)
            .requiresCorrectToolForDrops()
            .strength(4.0F, 10.0F)
            .sound(SoundType.METAL)));

    public static final RegistryObject<Block> GILDED_IRON_ALTAR_PILLAR = BLOCKS.register("gilded_iron_altar_pillar",
        () -> new GildedIronAltarPillarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD)
            .strength(0.9F)
            .noOcclusion()));

    public static final RegistryObject<Block> BLOOD_ALTAR = BLOCKS.register("blood_altar",
        () -> new BloodAltarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(8.0F, 1200.0F)
            .sound(SoundType.STONE)
            .lightLevel(s -> s.getValue(BloodAltarBlock.ACTIVE) ? 12 : 0)
            .noOcclusion()));

    public static final RegistryObject<Block> VAMPIRE_SOUL_LANTERN = BLOCKS.register("vampire_soul_lantern",
        () -> new VampireSoulLanternBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .requiresCorrectToolForDrops()
            .strength(3.5F)
            .sound(SoundType.LANTERN)
            .lightLevel(s -> 10)
            .noOcclusion()
            .pushReaction(PushReaction.DESTROY)));

    public static final RegistryObject<Block> BLOOD_SIEVE = BLOCKS.register("blood_sieve",
        () -> new com.never_albert.vampirismadditions.block.BloodSieveBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.5F)
            .sound(SoundType.WOOD)
            .noOcclusion()));

    public static final RegistryObject<Block> BLOOD_INFUSED_REFINED_IRON_BLOCK = BLOCKS.register("blood_infused_refined_iron_block",
        () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED)
            .requiresCorrectToolForDrops()
            .strength(5.0F, 6.0F)
            .sound(SoundType.METAL)));

    public static final RegistryObject<LiquidBlock> BLOOD = BLOCKS.register("blood",
        () -> new LiquidBlock(ModFluids.BLOOD, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_RED)
            .replaceable()
            .noCollission()
            .strength(100.0F)
            .pushReaction(PushReaction.DESTROY)
            .noLootTable()
            .liquid()
            .sound(SoundType.EMPTY)));

    public static final RegistryObject<Block> COLORED_CANDLE_STICK = BLOCKS.register("colored_candle_stick",
        () -> new ColoredCandleHolderBlock.FacingHolder(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(ColoredCandleHolderBlock.LIT) ? 12 : 0),
            "candle_stick", 1, ColoredCandleHolderBlock.stickShape()));

    public static final RegistryObject<Block> COLORED_WALL_CANDLE_STICK = BLOCKS.register("colored_wall_candle_stick",
        () -> new ColoredCandleHolderBlock.FacingHolder(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(ColoredCandleHolderBlock.LIT) ? 12 : 0),
            "candle_stick", 1, ColoredCandleHolderBlock.stickShape()));

    public static final RegistryObject<Block> COLORED_CANDELABRA = BLOCKS.register("colored_candelabra",
        () -> new ColoredCandleHolderBlock.FacingHolder(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(ColoredCandleHolderBlock.LIT) ? 14 : 0),
            "candelabra", 4, ColoredCandleHolderBlock.candelabraShape()));

    public static final RegistryObject<Block> COLORED_WALL_CANDELABRA = BLOCKS.register("colored_wall_candelabra",
        () -> new ColoredCandleHolderBlock.FacingHolder(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(ColoredCandleHolderBlock.LIT) ? 14 : 0),
            "candelabra", 4, ColoredCandleHolderBlock.candelabraShape()));

    public static final RegistryObject<Block> COLORED_CHANDELIER = BLOCKS.register("colored_chandelier",
        () -> new ColoredCandleHolderBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(2.5F).sound(SoundType.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(ColoredCandleHolderBlock.LIT) ? 15 : 0),
            false, "chandelier", 4, ColoredCandleHolderBlock.chandelierShape()));

    public static final RegistryObject<Block> BLOOD_HOURGLASS = BLOCKS.register("blood_hourglass",
        () -> new BloodHourglassBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(1.5F, 4.0F)
            .sound(SoundType.GLASS)
            .noOcclusion()));

    public static final RegistryObject<Block> BLOOD_INFUSER = BLOCKS.register("blood_infuser",
        () -> new com.never_albert.vampirismadditions.block.BloodInfuserBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(4.0F, 8.0F).sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion()
            .lightLevel(s -> s.getValue(com.never_albert.vampirismadditions.block.BloodInfuserBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> BLOOD_MIRROR = BLOCKS.register("blood_mirror",
        () -> new com.never_albert.vampirismadditions.block.BloodMirrorBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD)
            .strength(3.0F, 12.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .lightLevel(s -> s.getValue(com.never_albert.vampirismadditions.block.BloodMirrorBlock.LINKED) ? 7 : 0)));

    public static final RegistryObject<Block> DARK_WOOD_BLOOD_MIRROR = BLOCKS.register("dark_wood_blood_mirror",
        () -> new com.never_albert.vampirismadditions.block.BloodMirrorBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BROWN)
            .strength(2.5F, 8.0F)
            .sound(SoundType.WOOD)
            .noOcclusion()
            .lightLevel(s -> s.getValue(com.never_albert.vampirismadditions.block.BloodMirrorBlock.LINKED) ? 7 : 0)));

    public static final RegistryObject<Block> SEALED_CHEST = BLOCKS.register("sealed_chest",
        () -> new com.never_albert.vampirismadditions.block.SealedChestBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(3.0F, 3600000.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .lightLevel(s -> s.getValue(com.never_albert.vampirismadditions.block.SealedChestBlock.SEALED) ? 9 : 4)));

    public static final RegistryObject<Block> SILVER_TRAP = BLOCKS.register("silver_trap",
        () -> new com.never_albert.vampirismadditions.block.SilverTrapBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.5F, 6.0F)
            .sound(SoundType.METAL)
            .noCollission()
            .noOcclusion()
            .pushReaction(PushReaction.DESTROY)));

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
