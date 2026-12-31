package com.never_albert.vampirismadditions.event;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.ChaliceBlock;
import com.never_albert.vampirismadditions.block.ColoredCandleHolderBlock;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModAttachments;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import de.teamlapen.vampirism.blocks.AltarPillarBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class CommonEvents {
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide
            && event.getLevel() instanceof net.minecraft.server.level.ServerLevel sl
            && event.getEntity() instanceof ServerPlayer sp) {
            net.minecraft.core.BlockPos clickedPos = event.getPos();
            net.minecraft.core.BlockPos placePos = event.getFace() != null ? clickedPos.relative(event.getFace()) : clickedPos;
            if (com.never_albert.vampirismadditions.castle.CastleBarrierManager.isBlockBlocked(sl, sp, clickedPos)
                || com.never_albert.vampirismadditions.castle.CastleBarrierManager.isBlockBlocked(sl, sp, placePos)) {
                com.never_albert.vampirismadditions.castle.CastleBarrierManager.notifyBlocked(sp);
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
                return;
            }
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (event.getEntity().isShiftKeyDown()
            && state.is(ModBlocks.CHALICE.get())
            && state.getValue(ChaliceBlock.FILLED)
            && event.getUseBlock() != TriState.FALSE) {
            event.setUseBlock(TriState.TRUE);
            return;
        }
        ItemStack stack = event.getItemStack();
        if (event.getEntity().isShiftKeyDown() && stack.isEmpty() && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
            net.minecraft.world.phys.Vec3 eye = event.getEntity().getEyePosition();
            net.minecraft.world.phys.Vec3 look = event.getEntity().getLookAngle();
            net.minecraft.world.phys.BlockHitResult fluidHit = event.getLevel().clip(
                new net.minecraft.world.level.ClipContext(eye, eye.add(look.scale(4.5D)),
                    net.minecraft.world.level.ClipContext.Block.OUTLINE,
                    net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY, event.getEntity()));
            if (fluidHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && event.getLevel().getBlockState(fluidHit.getBlockPos()).is(ModBlocks.BLOOD.get())
                && event.getLevel().getFluidState(fluidHit.getBlockPos()).isSource()) {
                if (event.getEntity() instanceof ServerPlayer sp) {
                    if (ModNetwork.tryDrinkBloodBlock(sp, fluidHit.getBlockPos())) {
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        event.setCanceled(true);
                        return;
                    }
                } else {
                    event.setCancellationResult(InteractionResult.SUCCESS);
                    event.setCanceled(true);
                    return;
                }
            }
        }
        if (stack.is(de.teamlapen.vampirism.core.ModItems.BLOOD_BUCKET.get())) {
            ResourceLocation clickedId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            boolean isVampirismContainer = "vampirism".equals(clickedId.getNamespace())
                && (clickedId.getPath().contains("blood") || clickedId.getPath().contains("altar") || clickedId.getPath().contains("sieve"));
            if (!isVampirismContainer && event.getFace() != null) {
                net.minecraft.core.BlockPos targetPos = state.canBeReplaced() ? event.getPos() : event.getPos().relative(event.getFace());
                BlockState targetState = event.getLevel().getBlockState(targetPos);
                if (targetState.isAir() || targetState.canBeReplaced()) {
                    if (!event.getLevel().isClientSide) {
                        event.getLevel().setBlockAndUpdate(targetPos, ModBlocks.BLOOD.get().defaultBlockState());
                        event.getLevel().playSound(null, targetPos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                        if (!event.getEntity().getAbilities().instabuild) {
                            event.getEntity().setItemInHand(event.getHand(), new ItemStack(Items.BUCKET));
                        }
                    }
                    event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
                    event.setCanceled(true);
                    return;
                }
            }
        }
        if (state.is(de.teamlapen.vampirism.core.ModBlocks.ALTAR_PILLAR.get())
            && state.getValue(AltarPillarBlock.TYPE_PROPERTY) == AltarPillarBlock.EnumPillarType.NONE
            && stack.is(Items.END_STONE_BRICKS)) {
            if (!event.getLevel().isClientSide) {
                if (!event.getEntity().getAbilities().instabuild) {
                    stack.shrink(1);
                }
                event.getLevel().setBlockAndUpdate(event.getPos(), ModBlocks.END_ALTAR_PILLAR.get().defaultBlockState());
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
            return;
        }
        if (state.is(de.teamlapen.vampirism.core.ModBlocks.ALTAR_PILLAR.get())
            && state.getValue(AltarPillarBlock.TYPE_PROPERTY) == AltarPillarBlock.EnumPillarType.NONE
            && stack.is(com.never_albert.vampirismadditions.registry.ModItems.GILDED_IRON_BLOCK_ITEM.get())) {
            if (!event.getLevel().isClientSide) {
                if (!event.getEntity().getAbilities().instabuild) {
                    stack.shrink(1);
                }
                event.getLevel().setBlockAndUpdate(event.getPos(), ModBlocks.GILDED_IRON_ALTAR_PILLAR.get().defaultBlockState());
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
            return;
        }
        DyeColor candleColor = ColoredCandleHolderBlock.getCandleColor(stack.getItem());
        if (candleColor != null) {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if ("vampirism".equals(blockId.getNamespace())) {
                Block target = switch (blockId.getPath()) {
                    case "candle_stick" -> ModBlocks.COLORED_CANDLE_STICK.get();
                    case "wall_candle_stick" -> ModBlocks.COLORED_WALL_CANDLE_STICK.get();
                    case "candelabra" -> ModBlocks.COLORED_CANDELABRA.get();
                    case "candelabra_wall" -> ModBlocks.COLORED_WALL_CANDELABRA.get();
                    case "chandelier" -> ModBlocks.COLORED_CHANDELIER.get();
                    default -> null;
                };
                if (target != null) {
                    if (!event.getLevel().isClientSide) {
                        BlockState placed = target.defaultBlockState()
                            .setValue(ColoredCandleHolderBlock.COLOR, candleColor)
                            .setValue(ColoredCandleHolderBlock.LIT, false);
                        if (placed.hasProperty(ColoredCandleHolderBlock.FACING)) {
                            Direction dir = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                                : event.getEntity().getDirection().getOpposite();
                            placed = placed.setValue(ColoredCandleHolderBlock.FACING, dir);
                        }
                        if (!event.getEntity().getAbilities().instabuild) {
                            stack.shrink(1);
                        }
                        event.getLevel().setBlockAndUpdate(event.getPos(), placed);
                        event.getLevel().playSound(null, event.getPos(), SoundEvents.CANDLE_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                    }
                    event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        BatWingsData data = ModAttachments.getBatWings(player);
        boolean wasEnabled = data.isWingsEnabled();
        BatWingsData.WingsState wasState = data.getWingsState();
        boolean wasRebornFlying = data.isWingsRebornFlying();
        data.tick(player);
        if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (wasEnabled != data.isWingsEnabled() || wasState != data.getWingsState() || wasRebornFlying != data.isWingsRebornFlying()) {
                ModNetwork.syncToTrackingAndSelf(serverPlayer);
            }
            com.never_albert.vampirismadditions.action.WerewolfRamAction.tickPassiveRam(serverPlayer);
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.tickPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer tracker) {
            ModNetwork.syncTo(tracker, target);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        com.never_albert.vampirismadditions.compat.JerCompat.register();
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            com.never_albert.vampirismadditions.item.PowerInjectionItem.revokeStaleFactionAdvancements(serverPlayer);
            com.never_albert.vampirismadditions.recipe.LegacySwordMigrationRecipe.migratePlayerInventory(serverPlayer);
            com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager.syncToPlayer(serverPlayer);
            de.teamlapen.vampirism.entity.factions.FactionPlayerHandler.getOpt(serverPlayer)
                .ifPresent(de.teamlapen.vampirism.entity.factions.FactionPlayerHandler::checkSkillTreeLocks);
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
            if (serverPlayer.serverLevel().getServer().overworld() != null) {
                ModNetwork.sendBloodMoon(serverPlayer, com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager.isActive(serverPlayer.serverLevel().getServer().overworld()));
            }
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.onPlayerEnterLevel(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onAdvancementProgress(net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementProgressEvent event) {
        if (event.getProgressType() != net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementProgressEvent.ProgressType.GRANT) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ResourceLocation id = event.getAdvancement().id();
        if ("vampirism".equals(id.getNamespace()) && "hunter/betrayal".equals(id.getPath())
            && "kill".equals(event.getCriterionName())
            && !de.teamlapen.vampirism.util.Helper.isHunter(player)) {
            player.getAdvancements().revoke(event.getAdvancement(), "kill");
            player.getAdvancements().revoke(event.getAdvancement(), "faction");
        }
    }

    @SubscribeEvent
    public static void onItemAttributeModifier(net.neoforged.neoforge.event.ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof com.never_albert.vampirismadditions.item.MaterialVampireSwordItem sword) {
            ResourceLocation baseId = BuiltInRegistries.ITEM.getKey(sword).withSuffix("_purity");
            float kb = sword.getPurityKnockbackResistanceModifier(stack);
            if (kb != 0.0F) {
                event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(baseId, kb, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND);
            }
            float range = sword.getPurityInteractionRangeModifier(stack);
            if (range != 0.0F) {
                event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE,
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(baseId, range, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND);
            }
            float sweep = sword.getSweepingDamageModifier(stack);
            if (sweep != 0.0F) {
                event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.SWEEPING_DAMAGE_RATIO,
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(baseId, sweep, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
                    net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
            ModNetwork.sendBloodMoon(serverPlayer, com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager.isActive(serverPlayer.serverLevel().getServer().overworld()));
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.onPlayerEnterLevel(serverPlayer);
        }
    }

    private static final ResourceLocation VAMPIRE_DUNGEON_LOOT =
        ResourceLocation.fromNamespaceAndPath("vampirism", "chests/dungeon/vampire_dungeon");

    @SubscribeEvent
    public static void onLootTableLoad(net.neoforged.neoforge.event.LootTableLoadEvent event) {
        if (VAMPIRE_DUNGEON_LOOT.equals(event.getName())) {
            net.minecraft.world.level.storage.loot.LootPool pool = net.minecraft.world.level.storage.loot.LootPool.lootPool()
                .name("vampirism_additions_leech_sword")
                .setRolls(net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1.0F))
                .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(
                    com.never_albert.vampirismadditions.registry.ModItems.LEECH_SWORD.get()).setWeight(25))
                .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(
                    com.never_albert.vampirismadditions.registry.ModItems.ENCHANTED_GOLDEN_HEART.get()).setWeight(10))
                .add(net.minecraft.world.level.storage.loot.entries.EmptyLootItem.emptyItem().setWeight(65))
                .build();
            event.getTable().addPool(pool);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
            ModNetwork.sendBloodMoon(serverPlayer, com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager.isActive(serverPlayer.serverLevel().getServer().overworld()));
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.onPlayerEnterLevel(serverPlayer);
        }
    }

    private static boolean isRawMeat(ItemStack stack) {
        return stack.is(Items.BEEF)
            || stack.is(Items.PORKCHOP)
            || stack.is(Items.CHICKEN)
            || stack.is(Items.MUTTON)
            || stack.is(Items.RABBIT)
            || stack.is(Items.COD)
            || stack.is(Items.SALMON)
            || stack.is(Items.TROPICAL_FISH);
    }

    @SubscribeEvent
    public static void onFinishUsingItem(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack used = event.getItem();
        if (!isRawMeat(used)) return;
        de.teamlapen.vampirism.entity.player.vampire.VampirePlayer.getOpt(player).ifPresent(vp -> {
            if (vp.getLevel() > 0 && vp.getBloodStats().needsBlood()) {
                vp.drinkBlood(1, 0.2F, false, de.teamlapen.vampirism.entity.vampire.DrinkBloodContext.none());
            }
        });
    }

    private static final String BARON_MINIONS_SPAWNED_TAG = "va_baron_minions_spawned";
    private static final String BARON_MINION_TAG = "va_baron_minion";
    private static final ResourceLocation BARON_MINION_SPEED_MOD =
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "baron_minion_speed");

    @SubscribeEvent
    public static void onEntityInvulnerabilityCheck(net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent event) {
        if (event.isInvulnerable()) return;
        if (event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (event.getEntity() instanceof Player player) {
            boolean mistActive = de.teamlapen.vampirism.entity.player.vampire.VampirePlayer.getOpt(player)
                .map(vp -> com.never_albert.vampirismadditions.registry.ModActions.MIST.get() instanceof de.teamlapen.vampirism.api.entity.player.actions.ILastingAction<de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer> lasting
                    && vp.getActionHandler().isActionActive(lasting))
                .orElse(false);
            if (mistActive) {
                event.setInvulnerable(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        net.minecraft.world.entity.LivingEntity entity = event.getEntity();
        net.minecraft.world.effect.MobEffectInstance exposed = entity.getEffect(com.never_albert.vampirismadditions.registry.ModEffects.EXPOSED);
        if (exposed != null) {
            float multiplier = 1.0F + 0.25F * (exposed.getAmplifier() + 1);
            event.setAmount(event.getAmount() * multiplier);
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(net.neoforged.neoforge.event.AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!left.is(com.never_albert.vampirismadditions.registry.ModItems.SHATTERED_ARMOR.get())) return;
        var reg = event.getPlayer().registryAccess();
        if (!com.never_albert.vampirismadditions.item.ShatteredArmorItem.isValidRepairMaterial(left, right, reg)) return;
        ItemStack repaired = com.never_albert.vampirismadditions.item.ShatteredArmorItem.repair(left, reg);
        if (!repaired.isEmpty()) {
            event.setOutput(repaired);
            event.setCost(1);
            event.setMaterialCost(1);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof de.teamlapen.vampirism.entity.vampire.VampireBaronEntity baron)) return;
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        if (baron.getTags().contains(BARON_MINIONS_SPAWNED_TAG)) return;

        baron.addTag(BARON_MINIONS_SPAWNED_TAG);
        serverLevel.getServer().execute(() -> {
            if (!baron.isAlive() || baron.isRemoved()) return;
            int count = 2 + Math.min(2, Math.max(0, baron.getEntityLevel()));
            for (int i = 0; i < count; i++) {
                double angle = (Math.PI * 2.0 * i) / count + baron.getRandom().nextDouble() * 0.5;
                double dist = 1.5 + baron.getRandom().nextDouble() * 2.0;
                net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(
                    baron.getX() + Math.cos(angle) * dist,
                    baron.getY() + 0.5,
                    baron.getZ() + Math.sin(angle) * dist
                );
                net.minecraft.util.SpawnUtil.trySpawnMob(
                    de.teamlapen.vampirism.core.ModEntities.VAMPIRE.get(),
                    net.minecraft.world.entity.MobSpawnType.EVENT,
                    serverLevel, pos, 5, 3, 2,
                    net.minecraft.util.SpawnUtil.Strategy.ON_TOP_OF_COLLIDER
                ).ifPresent(minion -> {
                    minion.addTag(BARON_MINION_TAG);
                    minion.setAdvancedLeader(baron);
                    var scaleAttr = minion.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
                    if (scaleAttr != null) {
                        scaleAttr.setBaseValue(0.62D);
                    }
                    var speedAttr = minion.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                    if (speedAttr != null && !speedAttr.hasModifier(BARON_MINION_SPEED_MOD)) {
                        speedAttr.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                            BARON_MINION_SPEED_MOD, 0.38D,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                        ));
                    }
                    var hpAttr = minion.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
                    if (hpAttr != null) {
                        hpAttr.setBaseValue(14.0D + baron.getEntityLevel() * 2.0D);
                        minion.setHealth(minion.getMaxHealth());
                    }
                    if (baron.getTarget() != null && baron.getTarget().isAlive()) {
                        minion.setTarget(baron.getTarget());
                    }
                });
            }
        });
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
        if (event.getEntity().isShiftKeyDown()) return;
        if (!(event.getTarget() instanceof de.teamlapen.vampirism.entity.hunter.HunterTrainerEntity)) return;
        if (event.getItemStack().getItem() instanceof net.minecraft.world.item.SpawnEggItem) return;

        Player player = event.getEntity();
        var hpOpt = de.teamlapen.vampirism.entity.player.hunter.HunterPlayer.getOpt(player);
        if (hpOpt.isPresent() && hpOpt.get().getLevel() >= 14) {
            if (!event.getLevel().isClientSide()) {
                boolean marshall = ModAttachments.getKingData(player).isMarshall();
                player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable(
                        marshall
                            ? "dialogue.vampirism_additions.hunter_trainer.marshall"
                            : "dialogue.vampirism_additions.hunter_trainer.max_level"
                    ),
                    false
                );
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof de.teamlapen.vampirism.entity.vampire.VampireBaronEntity baron)) return;
        net.minecraft.world.entity.LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null || baron.level().isClientSide()) return;
        for (de.teamlapen.vampirism.entity.vampire.BasicVampireEntity minion : baron.level().getEntitiesOfClass(
            de.teamlapen.vampirism.entity.vampire.BasicVampireEntity.class,
            baron.getBoundingBox().inflate(20.0D),
            v -> v.isAlive() && v.getTags().contains(BARON_MINION_TAG) && v.getTarget() == null
        )) {
            minion.setTarget(target);
        }
    }

    @SubscribeEvent
    public static void onLevelTickHeritage(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            com.never_albert.vampirismadditions.heritage.HeritageLibrary.tick(serverLevel);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedInHeritage(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            com.never_albert.vampirismadditions.heritage.HeritageManager.updatePlayerName(sp);
            if (de.teamlapen.vampirism.util.Helper.isVampire(sp)) {
                com.never_albert.vampirismadditions.heritage.HeritageManager.ensureVampireRecorded(sp);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOutHeritage(PlayerEvent.PlayerLoggedOutEvent event) {
        com.never_albert.vampirismadditions.heritage.HeritageLectern.forget(event.getEntity());
        com.never_albert.vampirismadditions.castle.CastleBarrierManager.onPlayerLoggedOut(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerDeathHeritage(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            com.never_albert.vampirismadditions.heritage.HeritageManager.cancelPendingTransition(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerCloneProgression(PlayerEvent.Clone event) {
        long nextTick = event.getOriginal().getPersistentData().getLong("va_vampire_next_levelup_tick");
        if (nextTick > 0L) {
            event.getEntity().getPersistentData().putLong("va_vampire_next_levelup_tick", nextTick);
        }
    }

    @SubscribeEvent
    public static void onChunkLoadBarrier(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.onChunkLoad(serverLevel, event.getChunk());
        }
    }

    @SubscribeEvent
    public static void onLevelUnloadBarrier(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.onLevelUnload(serverLevel);
        }
    }

    @SubscribeEvent
    public static void onServerStoppingBarrier(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        com.never_albert.vampirismadditions.castle.CastleBarrierManager.onServerStopping();
    }

    @SubscribeEvent
    public static void onEntityTeleportBarrier(net.neoforged.neoforge.event.entity.EntityTeleportEvent event) {
        if (event instanceof net.neoforged.neoforge.event.entity.EntityTeleportEvent.TeleportCommand
            || event instanceof net.neoforged.neoforge.event.entity.EntityTeleportEvent.SpreadPlayersCommand) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer sp
            && com.never_albert.vampirismadditions.castle.CastleBarrierManager.isPositionBlocked(
                sp.serverLevel(), sp, event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.notifyBlocked(sp);
        }
    }

    @SubscribeEvent
    public static void onBlockBreakBarrier(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel sl
            && event.getPlayer() instanceof ServerPlayer sp
            && com.never_albert.vampirismadditions.castle.CastleBarrierManager.isBlockBlocked(sl, sp, event.getPos())) {
            event.setCanceled(true);
            com.never_albert.vampirismadditions.castle.CastleBarrierManager.notifyBlocked(sp);
        }
    }

    @SubscribeEvent
    public static void onRightClickItemSeatedInjection(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!(player.getVehicle() instanceof com.never_albert.vampirismadditions.sit.SitEntity sit)) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_GARLIC.get())
            && !stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_SANGUINARE.get())) {
            return;
        }
        net.minecraft.core.BlockPos chairPos = sit.blockPosition();
        net.minecraft.world.level.block.Block block = event.getLevel().getBlockState(chairPos).getBlock();
        if (block instanceof com.never_albert.vampirismadditions.sit.IInjectionChairBridge chair) {
            if (chair.vampirismAdditions$tryUseInjection(player, player, event.getLevel(), stack, chairPos, event.getHand())) {
                event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSeatedInjection(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Player targetPlayer)) return;
        Player clicker = event.getEntity();
        if (targetPlayer == clicker || !targetPlayer.isAlive()) return;
        if (!(targetPlayer.getVehicle() instanceof com.never_albert.vampirismadditions.sit.SitEntity sit)) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_GARLIC.get())
            && !stack.is(de.teamlapen.vampirism.core.ModItems.INJECTION_SANGUINARE.get())) {
            return;
        }
        net.minecraft.core.BlockPos chairPos = sit.blockPosition();
        net.minecraft.world.level.block.Block block = event.getLevel().getBlockState(chairPos).getBlock();
        if (block instanceof com.never_albert.vampirismadditions.sit.IInjectionChairBridge chair) {
            chair.vampirismAdditions$tryUseInjection(targetPlayer, clicker, event.getLevel(), stack, chairPos, event.getHand());
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingTickSanguinareStages(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.LivingEntity living && !living.level().isClientSide) {
            com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager.tickServerEntity(living);
        }
    }

    @SubscribeEvent
    public static void onSanguinareAdded(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Added event) {
        if (event.getEffectInstance().is(de.teamlapen.vampirism.core.ModEffects.SANGUINARE)) {
            com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager.onSanguinareAdded(event.getEntity(), event.getEffectInstance());
        }
    }

    @SubscribeEvent
    public static void onSanguinareRemoved(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Remove event) {
        if (event.getEffect().is(de.teamlapen.vampirism.core.ModEffects.SANGUINARE)) {
            com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager.onSanguinareRemoved(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onSanguinareExpired(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null && event.getEffectInstance().is(de.teamlapen.vampirism.core.ModEffects.SANGUINARE)) {
            com.never_albert.vampirismadditions.sanguinare.SanguinareStageManager.onSanguinareRemoved(event.getEntity());
        }
    }
}
