package com.never_albert.vampirismadditions.event;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.item.FabricFilterItem;
import com.never_albert.vampirismadditions.registry.ModEffects;
import com.never_albert.vampirismadditions.registry.ModItems;
import com.never_albert.vampirismadditions.registry.ModMapDecorations;
import com.never_albert.vampirismadditions.registry.ModSkills;
import com.never_albert.vampirismadditions.util.IBloodGrinderFilter;
import de.teamlapen.vampirism.blockentity.BloodGrinderBlockEntity;
import de.teamlapen.vampirism.core.ModBlocks;
import de.teamlapen.vampirism.core.ModTags;
import de.teamlapen.vampirism.core.ModVillage;
import de.teamlapen.vampirism.entity.CrossbowArrowEntity;
import de.teamlapen.vampirism.entity.player.hunter.HunterPlayer;
import de.teamlapen.vampirism.items.BloodBottleItem;
import de.teamlapen.vampirism.items.HunterAxeItem;
import de.teamlapen.vampirism.items.StakeItem;
import de.teamlapen.vampirism.items.crossbow.VampirismCrossbowItem;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Handles Vampirism 2.0 (dev) backport events on NeoForge 1.21.1:
 * - Hunter skills: Axe/Stake bleeding, Armor-Bound Swiftness & Highvault
 * - Fabric Filter installation/extraction on Blood Grinder
 * - Explorer Maps (Crypt, Vampire Forest, Ancient Remains) & Updated Villager/Wanderer Trades
 * - Crossbow vampire kill stat (precision_1..3 tasks)
 * - 13 new advancements triggers (brochette, crazed_gunman, reopening_old_wounds, plague_inc, texas_massacre, etc.)
 */
@EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class DevBackportEvents {
    private static final TagKey<Structure> TAG_ON_CRYPT_MAPS =
        TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "on_crypt_maps"));

    private static final TagKey<Item> TAG_HUNTER_COAT =
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("vampirism", "armors/hunter_coat"));
    private static final TagKey<Item> TAG_ARMOR_OF_SWIFTNESS =
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("vampirism", "armors/armor_of_swiftness"));

    private static final Map<UUID, Set<EntityType<?>>> ARROW_UNIQUE_KILLS = new HashMap<>();

    public static void grantAdvancement(ServerPlayer player, String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, path);
        AdvancementHolder holder = player.server.getAdvancements().get(id);
        if (holder == null) return;
        var progress = player.getAdvancements().getOrStartProgress(holder);
        if (progress.isDone()) return;
        for (String criterion : progress.getRemainingCriteria()) {
            player.getAdvancements().award(holder, criterion);
        }
    }

    // ==================== Hunter Axe & Stake Bleeding Skills ====================

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0.0F) return;
        if (!(event.getSource().getDirectEntity() instanceof Player attacker)) return;
        if (attacker.level().isClientSide()) return;

        LivingEntity victim = event.getEntity();
        ItemStack held = attacker.getMainHandItem();
        if (held.isEmpty()) return;

        Item item = held.getItem();
        if (item instanceof HunterAxeItem) {
            boolean unlocked = HunterPlayer.getOpt(attacker)
                .map(hp -> hp.getSkillHandler().isSkillEnabled(ModSkills.HOW_TO_ACTUALLY_USE_AXE.get()))
                .orElse(false);
            if (unlocked) {
                victim.addEffect(new MobEffectInstance(ModEffects.BLEEDING, 20, 0, false, false, true));
            }
        } else if (item instanceof StakeItem) {
            boolean unlocked = HunterPlayer.getOpt(attacker)
                .map(hp -> hp.getSkillHandler().isSkillEnabled(ModSkills.HOW_TO_ACTUALLY_USE_STAKE.get()))
                .orElse(false);
            if (unlocked) {
                victim.addEffect(new MobEffectInstance(ModEffects.BLEEDING, 40, 0, false, false, true));
            }
        }
    }

    // ==================== Armor-Bound Swiftness & Highvault + Map Discovery ====================

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if ((player.tickCount % 20) == 8) {
            tickHunterArmorSkills(player);
        }
        if ((player.tickCount % 40) == 17) {
            checkAncientRemainsMap(player);
        }
    }

    private static void tickHunterArmorSkills(ServerPlayer player) {
        HunterPlayer.getOpt(player).ifPresent(hp -> {
            if (hp.getLevel() <= 0) return;
            boolean fullHunterCoat = isWearingFullTag(player, TAG_HUNTER_COAT);
            boolean fullSwiftness = isWearingFullTag(player, TAG_ARMOR_OF_SWIFTNESS);
            if (!fullHunterCoat && !fullSwiftness) return;

            if (hp.getSkillHandler().isSkillEnabled(ModSkills.ARMOR_BOUND_SWIFTNESS.get())) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 0, false, false, true));
            }
            if (hp.getSkillHandler().isSkillEnabled(ModSkills.ARMOR_BOUND_HIGHVAULT.get())) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 45, 0, false, false, true));
            }
        });
    }

    private static boolean isWearingFullTag(Player player, TagKey<Item> tag) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!player.getItemBySlot(slot).is(tag)) return false;
        }
        return true;
    }

    private static void checkAncientRemainsMap(ServerPlayer player) {
        String wantedKey = "filled_map.vampirism_additions.ancient_remains";
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(Items.FILLED_MAP)) {
                Component name = s.get(DataComponents.ITEM_NAME);
                if (name == null) name = s.get(DataComponents.CUSTOM_NAME);
                if (name != null && name.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                    && wantedKey.equals(tc.getKey())) {
                    grantAdvancement(player, "main/reopening_old_wounds");
                    return;
                }
            }
        }
    }

    // ==================== Blood Grinder Fabric Filter Interaction ====================

    @SubscribeEvent
    public static void onRightClickBloodContainer(PlayerInteractEvent.RightClickBlock event) {
        if (event.getItemStack().getItem() instanceof com.never_albert.vampirismadditions.item.FilledBloodSyringeItem syringe
            && event.getLevel().getBlockState(event.getPos()).is(ModBlocks.BLOOD_CONTAINER.get())) {
            net.minecraft.world.phys.BlockHitResult hit = event.getHitVec();
            if (hit != null) {
                InteractionResult res = syringe.useOn(new net.minecraft.world.item.context.UseOnContext(event.getEntity(), event.getHand(), hit));
                if (res.consumesAction()) {
                    event.setCancellationResult(res);
                    event.setCanceled(true);
                    return;
                }
            }
        }

        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        net.minecraft.world.level.block.entity.BlockEntity be = event.getLevel().getBlockEntity(event.getPos());
        if (!(be instanceof IBloodGrinderFilter holder)) return;

        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        ItemStack existing = holder.vampirismAdditions$getFilter();

        if (held.getItem() instanceof FabricFilterItem) {
            if (!event.getLevel().isClientSide()) {
                ItemStack toInsert = held.copyWithCount(1);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                if (!existing.isEmpty()) {
                    if (!player.getInventory().add(existing)) {
                        player.drop(existing, false);
                    }
                }
                holder.vampirismAdditions$setFilter(toInsert);
                event.getLevel().playSound(null, event.getPos(), SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.85F, 1.1F);
                int mbLeft = Math.max(0, toInsert.getMaxDamage() - toInsert.getDamageValue());
                player.displayClientMessage(Component.translatable("message.vampirism_additions.fabric_filter.installed", mbLeft)
                    .withStyle(ChatFormatting.GREEN), true);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
            event.setCanceled(true);
        } else if (held.isEmpty() && !existing.isEmpty()
            && (player.isShiftKeyDown() || be instanceof de.teamlapen.vampirism.blockentity.SieveBlockEntity)) {
            if (!event.getLevel().isClientSide()) {
                holder.vampirismAdditions$setFilter(ItemStack.EMPTY);
                if (!player.getAbilities().instabuild && !player.getInventory().add(existing)) {
                    player.drop(existing, false);
                }
                event.getLevel().playSound(null, event.getPos(), SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.85F, 1.0F);
                player.displayClientMessage(Component.translatable("message.vampirism_additions.fabric_filter.removed")
                    .withStyle(ChatFormatting.YELLOW), true);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
            event.setCanceled(true);
        }
    }

    // ==================== Crossbow Kill Stat & Hunter Advancements ====================

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;

        Entity direct = event.getSource().getDirectEntity();
        boolean isHunterCrossbowShot = false;
        if (direct instanceof CrossbowArrowEntity) {
            isHunterCrossbowShot = true;
        } else if (direct instanceof AbstractArrow arrow) {
            ItemStack weapon = arrow.getWeaponItem();
            if (weapon != null && weapon.getItem() instanceof VampirismCrossbowItem) {
                isHunterCrossbowShot = true;
            }
        }

        if (isHunterCrossbowShot) {
            if (Helper.isVampire(event.getEntity())) {
                killer.awardStat(ModMapDecorations.VAMPIRE_KILLED_WITH_CROSSBOW_ID);
            }

            if (Helper.isHunter(killer)) {
                double dx = killer.getX() - event.getEntity().getX();
                double dz = killer.getZ() - event.getEntity().getZ();
                if (dx * dx + dz * dz >= 128.0D * 128.0D) {
                    grantAdvancement(killer, "hunter/crazed_gunman");
                }

                if (direct != null) {
                    Set<EntityType<?>> types = ARROW_UNIQUE_KILLS.computeIfAbsent(direct.getUUID(), k -> new HashSet<>());
                    types.add(event.getEntity().getType());
                    if (types.size() >= 7) {
                        grantAdvancement(killer, "hunter/brochette");
                    }
                    if (ARROW_UNIQUE_KILLS.size() > 256) {
                        ARROW_UNIQUE_KILLS.clear();
                    }
                }
            }
        }
    }

    // ==================== Vampire Advancements (Plague Inc, Texas 1973) ====================

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (event.getEffectInstance().getEffect().value() != de.teamlapen.vampirism.core.ModEffects.SANGUINARE.get()) return;
        if (entity instanceof Player) return;
        for (ServerPlayer sp : ((ServerLevel) entity.level()).players()) {
            if (Helper.isVampire(sp) && sp.distanceToSqr(entity) <= 36.0D) {
                grantAdvancement(sp, "vampire/plague_inc");
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onFinishUsingFood(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!Helper.isVampire(player)) return;
        ItemStack stack = event.getItem();
        if (stack.is(de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get())
            || stack.is(de.teamlapen.vampirism.core.ModItems.WEAK_HUMAN_HEART.get())
            || stack.is(ModItems.BLOOD_BURGER.get())
            || stack.is(ModItems.GOLDEN_HEART.get())
            || stack.is(ModItems.ENCHANTED_GOLDEN_HEART.get())) {
            grantAdvancement(player, "vampire/texas_massacre");
        }
    }

    // ==================== Updated Villager Trades & Explorer Maps ====================

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        VillagerProfession prof = event.getType();

        if (prof == VillagerProfession.FARMER) {
            event.getTrades().get(1).add((entity, rand) ->
                Helper.isVampire(entity) ? null :
                    new MerchantOffer(new ItemCost(ModBlocks.GARLIC.get(), 22), new ItemStack(Items.EMERALD), 16, 2, 0.05F));
        } else if (prof == VillagerProfession.BUTCHER) {
            event.getTrades().get(3).add((entity, rand) ->
                !Helper.isVampire(entity) ? null :
                    new MerchantOffer(new ItemCost(de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get(), 6), new ItemStack(Items.EMERALD), 16, 20, 0.05F));
        } else if (prof == VillagerProfession.MASON) {
            event.getTrades().get(2).add((entity, rand) ->
                !Helper.isVampire(entity) ? null :
                    new MerchantOffer(new ItemCost(ModBlocks.DARK_STONE.get(), 16), new ItemStack(Items.EMERALD), 16, 10, 0.05F));
            event.getTrades().get(2).add((entity, rand) ->
                !Helper.isVampire(entity) ? null :
                    new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(ModBlocks.CHISELED_DARK_STONE_BRICKS.get(), 4), 16, 5, 0.05F));
        } else if (prof == ModVillage.PRIEST.get()) {
            event.getTrades().get(1).add((e, r) -> new MerchantOffer(new ItemCost(de.teamlapen.vampirism.core.ModItems.PURE_SALT.get(), 25), new ItemStack(Items.EMERALD), 12, 2, 0.05F));
            event.getTrades().get(1).add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.CANDLE, 4), 12, 1, 0.05F));
            event.getTrades().get(2).add((e, r) -> new MerchantOffer(new ItemCost(Items.HONEYCOMB, 12), new ItemStack(Items.EMERALD), 12, 10, 0.05F));
            event.getTrades().get(3).add((e, r) -> new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 3), new ItemStack(Items.EMERALD), 12, 20, 0.05F));
            event.getTrades().get(5).add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 2), new ItemStack(ModBlocks.CANDELABRA.get(), 1), 12, 30, 0.05F));
        } else if (prof == ModVillage.HUNTER_EXPERT.get()) {
            event.getTrades().get(1).add(vampireForestMapListing(7, 12, 2));
            event.getTrades().get(1).add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(de.teamlapen.vampirism.core.ModItems.GARLIC_BREAD.get(), 4), 12, 1, 0.05F));
            event.getTrades().get(2).add((e, r) -> new MerchantOffer(new ItemCost(de.teamlapen.vampirism.core.ModItems.VAMPIRE_FANG.get(), 9), new ItemStack(Items.EMERALD), 16, 10, 0.05F));
            event.getTrades().get(2).add((e, r) -> {
                Item bolt = switch (r.nextInt(4)) {
                    case 0 -> ModItems.QUARREL_BLEEDING.get();
                    case 1 -> ModItems.QUARREL_GARLIC.get();
                    case 2 -> de.teamlapen.vampirism.core.ModItems.CROSSBOW_ARROW_SPITFIRE.get();
                    default -> de.teamlapen.vampirism.core.ModItems.CROSSBOW_ARROW_NORMAL.get();
                };
                return new MerchantOffer(new ItemCost(de.teamlapen.vampirism.core.ModItems.SOUL_ORB_VAMPIRE.get(), 15 + r.nextInt(16)), new ItemStack(bolt, 8 + r.nextInt(9)), 12, 5, 0.05F);
            });
            event.getTrades().get(3).add((e, r) -> new MerchantOffer(new ItemCost(de.teamlapen.vampirism.core.ModItems.VAMPIRE_BLOOD_BOTTLE.get(), 5), new ItemStack(Items.EMERALD), 16, 20, 0.05F));
        } else if (prof == ModVillage.VAMPIRE_EXPERT.get()) {
            event.getTrades().get(1).add(vampireForestMapListing(7, 8, 2));
            event.getTrades().get(1).add((e, r) -> new MerchantOffer(
                new ItemCost(de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get(), 1),
                BloodBottleItem.getStackWithDamage(BloodBottleItem.AMOUNT).copyWithCount(5), 8, 2, 0.05F));
            event.getTrades().get(1).add((e, r) -> new MerchantOffer(new ItemCost(ModBlocks.VAMPIRE_ORCHID.get(), 9), new ItemStack(Items.EMERALD), 8, 2, 0.05F));
            event.getTrades().get(2).add((e, r) -> {
                DyeColor[] colors = DyeColor.values();
                Item cloak = ModItems.COLORED_VAMPIRE_CLOAKS.get(colors[r.nextInt(colors.length)]).get();
                return new MerchantOffer(new ItemCost(de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get(), 5 + r.nextInt(16)), new ItemStack(cloak), 4, 5, 0.05F);
            });
            event.getTrades().get(2).add((e, r) -> new MerchantOffer(
                new ItemCost(de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get(), 25 + r.nextInt(6)),
                new ItemStack(ModItems.BLOOD_INFUSED_IRON_INGOT.get(), 1 + r.nextInt(3)), 8, 5, 0.05F));
            event.getTrades().get(3).add((e, r) -> new MerchantOffer(
                new ItemCost(de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get(), 42 + r.nextInt(23)),
                new ItemStack(r.nextBoolean() ? ModItems.DIAMOND_HEART_SEEKER.get() : ModItems.DIAMOND_HEART_STRIKER.get()), 3, 10, 0.05F));
            event.getTrades().get(4).add(cryptMapListing(14, 12, 15));
        }
    }

    @SubscribeEvent
    public static void onWandererTrades(WandererTradesEvent event) {
        List<VillagerTrades.ItemListing> generic = event.getGenericTrades();
        List<VillagerTrades.ItemListing> rare = event.getRareTrades();

        generic.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 4), new ItemStack(ModBlocks.VAMPIRE_ORCHID.get(), 1), 4, 5, 0.05F));
        generic.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 2), new ItemStack(ModBlocks.CURSED_ROOTS.get(), 1), 4, 5, 0.05F));
        generic.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(ModBlocks.GARLIC.get(), 1), 12, 5, 0.05F));
        generic.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 8), new ItemStack(ModBlocks.DARK_SPRUCE_SAPLING.get(), 1), 6, 5, 0.05F));
        generic.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 8), new ItemStack(ModBlocks.CURSED_SPRUCE_SAPLING.get(), 1), 6, 5, 0.05F));
        generic.add((e, r) -> new MerchantOffer(new ItemCost(Items.EMERALD, 4), new ItemStack(ModBlocks.CURSED_EARTH.get(), 4), 4, 5, 0.05F));
        rare.add(cryptMapListing(16, 1, 5));
    }

    private static VillagerTrades.ItemListing cryptMapListing(int emeralds, int maxUses, int xp) {
        return (Entity trader, RandomSource rand) -> {
            if (!(trader.level() instanceof ServerLevel serverLevel)) return null;
            BlockPos found = serverLevel.findNearestMapStructure(TAG_ON_CRYPT_MAPS, trader.blockPosition(), 100, true);
            if (found == null) return null;
            ItemStack map = createExplorerMap(serverLevel, found, ModMapDecorations.CRYPT, "filled_map.vampirism_additions.crypt");
            return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.of(new ItemCost(Items.COMPASS, 1)), map, maxUses, xp, 0.05F);
        };
    }

    private static VillagerTrades.ItemListing vampireForestMapListing(int emeralds, int maxUses, int xp) {
        return (Entity trader, RandomSource rand) -> {
            if (!(trader.level() instanceof ServerLevel serverLevel)) return null;
            var pair = serverLevel.findClosestBiome3d(holder -> holder.is(ModTags.Biomes.IS_VAMPIRE_BIOME), trader.blockPosition(), 3200, 32, 64);
            if (pair == null) return null;
            BlockPos found = pair.getFirst();
            ItemStack map = createExplorerMap(serverLevel, found, ModMapDecorations.CRYPT, "filled_map.vampirism_additions.vampire_forest");
            return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.of(new ItemCost(Items.COMPASS, 1)), map, maxUses, xp, 0.05F);
        };
    }

    private static ItemStack createExplorerMap(ServerLevel level, BlockPos target, Holder<MapDecorationType> decoration, String nameKey) {
        ItemStack map = MapItem.create(level, target.getX(), target.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, target, "+", decoration);
        map.set(DataComponents.ITEM_NAME, Component.translatable(nameKey));
        return map;
    }
}
