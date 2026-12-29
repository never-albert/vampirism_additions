package com.never_albert.vampirismadditions.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.never_albert.vampirismadditions.registry.ModDataComponents;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.items.PureBloodItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Exact 1:1 backport of Vampirism 26.1.2 PureLevel data component (NeoForge 1.21.1).
 * Levels:
 * -1 = none
 *  0 = I   (pure_blood_0)
 *  1 = II  (pure_blood_1)
 *  2 = III (pure_blood_2)
 *  3 = IV  (pure_blood_3)
 *  4 = V   (pure_blood_4)
 *  5 = VI  (sovereign_blood, magenta sovereign style)
 */
public record PureLevel(int level) {
    public static final PureLevel EMPTY = new PureLevel(-1);
    public static final PureLevel LOW = new PureLevel(0);
    public static final PureLevel SOVEREIGN = new PureLevel(5);
    public static final Style SOVEREIGN_STYLE = Style.EMPTY.withColor(0xFF1785);

    public static final Codec<PureLevel> CODEC = RecordCodecBuilder.create(inst -> inst.group(
        Codec.INT.fieldOf("level").forGetter(PureLevel::level)
    ).apply(inst, PureLevel::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PureLevel> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, PureLevel::level,
        PureLevel::new
    );

    public static ItemStack pureBlood(ItemStack stack, int level) {
        stack.set(ModDataComponents.PURE_LEVEL.get(), new PureLevel(level));
        return stack;
    }

    public static ItemStack pureBlood(ItemLike item, int level) {
        return pureBlood(new ItemStack(item), level);
    }

    public static int getLevel(ItemStack stack) {
        if (stack.isEmpty()) return -1;
        PureLevel comp = stack.get(ModDataComponents.PURE_LEVEL.get());
        if (comp != null) return comp.level();
        if (stack.getItem() instanceof PureBloodItem pbi) {
            return pbi.getLevel();
        }
        if (stack.is(ModItems.SOVEREIGN_BLOOD.get()) || stack.is(ModItems.PURE_BLOOD_5.get())) {
            return 5;
        }
        return -1;
    }

    public MutableComponent getPurityTooltip() {
        int displayNum = Math.max(1, Math.min(6, this.level + 1));
        return formatByPurity(Component.translatable(
            "tooltip.vampirism_additions.blood_purity",
            Component.translatable("tooltip.vampirism_additions.infused.level" + displayNum)
        ));
    }

    public MutableComponent formatByPurity(MutableComponent component) {
        return this.level == 5 ? component.withStyle(SOVEREIGN_STYLE) : component.withStyle(ChatFormatting.DARK_RED);
    }
}
