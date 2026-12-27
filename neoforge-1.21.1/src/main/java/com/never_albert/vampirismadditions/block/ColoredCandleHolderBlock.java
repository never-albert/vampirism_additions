package com.never_albert.vampirismadditions.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Colored candle holder backport (supports all 16 vanilla DyeColors, NeoForge 1.21.1).
 */
public class ColoredCandleHolderBlock extends Block {
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE_STICK = Block.box(6.0D, 0.0D, 6.0D, 10.0D, 11.0D, 10.0D);
    private static final VoxelShape SHAPE_CANDELABRA = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 14.0D, 13.0D);
    private static final VoxelShape SHAPE_CHANDELIER = Block.box(1.0D, 2.0D, 1.0D, 15.0D, 16.0D, 15.0D);

    private final boolean hasFacing;
    private final String baseVampirismBlockId;
    private final int candleCount;
    private final VoxelShape shape;

    public ColoredCandleHolderBlock(Properties properties, boolean hasFacing, String baseVampirismBlockId, int candleCount, VoxelShape shape) {
        super(properties);
        this.hasFacing = hasFacing;
        this.baseVampirismBlockId = baseVampirismBlockId;
        this.candleCount = candleCount;
        this.shape = shape;
        BlockState def = this.stateDefinition.any().setValue(COLOR, DyeColor.RED).setValue(LIT, false);
        if (hasFacing) {
            def = def.setValue(FACING, Direction.NORTH);
        }
        this.registerDefaultState(def);
    }

    public static VoxelShape stickShape() { return SHAPE_STICK; }
    public static VoxelShape candelabraShape() { return SHAPE_CANDELABRA; }
    public static VoxelShape chandelierShape() { return SHAPE_CHANDELIER; }

    public int getCandleCount() {
        return candleCount;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR, LIT);
    }

    public static class FacingHolder extends ColoredCandleHolderBlock {
        public FacingHolder(Properties properties, String baseVampirismBlockId, int candleCount, VoxelShape shape) {
            super(properties, true, baseVampirismBlockId, candleCount, shape);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FACING);
        }
    }

    @Nullable
    public static DyeColor getCandleColor(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!"minecraft".equals(id.getNamespace())) return null;
        String path = id.getPath();
        if (!path.endsWith("_candle")) return null;
        String colorName = path.substring(0, path.length() - "_candle".length());
        return DyeColor.byName(colorName, null);
    }

    public static Item getCandleItem(DyeColor color) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("minecraft", color.getName() + "_candle"));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
            if (!state.getValue(LIT)) {
                if (!level.isClientSide) {
                    level.setBlock(pos, state.setValue(LIT, true), 3);
                    level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    if (!player.isCreative()) {
                        if (stack.is(Items.FLINT_AND_STEEL)) {
                            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                        } else {
                            stack.shrink(1);
                        }
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LIT)) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(LIT, false), 3);
                level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        if (shape == SHAPE_CHANDELIER) {
            double[][] offsets = {
                {3.0 / 16.0, 11.75 / 16.0, 3.0 / 16.0},
                {13.0 / 16.0, 11.75 / 16.0, 3.0 / 16.0},
                {13.0 / 16.0, 11.75 / 16.0, 13.0 / 16.0},
                {3.0 / 16.0, 11.75 / 16.0, 13.0 / 16.0}
            };
            for (double[] off : offsets) {
                if (random.nextFloat() < 0.35F) {
                    level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + off[0], pos.getY() + off[1], pos.getZ() + off[2], 0.0D, 0.0D, 0.0D);
                }
            }
            return;
        }
        if (random.nextFloat() < 0.5F) {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5D, pos.getY() + 0.85D, pos.getZ() + 0.5D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>();
        Item holder = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("vampirism", baseVampirismBlockId));
        if (holder != Items.AIR) {
            drops.add(new ItemStack(holder));
        }
        Item candle = getCandleItem(state.getValue(COLOR));
        if (candle != Items.AIR) {
            drops.add(new ItemStack(candle, candleCount));
        }
        return drops;
    }
}
