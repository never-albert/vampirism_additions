package com.never_albert.vampirismadditions.item;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import de.teamlapen.vampirism.entity.factions.FactionPlayerHandler;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import de.teamlapen.vampirism.util.RegUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Receiver / Power Extraction Injection (Forge 1.20.1).
 * Hold right-click to extract ALL faction power (Vampire, Hunter, or Werewolf) into the syringe,
 * turning the player human. Hold right-click again to restore everything in full.
 */
public class PowerInjectionItem extends Item {
    public static final int USE_DURATION_TICKS = 32;
    private static final String TAG_POWER = "PowerData";
    private static final String TAG_FACTION = "FactionId";
    private static final String TAG_LEVEL = "Level";
    private static final String TAG_LORD_LEVEL = "LordLevel";
    private static final String TAG_TITLE_GENDER = "TitleGender";
    private static final String TAG_OWNER = "Owner";
    private static final String TAG_SKILLS = "Skills";
    private static final String TAG_EYE_TYPE = "EyeType";
    private static final String TAG_FANG_TYPE = "FangType";
    private static final String TAG_GLOWING_EYES = "GlowingEyes";
    private static final String TAG_IS_KING = "IsKing";
    private static final String TAG_IS_MARSHALL = "IsMarshall";
    private static final String TAG_ROYAL_POINTS = "RoyalSkillPoints";
    private static final String TAG_EXTRA_REGULAR_POINTS = "ExtraRegularSkillPoints";

    public PowerInjectionItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }

    @Nullable
    public static CompoundTag getPowerData(ItemStack stack) {
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(TAG_POWER, Tag.TAG_COMPOUND)) return null;
        CompoundTag data = root.getCompound(TAG_POWER);
        return data.contains(TAG_FACTION, Tag.TAG_STRING) ? data : null;
    }

    public static void setPowerData(ItemStack stack, @Nullable CompoundTag data) {
        if (data == null) {
            CompoundTag root = stack.getTag();
            if (root != null) {
                root.remove(TAG_POWER);
                if (root.isEmpty()) stack.setTag(null);
            }
        } else {
            stack.getOrCreateTag().put(TAG_POWER, data);
        }
    }

    public static boolean isFilled(ItemStack stack) {
        return getPowerData(stack) != null;
    }

    public static float getFilledState(ItemStack stack) {
        CompoundTag data = getPowerData(stack);
        if (data == null) return 0.0F;
        String id = data.getString(TAG_FACTION);
        if (id.contains("vampire")) return 1.0F;
        if (id.contains("hunter")) return 2.0F;
        if (id.contains("werewolf")) return 3.0F;
        return 1.0F;
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack) {
        return USE_DURATION_TICKS;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return isFilled(stack);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFilled(stack)) {
            boolean hasFaction = FactionPlayerHandler.getOpt(player)
                .map(h -> h.getCurrentFaction() != null && h.getCurrentLevel() > 0).orElse(false);
            if (!hasFaction) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("message.vampirism_additions.power_injection.no_faction")
                        .withStyle(ChatFormatting.GRAY), true);
                }
                return InteractionResultHolder.fail(stack);
            }
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) {
            return stack;
        }
        CompoundTag existing = getPowerData(stack);
        if (existing == null) {
            extractPower(stack, player, level);
        } else {
            restorePower(stack, existing, player, level);
        }
        return stack;
    }

    private void extractPower(ItemStack stack, ServerPlayer player, Level level) {
        FactionPlayerHandler.getOpt(player).ifPresent(handler -> {
            IPlayableFaction<?> faction = handler.getCurrentFaction();
            int currentLevel = handler.getCurrentLevel();
            if (faction == null || currentLevel <= 0) return;

            CompoundTag data = new CompoundTag();
            data.putString(TAG_FACTION, faction.getID().toString());
            data.putInt(TAG_LEVEL, currentLevel);
            data.putInt(TAG_LORD_LEVEL, handler.getLordLevel());
            data.putBoolean(TAG_TITLE_GENDER, handler.useFemaleLordTitle());
            data.putString(TAG_OWNER, player.getGameProfile().getName());

            ListTag skillsTag = new ListTag();
            handler.getCurrentFactionPlayer().ifPresent(fp -> {
                ISkillHandler<?> skillHandler = fp.getSkillHandler();
                for (ISkill<?> skill : RegUtil.values(de.teamlapen.vampirism.core.ModRegistries.SKILLS)) {
                    if (skillHandler.isSkillEnabled(skill)) {
                        ResourceLocation id = RegUtil.id(skill);
                        if (id != null) {
                            skillsTag.add(StringTag.valueOf(id.toString()));
                        }
                    }
                }
            });
            data.put(TAG_SKILLS, skillsTag);

            if (faction.getID().toString().contains("vampire")) {
                VampirePlayer.getOpt(player).ifPresent(v -> {
                    data.putInt(TAG_EYE_TYPE, v.getEyeType());
                    data.putInt(TAG_FANG_TYPE, v.getFangType());
                    data.putBoolean(TAG_GLOWING_EYES, v.getGlowingEyes());
                });
            }

            com.never_albert.vampirismadditions.compat.BloodlinesCompat.saveBloodline(player, data);
            com.never_albert.vampirismadditions.compat.VampiricAgeingCompat.saveAge(player, data);
            com.never_albert.vampirismadditions.capability.KingProvider.get(player).ifPresent(king -> {
                if (king.isKing() || king.isMarshall()) {
                    data.putBoolean(TAG_IS_KING, king.isKing());
                    data.putBoolean(TAG_IS_MARSHALL, king.isMarshall());
                    data.putInt(TAG_ROYAL_POINTS, king.getRoyalSkillPoints());
                    data.putInt(TAG_EXTRA_REGULAR_POINTS, king.getExtraRegularSkillPoints());
                }
            });

            setPowerData(stack, data);
            handler.leaveFaction(false);

            level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 1.0F, 0.85F);
            player.displayClientMessage(Component.translatable("message.vampirism_additions.power_injection.extracted")
                .withStyle(ChatFormatting.DARK_RED), true);
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void restorePower(ItemStack stack, CompoundTag data, ServerPlayer player, Level level) {
        ResourceLocation factionId = ResourceLocation.tryParse(data.getString(TAG_FACTION));
        if (factionId == null) return;
        var rawFaction = VampirismAPI.factionRegistry().getFactionByID(factionId);
        if (!(rawFaction instanceof IPlayableFaction<?> faction)) {
            player.displayClientMessage(Component.translatable("message.vampirism_additions.power_injection.unknown_faction")
                .withStyle(ChatFormatting.RED), true);
            return;
        }

        int targetLevel = Math.max(1, data.getInt(TAG_LEVEL));
        int lordLevel = Math.min(5, Math.max(0, data.getInt(TAG_LORD_LEVEL)));
        boolean titleGender = data.getBoolean(TAG_TITLE_GENDER);

        FactionPlayerHandler.getOpt(player).ifPresent(handler -> {
            handler.setFactionAndLevel(faction, targetLevel);
            if (lordLevel > 0) {
                handler.setLordLevel(lordLevel);
            }
            handler.setTitleGender(titleGender);

            if (data.getBoolean(TAG_IS_KING) || data.getBoolean(TAG_IS_MARSHALL)) {
                com.never_albert.vampirismadditions.capability.KingProvider.get(player).ifPresent(king -> {
                    king.setKing(data.getBoolean(TAG_IS_KING));
                    king.setMarshall(data.getBoolean(TAG_IS_MARSHALL));
                    king.setRoyalSkillPoints(data.getInt(TAG_ROYAL_POINTS));
                    king.setExtraRegularSkillPoints(data.getInt(TAG_EXTRA_REGULAR_POINTS));
                });
                com.never_albert.vampirismadditions.network.ModNetwork.syncKingToTrackingAndSelf(player);
            }

            com.never_albert.vampirismadditions.compat.BloodlinesCompat.restoreBloodline(player, data);
            com.never_albert.vampirismadditions.compat.VampiricAgeingCompat.restoreAge(player, data);

            if (data.contains(TAG_SKILLS, Tag.TAG_LIST)) {
                ListTag skillsTag = data.getList(TAG_SKILLS, Tag.TAG_STRING);
                handler.getCurrentFactionPlayer().ifPresent(fp -> {
                    ISkillHandler rawHandler = fp.getSkillHandler();
                    for (int i = 0; i < skillsTag.size(); i++) {
                        ResourceLocation skillId = ResourceLocation.tryParse(skillsTag.getString(i));
                        if (skillId == null) continue;
                        ISkill skill = RegUtil.getSkill(skillId);
                        if (skill != null) {
                            try {
                                rawHandler.enableSkill(skill);
                            } catch (Throwable ignored) {}
                        }
                    }
                });
            }

            if (factionId.toString().contains("vampire") && data.contains(TAG_EYE_TYPE)) {
                VampirePlayer.getOpt(player).ifPresent(v -> {
                    v.setEyeType(data.getInt(TAG_EYE_TYPE));
                    v.setFangType(data.getInt(TAG_FANG_TYPE));
                    v.setGlowingEyes(data.getBoolean(TAG_GLOWING_EYES));
                });
            }

            setPowerData(stack, null);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 0.9F);
            player.displayClientMessage(Component.translatable("message.vampirism_additions.power_injection.restored")
                .withStyle(ChatFormatting.GOLD), true);
        });
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        CompoundTag data = getPowerData(stack);
        if (data == null) {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.empty")
                .withStyle(ChatFormatting.GRAY));
            return;
        }
        String factionId = data.getString(TAG_FACTION);
        Component factionName = factionLabel(factionId);
        tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.faction", factionName)
            .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.owner", data.getString(TAG_OWNER))
            .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.level", data.getInt(TAG_LEVEL))
            .withStyle(ChatFormatting.WHITE));
        int lordLevel = data.getInt(TAG_LORD_LEVEL);
        if (data.getBoolean(TAG_IS_KING)) {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.king")
                .withStyle(ChatFormatting.GOLD));
        } else if (data.getBoolean(TAG_IS_MARSHALL)) {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.marshall")
                .withStyle(ChatFormatting.GOLD));
        } else if (lordLevel > 0) {
            tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.lord_level", lordLevel)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (data.contains(com.never_albert.vampirismadditions.compat.BloodlinesCompat.TAG_BLOODLINE_ID)) {
            String blId = data.getString(com.never_albert.vampirismadditions.compat.BloodlinesCompat.TAG_BLOODLINE_ID);
            String shortName = blId.contains(":") ? blId.substring(blId.indexOf(':') + 1) : blId;
            int blRank = data.getInt(com.never_albert.vampirismadditions.compat.BloodlinesCompat.TAG_BLOODLINE_RANK);
            Component blName = Component.translatableWithFallback("skill.bloodlines." + shortName, shortName);
            tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.bloodline", blName, blRank)
                .withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (data.contains(com.never_albert.vampirismadditions.compat.VampiricAgeingCompat.TAG_AGE_RANK)) {
            int ageRank = data.getInt(com.never_albert.vampirismadditions.compat.VampiricAgeingCompat.TAG_AGE_RANK);
            tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.age_rank", ageRank)
                .withStyle(ChatFormatting.DARK_AQUA));
        }
        int skillCount = data.getList(TAG_SKILLS, Tag.TAG_STRING).size();
        tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.skills", skillCount)
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.vampirism_additions.power_injection.use_hint")
            .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    private static Component factionLabel(String factionId) {
        if (factionId.contains("vampire")) return Component.translatable("tooltip.vampirism_additions.power_injection.faction.vampire").withStyle(ChatFormatting.DARK_RED);
        if (factionId.contains("hunter")) return Component.translatable("tooltip.vampirism_additions.power_injection.faction.hunter").withStyle(ChatFormatting.BLUE);
        if (factionId.contains("werewolf")) return Component.translatable("tooltip.vampirism_additions.power_injection.faction.werewolf").withStyle(ChatFormatting.GOLD);
        return Component.literal(factionId).withStyle(ChatFormatting.GRAY);
    }

    /**
     * Revokes stale incomplete faction-membership criteria (e.g. "faction" / "main" on vampirism:hunter/betrayal)
     * when the player no longer belongs to that faction, without touching already-completed advancements.
     */
    public static void revokeStaleFactionAdvancements(ServerPlayer player) {
        var server = player.getServer();
        if (server == null) return;
        IPlayableFaction<?> current = FactionPlayerHandler.getOpt(player)
            .resolve().map(FactionPlayerHandler::getCurrentFaction).orElse(null);
        boolean isHunter = current != null && current.getID().toString().contains("hunter");
        boolean isVampire = current != null && current.getID().toString().contains("vampire");
        var playerAdv = player.getAdvancements();
        for (var adv : server.getAdvancements().getAllAdvancements()) {
            ResourceLocation id = adv.getId();
            if (!"vampirism".equals(id.getNamespace())) continue;
            String path = id.getPath();
            boolean staleHunter = !isHunter && path.startsWith("hunter/");
            boolean staleVampire = !isVampire && path.startsWith("vampire/");
            if (!staleHunter && !staleVampire) continue;
            var progress = playerAdv.getOrStartProgress(adv);
            if (progress.isDone()) continue;
            for (String crit : List.of("faction", "main")) {
                var cp = progress.getCriterion(crit);
                if (cp != null && cp.isDone()) {
                    playerAdv.revoke(adv, crit);
                }
            }
        }
    }
}
