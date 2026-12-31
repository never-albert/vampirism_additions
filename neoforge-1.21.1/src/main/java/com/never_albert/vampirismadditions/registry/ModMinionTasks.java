package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.minion.IMinionEntity;
import de.teamlapen.vampirism.api.entity.minion.IMinionTask;
import de.teamlapen.vampirism.api.entity.player.ILordPlayer;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import de.teamlapen.vampirism.entity.minion.HunterMinionEntity;
import de.teamlapen.vampirism.entity.minion.VampireMinionEntity;
import de.teamlapen.vampirism.entity.minion.management.DefaultMinionTask;
import de.teamlapen.vampirism.entity.minion.management.MinionData;
import de.teamlapen.vampirism.entity.minion.management.MinionInventory;
import de.teamlapen.vampirism.entity.player.hunter.skills.HunterSkills;
import de.teamlapen.vampirism.entity.player.vampire.skills.VampireSkills;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * 1:1 backport of Vampirism 2.0 specialized minion collection tasks (NeoForge 1.21.1):
 * collect_wood (axe), collect_ores (pickaxe), collect_fish (fishing rod + Luck of the Sea),
 * collect_plants (shovel), collect_mob_loot (sword).
 */
public class ModMinionTasks {
    public static final DeferredRegister<IMinionTask<?, ?>> MINION_TASKS =
        DeferredRegister.create(VampirismRegistries.Keys.MINION_TASK, VampirismAdditions.MOD_ID);

    public static final DeferredHolder<IMinionTask<?, ?>, SpecializedCollectTask> COLLECT_WOOD =
        MINION_TASKS.register("collect_wood", () -> new SpecializedCollectTask(Kind.WOOD));

    public static final DeferredHolder<IMinionTask<?, ?>, SpecializedCollectTask> COLLECT_ORES =
        MINION_TASKS.register("collect_ores", () -> new SpecializedCollectTask(Kind.ORES));

    public static final DeferredHolder<IMinionTask<?, ?>, SpecializedCollectTask> COLLECT_FISH =
        MINION_TASKS.register("collect_fish", () -> new SpecializedCollectTask(Kind.FISH));

    public static final DeferredHolder<IMinionTask<?, ?>, SpecializedCollectTask> COLLECT_PLANTS =
        MINION_TASKS.register("collect_plants", () -> new SpecializedCollectTask(Kind.PLANTS));

    public static final DeferredHolder<IMinionTask<?, ?>, SpecializedCollectTask> COLLECT_MOB_LOOT =
        MINION_TASKS.register("collect_mob_loot", () -> new SpecializedCollectTask(Kind.MOB_LOOT));

    public static void register(IEventBus modEventBus) {
        MINION_TASKS.register(modEventBus);
    }

    public enum Kind {
        WOOD, ORES, FISH, PLANTS, MOB_LOOT
    }

    private record Entry(Item item, int min, int max, int weight) {}

    public static class SpecializedCollectTask extends DefaultMinionTask<SpecializedCollectTask.Desc, MinionData> {
        private final Kind kind;
        private final RandomSource rng = RandomSource.create();

        public SpecializedCollectTask(Kind kind) {
            super();
            this.kind = kind;
        }

        @Override
        public boolean isAvailable(@NotNull IPlayableFaction<?> faction, @Nullable ILordPlayer player) {
            if (player == null) return false;
            return FactionPlayerHandler.getOpt(player.getPlayer())
                .flatMap(FactionPlayerHandler::getCurrentFactionPlayer)
                .map(fp -> fp.getSkillHandler().isSkillEnabled(VampireSkills.MINION_COLLECT.get())
                    || fp.getSkillHandler().isSkillEnabled(HunterSkills.MINION_COLLECT.get()))
                .orElse(false);
        }

        private int computeCooldown(MinionData data) {
            int level = 0;
            if (data instanceof VampireMinionEntity.VampireMinionData vd) {
                level = vd.getInventoryLevel();
            } else if (data instanceof HunterMinionEntity.HunterMinionData hd) {
                level = hd.getResourceEfficiencyLevel();
            }
            return Math.max(400, 1200 - level * 200);
        }

        @Override
        public @NotNull Desc activateTask(@Nullable Player lord, @Nullable IMinionEntity minion, @NotNull MinionData data) {
            super.activateTask(lord, minion, data);
            return new Desc(this, computeCooldown(data), lord != null ? lord.getUUID() : null);
        }

        @Override
        public void deactivateTask(@NotNull Desc desc) {
        }

        @Override
        public @NotNull Desc readFromNBT(@NotNull HolderLookup.Provider lookup, @NotNull CompoundTag nbt) {
            int cd = nbt.getInt("cooldown");
            UUID id = nbt.hasUUID("lordid") ? nbt.getUUID("lordid") : null;
            return new Desc(this, cd, id);
        }

        @Override
        public void tickBackground(@NotNull Desc desc, @NotNull MinionData data) {
            if (--desc.coolDown <= 0) {
                desc.coolDown = computeCooldown(data);
                int tier = detectToolTier(data.getInventory(), this.kind);
                grantRolls(data.getInventory(), this.kind, tier, this.rng);
            }
        }

        private static int detectToolTier(MinionInventory inv, Kind kind) {
            int best = 0; // 0=no tool, 1=base(wood/stone/gold), 2=tier1(iron), 3=tier2(diamond/netherite)
            for (ItemStack stack : inv.getInventoryHands()) {
                best = Math.max(best, evaluateStack(stack, kind));
            }
            for (int i = 0; i < inv.getAvailableSize(); i++) {
                best = Math.max(best, evaluateStack(inv.getItem(i), kind));
            }
            return best;
        }

        private static int evaluateStack(ItemStack stack, Kind kind) {
            if (stack.isEmpty()) return 0;
            Item item = stack.getItem();
            switch (kind) {
                case WOOD:
                    if (item instanceof AxeItem) return tierRank(item);
                    break;
                case ORES:
                    if (item instanceof PickaxeItem) return tierRank(item);
                    break;
                case PLANTS:
                    if (item instanceof ShovelItem) return tierRank(item);
                    break;
                case MOB_LOOT:
                    if (item instanceof SwordItem) return tierRank(item);
                    break;
                case FISH:
                    if (item instanceof FishingRodItem) {
                        int lots = getLuckOfTheSeaLevel(stack);
                        if (lots >= 3) return 3;
                        if (lots >= 1) return 2;
                        return 1;
                    }
                    break;
            }
            return 0;
        }

        private static int getLuckOfTheSeaLevel(ItemStack stack) {
            var enchants = stack.getTagEnchantments();
            for (var entry : enchants.entrySet()) {
                if (entry.getKey().is(Enchantments.LUCK_OF_THE_SEA)) {
                    return entry.getIntValue();
                }
            }
            return 0;
        }

        private static int tierRank(Item item) {
            if (item instanceof TieredItem ti) {
                Tier t = ti.getTier();
                if (t == Tiers.NETHERITE || t == Tiers.DIAMOND || t.getAttackDamageBonus() >= 3.0F) return 3;
                if (t == Tiers.IRON || t.getAttackDamageBonus() >= 2.0F) return 2;
            }
            return 1;
        }

        private static void grantRolls(MinionInventory inv, Kind kind, int tier, RandomSource rng) {
            switch (kind) {
                case WOOD -> {
                    rollInto(inv, rng, WOOD_BASE);
                    if (tier >= 1) rollInto(inv, rng, WOOD_T0);
                    if (tier >= 2) rollInto(inv, rng, WOOD_T1);
                    if (tier >= 3) rollInto(inv, rng, WOOD_T2);
                }
                case ORES -> {
                    rollInto(inv, rng, ORES_BASE);
                    if (tier >= 1) rollInto(inv, rng, ORES_T0);
                    if (tier >= 2) rollInto(inv, rng, ORES_T1);
                    if (tier >= 3) rollInto(inv, rng, ORES_T2);
                }
                case FISH -> {
                    rollInto(inv, rng, FISH_BASE);
                    if (tier >= 1) rollInto(inv, rng, FISH_T0);
                    if (tier >= 2) rollInto(inv, rng, FISH_T1);
                    if (tier >= 3) rollInto(inv, rng, FISH_T2);
                }
                case PLANTS -> {
                    rollInto(inv, rng, PLANTS_BASE);
                    if (tier >= 1) rollInto(inv, rng, PLANTS_T0);
                    if (tier >= 2) rollInto(inv, rng, PLANTS_T1);
                    if (tier >= 3) rollInto(inv, rng, PLANTS_T2);
                }
                case MOB_LOOT -> {
                    rollInto(inv, rng, MOB_BASE);
                    if (tier >= 1) rollInto(inv, rng, MOB_T0);
                    if (tier >= 2) rollInto(inv, rng, MOB_T1);
                    if (tier >= 3) rollInto(inv, rng, MOB_T2);
                }
            }
        }

        private static void rollInto(MinionInventory inv, RandomSource rng, List<Entry> pool) {
            int totalWeight = 0;
            for (Entry e : pool) totalWeight += e.weight;
            int pick = rng.nextInt(totalWeight);
            for (Entry e : pool) {
                pick -= e.weight;
                if (pick < 0) {
                    int count = e.min == e.max ? e.min : (e.min + rng.nextInt(e.max - e.min + 1));
                    inv.addItemStack(new ItemStack(e.item, count));
                    return;
                }
            }
        }

        public static class Desc implements IMinionTask.IMinionTaskDesc<MinionData> {
            private final SpecializedCollectTask task;
            private final @Nullable UUID lordId;
            private int coolDown;

            public Desc(SpecializedCollectTask task, int coolDown, @Nullable UUID lordId) {
                this.task = task;
                this.coolDown = coolDown;
                this.lordId = lordId;
            }

            @Override
            public @NotNull IMinionTask<?, MinionData> getTask() {
                return this.task;
            }

            @Override
            public void writeToNBT(@NotNull CompoundTag nbt) {
                nbt.putInt("cooldown", this.coolDown);
                if (this.lordId != null) {
                    nbt.putUUID("lordid", this.lordId);
                }
            }
        }
    }

    private static final List<Entry> WOOD_BASE = List.of(
        new Entry(Items.STICK, 4, 10, 30),
        new Entry(Items.OAK_SAPLING, 1, 3, 15),
        new Entry(Items.SPRUCE_SAPLING, 1, 3, 10),
        new Entry(Items.BIRCH_SAPLING, 1, 3, 10),
        new Entry(Items.APPLE, 1, 2, 5)
    );
    private static final List<Entry> WOOD_T0 = List.of(
        new Entry(Items.OAK_LOG, 4, 8, 30),
        new Entry(Items.SPRUCE_LOG, 4, 8, 20),
        new Entry(Items.BIRCH_LOG, 4, 8, 20),
        new Entry(Items.JUNGLE_LOG, 2, 6, 10),
        new Entry(Items.ACACIA_LOG, 2, 6, 10),
        new Entry(Items.DARK_OAK_LOG, 2, 6, 10)
    );
    private static final List<Entry> WOOD_T1 = List.of(
        new Entry(Items.OAK_LOG, 8, 16, 20),
        new Entry(Items.CHERRY_LOG, 4, 8, 15),
        new Entry(Items.MANGROVE_LOG, 4, 8, 15)
    );
    private static final List<Entry> WOOD_T2 = List.of(
        new Entry(Items.CRIMSON_STEM, 4, 10, 10),
        new Entry(Items.WARPED_STEM, 4, 10, 10),
        new Entry(Items.BAMBOO_BLOCK, 4, 8, 5)
    );

    private static final List<Entry> ORES_BASE = List.of(
        new Entry(Items.COBBLESTONE, 8, 16, 30),
        new Entry(Items.FLINT, 1, 4, 15),
        new Entry(Items.IRON_NUGGET, 4, 12, 15),
        new Entry(Items.GOLD_NUGGET, 2, 8, 10),
        new Entry(Items.COAL, 1, 3, 15)
    );
    private static final List<Entry> ORES_T0 = List.of(
        new Entry(Items.COAL, 3, 8, 30),
        new Entry(Items.RAW_COPPER, 2, 6, 25),
        new Entry(Items.RAW_IRON, 1, 4, 20),
        new Entry(Items.QUARTZ, 2, 6, 10)
    );
    private static final List<Entry> ORES_T1 = List.of(
        new Entry(Items.RAW_IRON, 2, 6, 30),
        new Entry(Items.RAW_GOLD, 1, 4, 20),
        new Entry(Items.REDSTONE, 4, 10, 20),
        new Entry(Items.LAPIS_LAZULI, 4, 10, 15),
        new Entry(Items.AMETHYST_SHARD, 2, 6, 10)
    );
    private static final List<Entry> ORES_T2 = List.of(
        new Entry(Items.DIAMOND, 1, 2, 30),
        new Entry(Items.EMERALD, 1, 3, 30),
        new Entry(Items.OBSIDIAN, 2, 4, 20),
        new Entry(Items.NETHERITE_SCRAP, 1, 1, 5)
    );

    private static final List<Entry> FISH_BASE = List.of(
        new Entry(Items.KELP, 2, 6, 25),
        new Entry(Items.SEAGRASS, 2, 6, 15),
        new Entry(Items.STICK, 1, 3, 10),
        new Entry(Items.BONE, 1, 3, 10)
    );
    private static final List<Entry> FISH_T0 = List.of(
        new Entry(Items.COD, 2, 6, 40),
        new Entry(Items.SALMON, 1, 4, 25),
        new Entry(Items.TROPICAL_FISH, 1, 2, 10),
        new Entry(Items.PUFFERFISH, 1, 2, 10),
        new Entry(Items.INK_SAC, 1, 3, 10)
    );
    private static final List<Entry> FISH_T1 = List.of(
        new Entry(Items.SALMON, 3, 6, 30),
        new Entry(Items.PRISMARINE_SHARD, 2, 6, 20),
        new Entry(Items.PRISMARINE_CRYSTALS, 2, 6, 20),
        new Entry(Items.NAUTILUS_SHELL, 1, 1, 10),
        new Entry(Items.NAME_TAG, 1, 1, 5)
    );
    private static final List<Entry> FISH_T2 = List.of(
        new Entry(Items.NAUTILUS_SHELL, 1, 2, 20),
        new Entry(Items.SADDLE, 1, 1, 10),
        new Entry(Items.TURTLE_SCUTE, 1, 2, 10),
        new Entry(Items.HEART_OF_THE_SEA, 1, 1, 2)
    );

    private static final List<Entry> PLANTS_BASE = List.of(
        new Entry(Items.WHEAT_SEEDS, 2, 8, 30),
        new Entry(Items.SHORT_GRASS, 2, 6, 20),
        new Entry(Items.DANDELION, 1, 3, 10),
        new Entry(Items.POPPY, 1, 3, 10)
    );
    private static final List<Entry> PLANTS_T0 = List.of(
        new Entry(Items.WHEAT, 2, 6, 25),
        new Entry(Items.CARROT, 2, 6, 20),
        new Entry(Items.POTATO, 2, 6, 20),
        new Entry(Items.BEETROOT, 2, 6, 15),
        new Entry(Items.SUGAR_CANE, 2, 6, 15)
    );
    private static final List<Entry> PLANTS_T1 = List.of(
        new Entry(Items.PUMPKIN, 1, 3, 20),
        new Entry(Items.MELON_SLICE, 4, 10, 20),
        new Entry(Items.COCOA_BEANS, 2, 6, 15),
        new Entry(Items.SWEET_BERRIES, 2, 6, 15),
        new Entry(Items.CACTUS, 1, 4, 10)
    );
    private static final List<Entry> PLANTS_T2 = List.of(
        new Entry(Items.GLOW_BERRIES, 2, 6, 20),
        new Entry(Items.NETHER_WART, 2, 6, 20),
        new Entry(Items.CHORUS_FRUIT, 1, 4, 10),
        new Entry(Items.GOLDEN_CARROT, 1, 2, 5)
    );

    private static final List<Entry> MOB_BASE = List.of(
        new Entry(Items.ROTTEN_FLESH, 2, 6, 30),
        new Entry(Items.BONE, 1, 4, 20),
        new Entry(Items.FEATHER, 1, 4, 15),
        new Entry(Items.LEATHER, 1, 2, 10)
    );
    private static final List<Entry> MOB_T0 = List.of(
        new Entry(Items.STRING, 2, 6, 25),
        new Entry(Items.ARROW, 4, 10, 20),
        new Entry(Items.SPIDER_EYE, 1, 3, 15),
        new Entry(Items.GUNPOWDER, 1, 4, 15),
        new Entry(Items.BEEF, 1, 4, 15)
    );
    private static final List<Entry> MOB_T1 = List.of(
        new Entry(Items.ENDER_PEARL, 1, 2, 20),
        new Entry(Items.SLIME_BALL, 2, 6, 20),
        new Entry(Items.BLAZE_ROD, 1, 3, 15),
        new Entry(Items.PHANTOM_MEMBRANE, 1, 2, 10)
    );
    private static final List<Entry> MOB_T2 = List.of(
        new Entry(Items.GHAST_TEAR, 1, 2, 20)
    );
}
