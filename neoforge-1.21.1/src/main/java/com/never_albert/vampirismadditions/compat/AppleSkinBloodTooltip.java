package com.never_albert.vampirismadditions.compat;

import com.mojang.datafixers.util.Either;
import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.items.IFactionExclusiveItem;
import de.teamlapen.vampirism.items.VampirismItemBloodFoodItem;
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
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

import java.lang.reflect.Constructor;

/**
 * AppleSkin + Vampires Delight + Werewolves blood drop tooltip integration (NeoForge 1.21.1).
 * - Shows blood drop icons for ALL players on blood-restoring foods:
 *   Vampirism blood foods (Human Heart, Blood Burger, etc.), Vampires Delight (vampiresdelight:vampire_food),
 *   Werewolves Liver (werewolves:liver = 6 blood), and raw meat/fish (1 blood).
 * - On vampire-only foods, removes AppleSkin drumsticks so ONLY blood drops are shown.
 * - On universal foods (usable by humans/werewolves too), ensures AppleSkin drumsticks are shown
 *   alongside blood drops (even when Vampires Delight hides them for vampires).
 */
public final class AppleSkinBloodTooltip {
    private static final ResourceLocation BLOOD_BG = ResourceLocation.fromNamespaceAndPath("vampirism", "blood_bar/background");
    // In our 4-stage blood_bar sprites: quarter = half red drop, half = full red drop (three_quarter/full are purple overflow)
    private static final ResourceLocation BLOOD_HALF = ResourceLocation.fromNamespaceAndPath("vampirism", "blood_bar/quarter");
    private static final ResourceLocation BLOOD_FULL = ResourceLocation.fromNamespaceAndPath("vampirism", "blood_bar/half");
    private static final ResourceLocation VD_VAMPIRE_FOOD_ID = ResourceLocation.fromNamespaceAndPath("vampiresdelight", "vampire_food");
    private static final ResourceLocation WEREWOLVES_LIVER_ID = ResourceLocation.fromNamespaceAndPath("werewolves", "liver");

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

        // 3. Werewolves Liver (werewolves:liver restores 6 blood to vampires)
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (WEREWOLVES_LIVER_ID.equals(itemId)) {
            FoodProperties props = stack.getFoodProperties(player);
            return props != null && props.nutrition() > 0 ? props.nutrition() : 6;
        }

        // 4. Raw meat / fish (CommonEvents restores +1 blood to vampires)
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

    public static boolean isVampireOnlyFood(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof VampirismItemBloodFoodItem) {
            return true;
        }
        if (stack.getItem() instanceof IFactionExclusiveItem exclusive) {
            return exclusive.getExclusiveFaction(stack) == VReference.VAMPIRE_FACTION;
        }
        return false;
    }

    private static TooltipComponent createAppleSkinFoodTooltip(ItemStack stack, FoodProperties props, Player player) {
        try {
            Class<?> cls = Class.forName("squeek.appleskin.client.TooltipOverlayHandler$FoodTooltip");
            Constructor<?> ctor = cls.getDeclaredConstructor(ItemStack.class, FoodProperties.class, FoodProperties.class, Player.class);
            ctor.setAccessible(true);
            Object instance = ctor.newInstance(stack, props, props, player);
            if (instance instanceof TooltipComponent tc) {
                return tc;
            }
        } catch (Throwable ignored) {}
        return null;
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
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onGatherTooltipComponents(RenderTooltipEvent.GatherComponents event) {
            if (!ModList.get().isLoaded("appleskin")) return;
            Player player = Minecraft.getInstance().player;
            if (player == null) return;

            ItemStack stack = event.getItemStack();
            int blood = getBloodValue(stack, player);
            boolean vampireOnly = isVampireOnlyFood(stack);

            if (vampireOnly) {
                // Remove AppleSkin drumsticks on vampire-only food so only blood drops are shown
                event.getTooltipElements().removeIf(el ->
                    el.right().map(c -> c.getClass().getName().startsWith("squeek.appleskin.")).orElse(false)
                );
            } else {
                // On universal food (edible by humans/werewolves too), ensure AppleSkin drumsticks appear
                // even if Vampires Delight canceled them for vampire players
                FoodProperties props = stack.getFoodProperties(player);
                if (props != null && props.nutrition() > 0) {
                    boolean hasAppleSkin = event.getTooltipElements().stream().anyMatch(el ->
                        el.right().map(c -> c.getClass().getName().startsWith("squeek.appleskin.")).orElse(false)
                    );
                    if (!hasAppleSkin) {
                        TooltipComponent appleSkinTip = createAppleSkinFoodTooltip(stack, props, player);
                        if (appleSkinTip != null) {
                            event.getTooltipElements().add(Either.right(appleSkinTip));
                        }
                    }
                }
            }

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
