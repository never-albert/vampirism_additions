package com.never_albert.vampirismadditions.item;

import com.never_albert.vampirismadditions.registry.ModEffects;
import de.teamlapen.vampirism.api.items.IEntityCrossbowArrow;
import de.teamlapen.vampirism.api.items.IVampirismCrossbowArrow;
import de.teamlapen.vampirism.entity.CrossbowArrowEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 1:1 backport of Vampirism 26.1.2 Bleeding & Garlic Quarrels (Forge 1.20.1).
 */
public class CustomQuarrelItem extends ArrowItem implements IVampirismCrossbowArrow<CrossbowArrowEntity> {
    public enum QuarrelType {
        BLEEDING(0xFFAA0000, 0.5F, "tooltip.vampirism_additions.quarrel_bleeding"),
        GARLIC(0xFFFFFFFF, 1.0F, "tooltip.vampirism_additions.quarrel_garlic");

        public final int tipColor;
        public final float baseDamage;
        public final String tooltipKey;

        QuarrelType(int tipColor, float baseDamage, String tooltipKey) {
            this.tipColor = tipColor;
            this.baseDamage = baseDamage;
            this.tooltipKey = tooltipKey;
        }
    }

    private final QuarrelType quarrelType;

    public CustomQuarrelItem(QuarrelType quarrelType, Properties properties) {
        super(properties);
        this.quarrelType = quarrelType;
    }

    public QuarrelType getQuarrelType() {
        return this.quarrelType;
    }

    @Override
    public boolean isCanBeInfinite() {
        return false;
    }

    @Override
    public @NotNull AbstractArrow createArrow(@NotNull Level level, @NotNull ItemStack stack, @NotNull LivingEntity shooter) {
        CrossbowArrowEntity arrow = new CrossbowArrowEntity(level, shooter, stack.copyWithCount(1));
        arrow.setBaseDamage(this.quarrelType.baseDamage);
        arrow.setEffectsFromItem(stack);
        return arrow;
    }

    public AbstractProjectileDispenseBehavior createDispenseBehavior() {
        return new AbstractProjectileDispenseBehavior() {
            @Override
            protected @NotNull Projectile getProjectile(@NotNull Level level, @NotNull Position pos, @NotNull ItemStack stack) {
                CrossbowArrowEntity arrow = new CrossbowArrowEntity(level, pos.x(), pos.y(), pos.z(), stack.copyWithCount(1));
                arrow.setBaseDamage(CustomQuarrelItem.this.quarrelType.baseDamage);
                arrow.setEffectsFromItem(stack);
                arrow.pickup = AbstractArrow.Pickup.ALLOWED;
                return arrow;
            }
        };
    }

    @Override
    public void onHitBlock(ItemStack arrow, BlockPos blockPos, IEntityCrossbowArrow arrowEntity, Entity shootingEntity) {
    }

    @Override
    public void onHitEntity(ItemStack arrow, LivingEntity entity, IEntityCrossbowArrow arrowEntity, Entity shootingEntity) {
        if (this.quarrelType == QuarrelType.BLEEDING) {
            entity.addEffect(new MobEffectInstance(ModEffects.BLEEDING.get(), 40, 0, false, false));
        } else if (this.quarrelType == QuarrelType.GARLIC) {
            entity.addEffect(new MobEffectInstance(de.teamlapen.vampirism.core.ModEffects.GARLIC.get(), 100, 1));
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.quarrelType.tooltipKey).withStyle(ChatFormatting.GRAY));
    }
}
