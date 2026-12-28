package com.never_albert.vampirismadditions.compat;

import com.mojang.datafixers.util.Either;
import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.items.VampirismItemBloodFoodItem;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/**
 * Optional AppleSkin-style blood drop tooltip overlay for vampires (NeoForge 1.21.1).
 * Compatible with Vampirism blood foods (incl. Human Heart & Blood Burger),
 * Vampires Delight (vampiresdelight:vampire_food component), and raw meat/fish (+1 blood).
 * Only renders when AppleSkin is loaded and the local player is a vampire.
 */
public final class AppleSkinBloodTooltip {
    private static final ResourceLocation BLOOD_BG = ResourceLocation.fromNamespaceAndPath("vampirism", "blood_bar/background");
    private static final ResourceLocation BLOOD_HALF = ResourceLocation.fromNamespaceAndPath("vampirism", "blood_bar/half");
    private static final ResourceLocation BLOOD_FULL = ResourceLocation.fromNamespaceAndPath("vampirism", "blood_bar/full");
    private static final ResourceLocation VD_VAMPIRE_FOOD_ID = ResourceLocation.fromNamespaceAndPath("vampiresdelight", "vampire_food");

    private AppleSkinBloodTooltip() {}

    public static int getBloodValue(ItemStack stack, Player player) {
        if (stack.isEmpty() || player == null) return 0;

        // 1. Vampirism / Vampirism Additions blood food (e.g., Human Heart, Blood Burger)
        if (stack.getItem() instanceof VampirismItemBloodFoodItem bloodFood) {
            FoodProperties props = bloodFood.getFoodProperties(stack, player);
            if (props != null && props.nutrition() > 0) {
                return props.nutrition();
            }
        }

        // 2. Vampires Delight vampire_food DataComponent (no hard dependency)
        if (ModList.get().isLoaded("vampiresdelight")) {
            DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(VD_VAMPIRE_FOOD_ID);
            if (type != null) {
                Object val = stack.get(type);
                if (val instanceof FoodProperties props && props.nutrition() > 0) {
                    return props.nutrition();
                }
            }
        }

        // 3. Raw meat / fish (our CommonEvents feature restores +1 blood)
        if (stack.is(Items.BEEF)
            || stack.is(Items.PORKCHOP)
            || stack.is(Items.CHICKEN)
            || stack.is(Items.MUTTON)
            || stack.is(Items.RABBIT)
            || stack.is(Items.COD)
            || stack.is(Items.SALMON)
            || stack.is(Items.TROPICAL_FISH)) {
            return 1;
        }

        return 0;
    }

    public record BloodTooltipData(int blood) implements TooltipComponent {}

    public static final class BloodTooltipClient implements ClientTooltipComponent {
        private final int blood;

        public BloodTooltipClient(BloodTooltipData data) {
            this.blood = data.blood();
        }

        @Override
        public int getHeight() {
            return 11;
        }

        @Override
        public int getWidth(Font font) {
            int drops = (this.blood + 1) / 2;
            return Math.max(drops, 1) * 9;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            int fullDrops = this.blood / 2;
            boolean hasHalf = (this.blood % 2) == 1;
            int totalDrops = fullDrops + (hasHalf ? 1 : 0);
            for (int i = 0; i < totalDrops; i++) {
                int dx = x + i * 9;
                graphics.blitSprite(BLOOD_BG, dx, y, 9, 9);
                if (i < fullDrops) {
                    graphics.blitSprite(BLOOD_FULL, dx, y, 9, 9);
                } else {
                    graphics.blitSprite(BLOOD_HALF, dx, y, 9, 9);
                }
            }
        }
    }

    @EventBusSubscriber(modid = VampirismAdditions.MOD_ID, value = Dist.CLIENT)
    public static final class GameEvents {
        @SubscribeEvent
        public static void onGatherTooltipComponents(RenderTooltipEvent.GatherComponents event) {
            if (!ModList.get().isLoaded("appleskin")) return;
            Player player = Minecraft.getInstance().player;
            if (player == null || !Helper.isVampire(player)) return;
            int blood = getBloodValue(event.getItemStack(), player);
            if (blood > 0) {
                event.getTooltipElements().add(Either.right(new BloodTooltipData(blood)));
            }
        }
    }

    @EventBusSubscriber(modid = VampirismAdditions.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void onRegisterTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
            event.register(BloodTooltipData.class, BloodTooltipClient::new);
        }
    }
}
