package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.event.RetroFeaturesEvents;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.lib.lib.util.ValuedObject;
import de.teamlapen.vampirism.advancements.critereon.VampireActionCriterionTrigger;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.blockentity.AltarInfusionBlockEntity;
import de.teamlapen.vampirism.blocks.AltarPillarBlock;
import de.teamlapen.vampirism.core.ModAdvancements;
import de.teamlapen.vampirism.core.ModBlocks;
import de.teamlapen.vampirism.core.ModEffects;
import de.teamlapen.vampirism.core.ModTags;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import de.teamlapen.vampirism.entity.player.VampirismPlayerAttributes;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.entity.vampire.DrinkBloodContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Mixin(value = AltarInfusionBlockEntity.class, remap = false)
public abstract class AltarInfusionBlockEntityMixin extends BaseContainerBlockEntity {
    @Shadow private int runningTick;
    @Shadow private int targetLevel;
    @Shadow private Player player;
    @Shadow private BlockPos[] tips;

    protected AltarInfusionBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    public abstract AltarInfusionBlockEntity.PHASE getCurrentPhase();

    @Shadow
    private BlockPos[] findTips() {
        throw new AssertionError();
    }

    @Inject(method = "checkStructureLevel", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$checkStructureLevelWithGildedIron(int required, CallbackInfoReturnable<Boolean> cir) {
        if (this.level == null) {
            cir.setReturnValue(false);
            return;
        }
        BlockPos[] foundTips = this.findTips();
        @SuppressWarnings("unchecked")
        ValuedObject<BlockPos>[] valuedTips = new ValuedObject[foundTips.length];
        Block gildedPillar = com.never_albert.vampirismadditions.registry.ModBlocks.GILDED_IRON_ALTAR_PILLAR.get();
        Block endPillar = com.never_albert.vampirismadditions.registry.ModBlocks.END_ALTAR_PILLAR.get();
        for (int i = 0; i < foundTips.length; i++) {
            BlockPos pPos = foundTips[i];
            int j = 0;
            String columnKind = null;
            double pillarValue = 0.0D;
            while (true) {
                BlockState temp = this.level.getBlockState(pPos.offset(0, -j - 1, 0));
                String kind;
                double val;
                if (temp.getBlock().equals(ModBlocks.ALTAR_PILLAR.get())) {
                    AltarPillarBlock.EnumPillarType t = temp.getValue(AltarPillarBlock.TYPE_PROPERTY);
                    kind = "vampirism:" + t.name();
                    val = t.getValue();
                } else if (temp.getBlock().equals(gildedPillar)) {
                    kind = "va:gilded_iron";
                    val = 2.5D;
                } else if (temp.getBlock().equals(endPillar)) {
                    kind = "va:end_stone_bricks";
                    val = 1.5D;
                } else {
                    break;
                }
                if (columnKind == null) {
                    columnKind = kind;
                    pillarValue = val;
                    j++;
                } else if (columnKind.equals(kind)) {
                    j++;
                } else {
                    break;
                }
            }
            int value = (int) Math.round(10 * Math.min(j, 3) * pillarValue);
            valuedTips[i] = new ValuedObject<>(foundTips[i], value);
        }
        Arrays.sort(valuedTips, ValuedObject.getInvertedComparator());
        int found = 0;
        int i = 0;
        while (found < required * 10 && i < valuedTips.length && i < 9) {
            int v = valuedTips[i].value;
            if (v == 0) break;
            found += v;
            i++;
        }
        valuedTips = Arrays.copyOfRange(valuedTips, 0, i);
        this.tips = ValuedObject.extract(BlockPos.class, valuedTips);
        cir.setReturnValue(found >= required * 10);
    }

    @Unique
    private static final String VA_NEXT_LEVELUP_TICK_KEY = "va_vampire_next_levelup_tick";

    @Inject(method = "startRitual", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$checkRitualProgressionLimits(Player activatingPlayer, CallbackInfo ci) {
        if (this.level == null || this.level.isClientSide || !(this.level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        int nextLevel = VampirismPlayerAttributes.get(activatingPlayer).vampireLevel + 1;

        int minBmLevel = com.never_albert.vampirismadditions.config.ModConfig.getVampireBloodMoonMinLevel();
        if (minBmLevel > 0 && nextLevel >= minBmLevel && !com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager.isActive(serverLevel)) {
            activatingPlayer.displayClientMessage(
                Component.translatable("message.vampirism_additions.altar.bloodmoon_required", minBmLevel)
                    .withStyle(net.minecraft.ChatFormatting.DARK_RED, net.minecraft.ChatFormatting.BOLD), true);
            serverLevel.playSound(null, this.worldPosition, net.minecraft.sounds.SoundEvents.CHEST_LOCKED,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.8F);
            ci.cancel();
            return;
        }

        if (nextLevel >= 5) {
            long nextAllowed = activatingPlayer.getPersistentData().getLong(VA_NEXT_LEVELUP_TICK_KEY);
            long now = serverLevel.getGameTime();
            if (nextAllowed > now) {
                String formatted = vampirismAdditions$formatRemaining(nextAllowed - now);
                activatingPlayer.displayClientMessage(
                    Component.translatable("message.vampirism_additions.altar.levelup_cooldown", formatted)
                        .withStyle(net.minecraft.ChatFormatting.RED), true);
                serverLevel.playSound(null, this.worldPosition, net.minecraft.sounds.SoundEvents.CHEST_LOCKED,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.85F);
                ci.cancel();
            }
        }
    }

    @Unique
    private static String vampirismAdditions$formatRemaining(long ticks) {
        long totalSeconds = Math.max(1L, (ticks + 19L) / 20L);
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        if (minutes > 0L) {
            return String.format("%d:%02d", minutes, seconds);
        }
        return seconds + "s";
    }

    @Inject(method = "canActivate", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$canActivateLevel15(Player activatingPlayer, CallbackInfoReturnable<AltarInfusionBlockEntity.Result> cir) {
        if (runningTick > 0) return;
        int currentLevel = VampirismPlayerAttributes.get(activatingPlayer).vampireLevel;
        if (currentLevel != 14) return;

        this.player = null;
        this.targetLevel = 15;

        if (activatingPlayer.getCommandSenderWorld().isDay()) {
            cir.setReturnValue(AltarInfusionBlockEntity.Result.NIGHTONLY);
            return;
        }

        // Require wearing a Vampire Cloak
        ItemStack chest = activatingPlayer.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.is(ModTags.Items.VAMPIRE_CLOAK)
            && !(chest.getItem() instanceof com.never_albert.vampirismadditions.item.ColoredVampireCloakItem)) {
            cir.setReturnValue(AltarInfusionBlockEntity.Result.WRONGLEVEL);
            return;
        }

        // Require End-stone / Purpur pillars around the altar
        Level lvl = this.level;
        if (lvl == null) {
            cir.setReturnValue(AltarInfusionBlockEntity.Result.STRUCTUREWRONG);
            return;
        }
        int endBlocks = 0;
        BlockPos origin = this.worldPosition;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (vampirismAdditions$isEndPillarBlock(lvl.getBlockState(p).getBlock())) {
                        endBlocks++;
                    }
                }
            }
        }
        BlockPos[] foundTips = vampirismAdditions$findTips();
        if (endBlocks < 8 || foundTips.length < 4) {
            cir.setReturnValue(AltarInfusionBlockEntity.Result.STRUCTUREWRONG);
            return;
        }

        // Require 2 Pure Blood 6, 30 Human Hearts, 1 Vampire Book
        if (vampirismAdditions$countItem(this, ModItems.PURE_BLOOD_5.get()) < 2
            || vampirismAdditions$countItem(this, de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get()) < 30
            || vampirismAdditions$countItem(this, de.teamlapen.vampirism.core.ModItems.VAMPIRE_BOOK.get()) < 1) {
            cir.setReturnValue(AltarInfusionBlockEntity.Result.INVMISSING);
            return;
        }

        this.tips = foundTips;
        cir.setReturnValue(AltarInfusionBlockEntity.Result.OK);
    }

    @Inject(method = "loadRitual", at = @At("TAIL"))
    private void vampirismAdditions$restoreLevel15Tips(UUID playerId, CallbackInfoReturnable<Boolean> cir) {
        if (this.targetLevel == 15 && this.player != null && this.player.isAlive()) {
            this.tips = vampirismAdditions$findTips();
        }
    }

    @Inject(method = "consumeItems", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$consumeLevel15Items(CallbackInfo ci) {
        if (this.targetLevel != 15) return;
        vampirismAdditions$shrinkItem(this, ModItems.PURE_BLOOD_5.get(), 2);
        vampirismAdditions$shrinkItem(this, de.teamlapen.vampirism.core.ModItems.HUMAN_HEART.get(), 30);
        vampirismAdditions$shrinkItem(this, de.teamlapen.vampirism.core.ModItems.VAMPIRE_BOOK.get(), 1);
        ci.cancel();
    }

    @Inject(method = "tickRitual", at = @At("HEAD"), cancellable = true)
    private void vampirismAdditions$finishLevel15Ritual(CallbackInfo ci) {
        if (getCurrentPhase() == AltarInfusionBlockEntity.PHASE.LEVELUP && this.level != null && !this.level.isClientSide && this.player != null && this.player.isAlive() && this.targetLevel >= 5) {
            int cd = com.never_albert.vampirismadditions.config.ModConfig.getVampireLevelUpCooldownTicks();
            if (cd > 0) {
                this.player.getPersistentData().putLong(VA_NEXT_LEVELUP_TICK_KEY, this.level.getGameTime() + cd);
            }
        }
        if (this.targetLevel != 15) return;
        if (getCurrentPhase() == AltarInfusionBlockEntity.PHASE.LEVELUP && this.level != null && !this.level.isClientSide && this.player != null && this.player.isAlive()) {
            FactionPlayerHandler.getOpt(this.player).ifPresent(h -> {
                if (h.getCurrentLevel(VReference.VAMPIRE_FACTION) != 14) return;
                if (!h.setFactionLevel(VReference.VAMPIRE_FACTION, 15)) return;
                VampirePlayer.getOpt(this.player).ifPresent(v ->
                    v.drinkBlood(v.getBloodStats().getMaxBlood(), 0.0F, false, DrinkBloodContext.none()));
                if (this.player instanceof ServerPlayer serverPlayer) {
                    RetroFeaturesEvents.grantElderAdvancement(serverPlayer);
                    ModAdvancements.TRIGGER_VAMPIRE_ACTION.trigger(serverPlayer, VampireActionCriterionTrigger.Action.PERFORM_RITUAL_INFUSION);
                }
                this.player.addEffect(new MobEffectInstance(ModEffects.SATURATION.get(), 400, 2));
                this.player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
                this.player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            });
            ci.cancel();
        }
    }

    @Unique
    private BlockPos[] vampirismAdditions$findTips() {
        List<BlockPos> found = new ArrayList<>();
        Level lvl = this.level;
        if (lvl == null) return new BlockPos[0];
        BlockPos origin = this.worldPosition;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (lvl.getBlockState(p).getBlock() == ModBlocks.ALTAR_TIP.get()) {
                        found.add(p);
                    }
                }
            }
        }
        return found.toArray(new BlockPos[0]);
    }

    @Unique
    private static boolean vampirismAdditions$isEndPillarBlock(Block block) {
        return block == com.never_albert.vampirismadditions.registry.ModBlocks.END_ALTAR_PILLAR.get();
    }

    @Unique
    private static int vampirismAdditions$countItem(Container container, Item item) {
        int total = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            if (s.is(item)) total += s.getCount();
        }
        return total;
    }

    @Unique
    private static void vampirismAdditions$shrinkItem(Container container, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < container.getContainerSize() && remaining > 0; i++) {
            ItemStack s = container.getItem(i);
            if (s.is(item)) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
    }
}
