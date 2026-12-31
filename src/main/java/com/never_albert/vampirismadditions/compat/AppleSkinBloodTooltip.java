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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Constructor;

/**
 * AppleSkin + Vampires Delight + Werewolves blood drop tooltip integration (Forge 1.20.1).
 */
public final class AppleSkinBloodTooltip {
    private static final ResourceLocation BLOOD_BG =
        ResourceLocation.fromNamespaceAndPath("vampirism", "textures/gui/sprites/blood_bar/background.png");
    private static final ResourceLocation BLOOD_HALF =
        ResourceLocation.fromNamespaceAndPath("vampirism", "textures/gui/sprites/blood_bar/quarter.png");
    private static final ResourceLocation BLOOD_FULL =
        ResourceLocation.fromNamespaceAndPath("vampirism", "textures/gui/sprites/blood_bar/half.png");
    private static final ResourceLocation WEREWOLVES_LIVER_ID =
        ResourceLocation.fromNamespaceAndPath("werewolves", "liver");

    private AppleSkinBloodTooltip() {}

    public static int getBloodValue(ItemStack stack, Player player) {
        if (stack.isEmpty() || player == null) return 0;

        // 1. Vampirism / Vampirism Additions blood food (e.g., Human Heart, Blood Burger)
        if (stack.getItem() instanceof VampirismItemBloodFoodItem bloodFood) {
            FoodProperties props = bloodFood.getFoodProperties(stack, player);
            if (props != null && props.getNutrition() > 0) {
                return props.getNutrition();
            }
        }

        // 2. Vampires Delight vampire food (reflection-safe across 1.20.1 builds)
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (ModList.get().isLoaded("vampiresdelight") && itemId != null && "vampiresdelight".equals(itemId.getNamespace())) {
            try {
                var m = stack.getItem().getClass().getMethod("getVampireFoodProperties", ItemStack.class, net.minecraft.world.entity.LivingEntity.class);
                Object res = m.invoke(stack.getItem(), stack, player);
                if (res instanceof FoodProperties fp && fp.getNutrition() > 0) {
                    return fp.getNutrition();
                }
            } catch (Throwable ignored) {}
            if (isVampireOnlyFood(stack)) {
                FoodProperties fp = stack.getFoodProperties(player);
                if (fp != null && fp.getNutrition() > 0) {
                    return fp.getNutrition();
                }
            }
        }

        // 3. Werewolves Liver (werewolves:liver restores 6 blood to vampires)
        if (WEREWOLVES_LIVER_ID.equals(itemId)) {
            FoodProperties props = stack.getFoodProperties(player);
            return props != null && props.getNutrition() > 0 ? props.getNutrition() : 6;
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
            for (Constructor<?> ctor : cls.getDeclaredConstructors()) {
                Class<?>[] p = ctor.getParameterTypes();
                if (p.length == 4 && p[0] == ItemStack.class && p[1] == FoodProperties.class && p[2] == FoodProperties.class && p[3] == Player.class) {
                    ctor.setAccessible(true);
                    Object instance = ctor.newInstance(stack, props, props, player);
                    if (instance instanceof TooltipComponent tc) return tc;
                }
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
                graphics.blit(BLOOD_BG, dx, y, 0, 0, 9, 9, 9, 9);
                if (i < fullDrops) {
                    graphics.blit(BLOOD_FULL, dx, y, 0, 0, 9, 9, 9, 9);
                } else {
                    graphics.blit(BLOOD_HALF, dx, y, 0, 0, 9, 9, 9, 9);
                }
            }
        }
    }

    @Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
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
                event.getTooltipElements().removeIf(el ->
                    el.right().map(c -> c.getClass().getName().startsWith("squeek.appleskin.")).orElse(false)
                );
            } else {
                FoodProperties props = stack.getFoodProperties(player);
                if (props != null && props.getNutrition() > 0) {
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

    @Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void onRegisterTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
            event.register(BloodTooltipData.class, BloodTooltipClient::new);
        }
    }
}
