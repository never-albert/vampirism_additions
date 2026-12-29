package com.never_albert.vampirismadditions.heritage;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.item.HeritageBookItem;
import com.never_albert.vampirismadditions.registry.ModParticles;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Backport of Vampirism 2.0 HeritageLibrary (NeoForge 1.21.1).
 * Researches named Heritage Books placed on a lectern surrounded by bookshelves (power >= 15)
 * over one Minecraft day (24000 ticks), and runs the Run Away ritual.
 */
public final class HeritageLibrary {
    public static final int RESEARCH_DURATION = 24000;
    private static final float REQUIRED_SHELF_POWER = 15.0F;
    private static final int UPDATE_INTERVAL = 10;
    private static final double BOOK_HEIGHT = 1.1D;
    private static final int RUN_AWAY_DURATION = 100;
    private static final ResourceLocation RESEARCHED_ADVANCEMENT =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "vampire/heritage_researched");

    private HeritageLibrary() {}

    public static void awardResearchedAdvancement(ServerPlayer player) {
        AdvancementHolder holder = player.server.getAdvancements().get(RESEARCHED_ADVANCEMENT);
        if (holder != null) {
            player.getAdvancements().award(holder, "researched");
        }
    }

    public static void startRunAway(ServerLevel level, BlockPos pos, ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, RUN_AWAY_DURATION + 40));
        level.playSound(null, pos.getX() + 0.5, pos.getY() + BOOK_HEIGHT, pos.getZ() + 0.5, SoundEvents.AMBIENT_CAVE.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
        LibraryData.get(level).runAways.add(new RunAway(pos.immutable(), player.getUUID()));
    }

    public static void onBookPlaced(LecternBlockEntity lectern) {
        if (lectern.getLevel() instanceof ServerLevel level
            && HeritageBookItem.getTargetName(lectern.getBook()) != null
            && !HeritageBookItem.isResearched(lectern.getBook())) {
            LibraryData.get(level).addResearching(lectern.getBlockPos());
        }
    }

    public static void onBookPlacedBy(LecternBlockEntity lectern, @Nullable Entity entity) {
        ItemStack book = lectern.getBook();
        if (entity instanceof ServerPlayer player
            && HeritageBookItem.getTargetName(book) != null
            && !HeritageBookItem.isResearched(book)) {
            HeritageBookItem.setResearch(book, HeritageBookItem.getResearchProgress(book), Optional.of(player.getUUID()));
            lectern.setChanged();
        }
    }

    public static void onBookRead(ServerLevel level, BlockPos pos) {
        LibraryData data = LibraryData.getIfPresent(level);
        if (data != null) {
            data.removeUnread(pos);
        }
    }

    public static void tick(ServerLevel level) {
        LibraryData data = LibraryData.getIfPresent(level);
        if (data == null || data.isEmpty()) return;

        if (level.getGameTime() % UPDATE_INTERVAL == 0) {
            data.update(level);
        }
        RandomSource random = level.getRandom();
        for (BlockPos pos : data.researching) {
            List<BlockPos> readShelves = data.readShelves.get(pos);
            if (readShelves != null) {
                showProgress(level, pos, readShelves, random);
            }
        }
        for (BlockPos pos : data.unread) {
            if (level.shouldTickBlocksAt(pos)) {
                showUnread(level, pos, random);
            }
        }
        data.runAways.removeIf(ra -> !ra.tick(level, random));
    }

    private static boolean updateResearch(ServerLevel level, BlockPos pos, LibraryData data) {
        data.readShelves.remove(pos);
        if (!level.shouldTickBlocksAt(pos)) return true;
        if (!(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern)) return false;

        ItemStack book = lectern.getBook();
        String subject = HeritageBookItem.getTargetName(book);
        int progress = HeritageBookItem.getResearchProgress(book);
        if (subject == null || progress >= RESEARCH_DURATION) return false;

        List<BlockPos> shelves = findShelves(level, pos);
        if (getShelfPower(level, pos, shelves) < REQUIRED_SHELF_POWER) {
            return true;
        }

        progress = Math.min(progress + UPDATE_INTERVAL, RESEARCH_DURATION);
        HeritageBookItem.setResearch(book, progress, Optional.empty());
        lectern.setChanged();
        if (progress >= RESEARCH_DURATION) {
            completeResearch(level, pos, shelves);
            HeritageBookItem.getResearcher(book)
                .map(level.getServer().getPlayerList()::getPlayer)
                .ifPresent(HeritageLibrary::awardResearchedAdvancement);
            data.unread.add(pos.immutable());
            return false;
        }
        data.readShelves.put(pos, getReadShelves(shelves, progress, pos.asLong() * 31L + subject.hashCode()));
        return true;
    }

    private static boolean isStillUnread(ServerLevel level, BlockPos pos) {
        if (!level.shouldTickBlocksAt(pos)) return true;
        return level.getBlockEntity(pos) instanceof LecternBlockEntity lectern && HeritageBookItem.isResearched(lectern.getBook());
    }

    private static List<BlockPos> findShelves(ServerLevel level, BlockPos pos) {
        return EnchantingTableBlock.BOOKSHELF_OFFSETS.stream()
            .filter(offset -> EnchantingTableBlock.isValidBookShelf(level, pos, offset))
            .toList();
    }

    private static float getShelfPower(ServerLevel level, BlockPos pos, List<BlockPos> shelves) {
        float power = 0.0F;
        for (BlockPos offset : shelves) {
            BlockPos shelf = pos.offset(offset);
            power += level.getBlockState(shelf).getEnchantPowerBonus(level, shelf);
        }
        return power;
    }

    private static List<BlockPos> getReadShelves(List<BlockPos> shelves, int progress, long seed) {
        List<BlockPos> order = new ArrayList<>(shelves);
        Collections.shuffle(order, new Random(seed));
        int read = Math.max(1, Mth.ceil(order.size() * (float) progress / RESEARCH_DURATION));
        return List.copyOf(order.subList(0, Math.min(read, order.size())));
    }

    private static void showProgress(ServerLevel level, BlockPos pos, List<BlockPos> readShelves, RandomSource random) {
        for (BlockPos offset : readShelves) {
            if (random.nextInt(16) == 0) {
                sendGlyph(level, pos, offset, random);
            }
        }
        if (random.nextInt(240) == 0) {
            level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
        }
    }

    private static void completeResearch(ServerLevel level, BlockPos pos, List<BlockPos> shelves) {
        RandomSource random = level.getRandom();
        for (BlockPos offset : shelves) {
            sendGlyph(level, pos, offset, random);
        }
        level.sendParticles(ModParticles.HERITAGE_GLYPH.get(), pos.getX() + 0.5, pos.getY() + BOOK_HEIGHT, pos.getZ() + 0.5, 40, 0.5, 0.5, 0.5, 1.0);
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    private static void sendGlyph(ServerLevel level, BlockPos pos, BlockPos offset, RandomSource random) {
        level.sendParticles(ModParticles.HERITAGE_GLYPH.get(), pos.getX() + 0.5, pos.getY() + BOOK_HEIGHT, pos.getZ() + 0.5, 0,
            offset.getX() + random.nextFloat() - 0.5,
            offset.getY() - random.nextFloat() + (1.0 - BOOK_HEIGHT),
            offset.getZ() + random.nextFloat() - 0.5, 1.0);
    }

    private static void showUnread(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) != 0) return;
        for (int i = 0; i < 3; i++) {
            int flipX = random.nextInt(2) * 2 - 1;
            int flipZ = random.nextInt(2) * 2 - 1;
            double x = pos.getX() + 0.5 + 0.25 * flipX;
            double y = pos.getY() + random.nextFloat();
            double z = pos.getZ() + 0.5 + 0.25 * flipZ;
            double xa = random.nextFloat() * flipX;
            double ya = (random.nextFloat() - 0.5) * 0.125;
            double za = random.nextFloat() * flipZ;
            level.sendParticles(ParticleTypes.PORTAL, x, y, z, 0, xa, ya, za, 1.0);
        }
    }

    private static final class RunAway {
        private final BlockPos pos;
        private final UUID playerId;
        private int age;

        private RunAway(BlockPos pos, UUID playerId) {
            this.pos = pos;
            this.playerId = playerId;
        }

        private boolean tick(ServerLevel level, RandomSource random) {
            double x = this.pos.getX() + 0.5;
            double y = this.pos.getY() + BOOK_HEIGHT;
            double z = this.pos.getZ() + 0.5;
            if (++this.age >= RUN_AWAY_DURATION) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y, z, 60, 0.3, 0.3, 0.3, 0.15);
                level.playSound(null, x, y, z, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0F, 0.8F);
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(this.playerId);
                if (player != null) {
                    player.displayClientMessage(Component.translatable("message.vampirism_additions.heritage_run_away.success"), true);
                }
                return false;
            }
            for (int i = 0; i < 2; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                double dist = 2.0 + random.nextDouble();
                double tx = x + Math.cos(angle) * dist;
                double ty = y + random.nextDouble() * 1.5 - 0.5;
                double tz = z + Math.sin(angle) * dist;
                level.sendParticles(ModParticles.HERITAGE_GLYPH.get(), tx, ty, tz, 0, x - tx, y - ty, z - tz, 1.0);
            }
            if (this.age % 4 == 0) {
                level.sendParticles(ParticleTypes.SOUL, x, y, z, 1, 0.2, 0.1, 0.2, 0.02);
            }
            if (random.nextInt(5) == 0) {
                level.playSound(null, x, y, z, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.2F + random.nextFloat() * 0.4F);
            }
            if (this.age % 30 == 0) {
                level.playSound(null, x, y, z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
            }
            return true;
        }
    }

    private static final class LibraryData extends SavedData {
        private static final String DATA_NAME = "vampirism_additions_heritage_research";
        private final Set<BlockPos> researching = new HashSet<>();
        private final Set<BlockPos> unread = new HashSet<>();
        private final Map<BlockPos, List<BlockPos>> readShelves = new HashMap<>();
        private final List<RunAway> runAways = new ArrayList<>();

        private static LibraryData get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(LibraryData::new, LibraryData::load),
                DATA_NAME
            );
        }

        private static @Nullable LibraryData getIfPresent(ServerLevel level) {
            return level.getDataStorage().get(
                new SavedData.Factory<>(LibraryData::new, LibraryData::load),
                DATA_NAME
            );
        }

        private boolean isEmpty() {
            return this.researching.isEmpty() && this.unread.isEmpty() && this.runAways.isEmpty();
        }

        private void addResearching(BlockPos pos) {
            this.unread.remove(pos);
            this.researching.add(pos.immutable());
            this.setDirty();
        }

        private void removeUnread(BlockPos pos) {
            if (this.unread.remove(pos)) {
                this.setDirty();
            }
        }

        private void update(ServerLevel level) {
            boolean changed = this.researching.removeIf(pos -> !updateResearch(level, pos, this));
            changed |= this.unread.removeIf(pos -> !isStillUnread(level, pos));
            if (changed) this.setDirty();
        }

        @Override
        public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
            ListTag rList = new ListTag();
            for (BlockPos p : this.researching) rList.add(LongTag.valueOf(p.asLong()));
            tag.put("researching", rList);
            ListTag uList = new ListTag();
            for (BlockPos p : this.unread) uList.add(LongTag.valueOf(p.asLong()));
            tag.put("unread", uList);
            return tag;
        }

        private static LibraryData load(CompoundTag tag, HolderLookup.Provider registries) {
            LibraryData d = new LibraryData();
            ListTag rList = tag.getList("researching", Tag.TAG_LONG);
            for (int i = 0; i < rList.size(); i++) d.researching.add(BlockPos.of(((LongTag) rList.get(i)).getAsLong()));
            ListTag uList = tag.getList("unread", Tag.TAG_LONG);
            for (int i = 0; i < uList.size(); i++) d.unread.add(BlockPos.of(((LongTag) uList.get(i)).getAsLong()));
            return d;
        }
    }
}
