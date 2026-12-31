package com.never_albert.vampirismadditions.block;

import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.blocks.AltarPillarBlock;
import de.teamlapen.vampirism.core.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Altar Pillar filled with Gilded Iron Block.
 * Counts as an Iron Block tier pillar (value 2.0) for Altar of Infusion rituals.
 */
public class GildedIronAltarPillarBlock extends Block {
    private static final VoxelShape SHAPE = makeShapeFull();

    private static VoxelShape makeShapeFull() {
        VoxelShape a = Block.box(3, 0, 3, 13, 1, 13);
        VoxelShape b1 = Block.box(3, 0, 3, 4, 16, 4);
        VoxelShape b2 = Block.box(12, 0, 3, 13, 16, 4);
        VoxelShape b3 = Block.box(3, 0, 12, 4, 16, 13);
        VoxelShape b4 = Block.box(12, 0, 12, 13, 16, 13);
        VoxelShape c = Block.box(3, 15, 3, 13, 16, 13);
        VoxelShape empty = Shapes.or(a, b1, b2, b3, b4, c);
        VoxelShape fill1 = Block.box(4, 1, 2, 12, 15, 14);
        VoxelShape fill2 = Block.box(2, 1, 4, 14, 15, 12);
        return Shapes.or(empty, fill1, fill2);
    }

    public GildedIronAltarPillarBlock(Properties properties) {
        super(properties);
    }

    @NotNull
    @Override
    public VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @NotNull
    @Override
    public InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                 @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        ItemStack heldItem = player.getItemInHand(hand);
        if (heldItem.isEmpty()) {
            if (!player.getAbilities().instabuild) {
                player.setItemSlot(
                    hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND,
                    new ItemStack(ModItems.GILDED_IRON_BLOCK_ITEM.get())
                );
            }
            level.setBlockAndUpdate(pos, ModBlocks.ALTAR_PILLAR.get().defaultBlockState()
                .setValue(AltarPillarBlock.TYPE_PROPERTY, AltarPillarBlock.EnumPillarType.NONE));
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
