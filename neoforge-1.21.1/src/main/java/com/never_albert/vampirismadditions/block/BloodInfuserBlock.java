package com.never_albert.vampirismadditions.block;

import com.never_albert.vampirismadditions.item.LeechSwordItem;
import com.never_albert.vampirismadditions.item.MaterialVampireSwordItem;
import com.never_albert.vampirismadditions.item.PureBlood6Item;
import de.teamlapen.vampirism.core.ModItems;
import de.teamlapen.vampirism.items.PureBloodItem;
import de.teamlapen.vampirism.items.VampireSwordItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Backport of Vampirism 2.0 Blood Infuser (NeoForge 1.21.1).
 * Fill with Pure Blood or Blood Bucket, then infuse Iron Ingots/Blocks into Blood-Infused Iron
 * or repair Vampire Swords & Leech Swords.
 */
public class BloodInfuserBlock extends Block {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 14.0D, 16.0D);

    public BloodInfuserBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        boolean active = state.getValue(ACTIVE);

        if (!active) {
            boolean isPure = stack.getItem() instanceof PureBloodItem || stack.getItem() instanceof PureBlood6Item;
            boolean isBucket = stack.is(ModItems.BLOOD_BUCKET.get());
            if (isPure || isBucket) {
                if (!level.isClientSide()) {
                    level.setBlockAndUpdate(pos, state.setValue(ACTIVE, true));
                    if (!player.getAbilities().instabuild) {
                        if (isBucket) {
                            player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                        } else {
                            stack.shrink(1);
                            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                            if (!player.getInventory().add(bottle)) player.drop(bottle, false);
                        }
                    }
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.85F);
                    if (level instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.CRIMSON_SPORE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 16, 0.25, 0.15, 0.25, 0.02);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        // Basin is filled with blood -> infuse metals/gems or repair vampire sword
        ItemStack result = ItemStack.EMPTY;
        if (stack.is(Items.IRON_INGOT)) {
            result = new ItemStack(ModItems.BLOOD_INFUSED_IRON_INGOT.get());
        } else if (stack.is(ModItems.BLOOD_INFUSED_IRON_INGOT.get())) {
            result = new ItemStack(ModItems.BLOOD_INFUSED_ENHANCED_IRON_INGOT.get());
        } else if (stack.is(Items.IRON_BLOCK)) {
            result = new ItemStack(de.teamlapen.vampirism.core.ModBlocks.BLOOD_INFUSED_IRON_BLOCK.get());
        } else if (stack.is(Items.GOLD_INGOT)) {
            result = new ItemStack(com.never_albert.vampirismadditions.registry.ModItems.BLOOD_INFUSED_GOLD_INGOT.get());
        } else if (stack.is(Items.DIAMOND)) {
            result = new ItemStack(com.never_albert.vampirismadditions.registry.ModItems.BLOOD_INFUSED_DIAMOND.get());
        } else if (stack.is(Items.NETHERITE_INGOT)) {
            result = new ItemStack(com.never_albert.vampirismadditions.registry.ModItems.BLOOD_INFUSED_NETHERITE_INGOT.get());
        } else if (stack.getItem() instanceof MaterialVampireSwordItem sword
            && (MaterialVampireSwordItem.getPurity(stack) < MaterialVampireSwordItem.MAX_PURITY || !sword.isFullyCharged(stack))) {
            if (!level.isClientSide()) {
                int cur = MaterialVampireSwordItem.getPurity(stack);
                if (cur < MaterialVampireSwordItem.MAX_PURITY) {
                    MaterialVampireSwordItem.setPurity(stack, cur + 1);
                }
                sword.setCharged(stack, 1.0F);
                finishInfuse(level, pos, state);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        } else if ((stack.getItem() instanceof VampireSwordItem || stack.getItem() instanceof LeechSwordItem) && stack.isDamaged()) {
            if (!level.isClientSide()) {
                stack.setDamageValue(Math.max(0, stack.getDamageValue() - stack.getMaxDamage() / 2));
                finishInfuse(level, pos, state);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }

        if (!result.isEmpty()) {
            if (!level.isClientSide()) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (!player.getInventory().add(result)) {
                    player.drop(result, false);
                }
                finishInfuse(level, pos, state);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static void finishInfuse(Level level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state.setValue(ACTIVE, false));
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 20, 0.3, 0.25, 0.3, 0.05);
        }
    }
}
