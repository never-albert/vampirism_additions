package com.never_albert.vampirismadditions.event;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.block.ChaliceBlock;
import com.never_albert.vampirismadditions.block.ColoredCandleHolderBlock;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.BatWingsProvider;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModBlocks;
import de.teamlapen.vampirism.blocks.AltarPillarBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID)
public class CommonEvents {
    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            BatWingsProvider provider = new BatWingsProvider();
            event.addCapability(BatWingsProvider.ID, provider);
            event.addListener(provider::invalidate);
            com.never_albert.vampirismadditions.capability.FaceCustomizationProvider faceProvider =
                new com.never_albert.vampirismadditions.capability.FaceCustomizationProvider();
            event.addCapability(com.never_albert.vampirismadditions.capability.FaceCustomizationProvider.KEY, faceProvider);
            event.addListener(faceProvider::invalidate);
            com.never_albert.vampirismadditions.capability.KingProvider kingProvider =
                new com.never_albert.vampirismadditions.capability.KingProvider();
            event.addCapability(com.never_albert.vampirismadditions.capability.KingProvider.KEY, kingProvider);
            event.addListener(kingProvider::invalidate);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (event.getEntity().isShiftKeyDown()
            && state.is(ModBlocks.CHALICE.get())
            && state.getValue(ChaliceBlock.FILLED)
            && event.getUseBlock() != Event.Result.DENY) {
            event.setUseBlock(Event.Result.ALLOW);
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
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        BatWingsProvider.get(event.getOriginal()).ifPresent(oldData ->
            BatWingsProvider.get(event.getEntity()).ifPresent(newData -> {
                newData.copyFrom(oldData);
                if (!event.getEntity().level().isClientSide && event.getEntity() instanceof ServerPlayer serverPlayer) {
                    ModNetwork.syncToTrackingAndSelf(serverPlayer);
                }
            })
        );
        com.never_albert.vampirismadditions.capability.FaceCustomizationProvider.get(event.getOriginal()).ifPresent(oldFace ->
            com.never_albert.vampirismadditions.capability.FaceCustomizationProvider.get(event.getEntity()).ifPresent(newFace ->
                newFace.copyFrom(oldFace)
            )
        );
        com.never_albert.vampirismadditions.capability.KingProvider.get(event.getOriginal()).ifPresent(oldKing ->
            com.never_albert.vampirismadditions.capability.KingProvider.get(event.getEntity()).ifPresent(newKing ->
                newKing.copyFrom(oldKing)
            )
        );
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Player player = event.player;
            BatWingsProvider.get(player).ifPresent(data -> {
                boolean wasEnabled = data.isWingsEnabled();
                BatWingsData.WingsState wasState = data.getWingsState();
                boolean wasRebornFlying = data.isWingsRebornFlying();
                data.tick(player);
                if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                    if (wasEnabled != data.isWingsEnabled() || wasState != data.getWingsState() || wasRebornFlying != data.isWingsRebornFlying()) {
                        ModNetwork.syncToTrackingAndSelf(serverPlayer);
                    }
                    if (serverPlayer.tickCount % 10 == 0) {
                        ItemStack main = serverPlayer.getMainHandItem();
                        ItemStack off = serverPlayer.getOffhandItem();
                        boolean holdingCrossbow = main.getItem() instanceof net.minecraft.world.item.CrossbowItem
                            || off.getItem() instanceof net.minecraft.world.item.CrossbowItem
                            || main.getItem() instanceof de.teamlapen.vampirism.api.items.IVampirismCrossbow
                            || off.getItem() instanceof de.teamlapen.vampirism.api.items.IVampirismCrossbow;
                        if (holdingCrossbow) {
                            boolean hasLooseAmmo = false;
                            ItemStack foundPouch = ItemStack.EMPTY;
                            for (int i = 0; i < serverPlayer.getInventory().getContainerSize(); i++) {
                                ItemStack s = serverPlayer.getInventory().getItem(i);
                                if (com.never_albert.vampirismadditions.item.QuarrelPouchItem.isBoltOrArrow(s)) {
                                    hasLooseAmmo = true;
                                    break;
                                }
                                if (foundPouch.isEmpty() && s.is(com.never_albert.vampirismadditions.registry.ModItems.QUARREL_POUCH.get())
                                    && com.never_albert.vampirismadditions.item.QuarrelPouchItem.getTotalCount(s) > 0) {
                                    foundPouch = s;
                                }
                            }
                            if (!hasLooseAmmo && !foundPouch.isEmpty()) {
                                ItemStack bolt = com.never_albert.vampirismadditions.item.QuarrelPouchItem.extractOne(foundPouch);
                                if (!bolt.isEmpty()) {
                                    serverPlayer.getInventory().add(bolt);
                                }
                            }
                        }
                    }
                }
            });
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
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
            ModNetwork.sendBloodMoon(serverPlayer, com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager.isActive(serverPlayer.serverLevel().getServer().overworld()));
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ModNetwork.syncToTrackingAndSelf(serverPlayer);
            ModNetwork.sendBloodMoon(serverPlayer, com.never_albert.vampirismadditions.bloodmoon.BloodMoonManager.isActive(serverPlayer.serverLevel().getServer().overworld()));
        }
    }

    private static final ResourceLocation VAMPIRE_DUNGEON_LOOT =
        new ResourceLocation("vampirism", "chests/dungeon/vampire_dungeon");

    @SubscribeEvent
    public static void onLootTableLoad(net.minecraftforge.event.LootTableLoadEvent event) {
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
    public static void onFinishUsingItem(net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack used = event.getItem();
        if (used.is(Items.POTION)) {
            de.teamlapen.vampirism.entity.player.hunter.HunterPlayer.getOpt(player).ifPresent(hp -> {
                if (hp.getLevel() > 0 && hp.getSkillHandler().isSkillEnabled(com.never_albert.vampirismadditions.registry.ModSkills.ULTIMATE_BREWER.get())) {
                    for (net.minecraft.world.effect.MobEffectInstance eff : net.minecraft.world.item.alchemy.PotionUtils.getMobEffects(used)) {
                        if (eff.getEffect().isBeneficial() && !eff.getEffect().isInstantenous()) {
                            int boostedDur = (int) (eff.getDuration() * 1.5F);
                            int boostedAmp = Math.min(3, eff.getAmplifier() + 1);
                            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(eff.getEffect(), boostedDur, boostedAmp, eff.isAmbient(), eff.isVisible(), eff.showIcon()));
                        }
                    }
                }
            });
            return;
        }
        if (!isRawMeat(used)) return;
        de.teamlapen.vampirism.entity.player.vampire.VampirePlayer.getOpt(player).ifPresent(vp -> {
            if (vp.getLevel() > 0 && vp.getBloodStats().needsBlood()) {
                vp.drinkBlood(1, 0.2F, false, de.teamlapen.vampirism.entity.vampire.DrinkBloodContext.none());
            }
        });
    }

    private static final String BARON_MINIONS_SPAWNED_TAG = "va_baron_minions_spawned";
    private static final String BARON_MINION_TAG = "va_baron_minion";
    public static final java.util.UUID BARON_MINION_SPEED_UUID =
        java.util.UUID.fromString("7a4c2d10-8e3b-4f91-9b2a-5c6d8e0f1a2b");

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof de.teamlapen.vampirism.items.CrucifixItem crucifix)) return;
        if (!player.isShiftKeyDown()) return;
        if (!de.teamlapen.vampirism.util.Helper.isHunter(player)) return;
        if (player.getCooldowns().isOnCooldown(crucifix)) return;

        if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            var tier = crucifix.getVampirismTier();
            double range = switch (tier) {
                case ENHANCED -> 8.0D;
                case ULTIMATE -> 10.0D;
                default -> 5.0D;
            };
            int cooldown = switch (tier) {
                case ENHANCED -> 50;
                case ULTIMATE -> 30;
                default -> 70;
            };
            double strength = switch (tier) {
                case ENHANCED -> 1.8D;
                case ULTIMATE -> 2.4D;
                default -> 1.3D;
            };
            for (net.minecraft.world.entity.LivingEntity target : serverLevel.getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity.class,
                player.getBoundingBox().inflate(range),
                e -> e != player && e.isAlive()
                    && (de.teamlapen.vampirism.util.Helper.isVampire(e) || e.getMobType() == net.minecraft.world.entity.MobType.UNDEAD)
            )) {
                net.minecraft.world.phys.Vec3 away = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
                if (away.lengthSqr() > 1.0E-4) {
                    net.minecraft.world.phys.Vec3 push = away.normalize().scale(strength).add(0.0, 0.35, 0.0);
                    target.setDeltaMovement(target.getDeltaMovement().add(push));
                    target.hurtMarked = true;
                }
            }
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                player.getX(), player.getY() + 1.1, player.getZ(), 28, range * 0.25, 0.4, range * 0.25, 0.08);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0F, 1.3F);
            player.getCooldowns().addCooldown(crucifix, cooldown);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLivingHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
            net.minecraft.world.entity.EquipmentSlot.HEAD,
            net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS,
            net.minecraft.world.entity.EquipmentSlot.FEET
        }) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!armor.isEmpty() && armor.isDamageableItem() && armor.getMaxDamage() - armor.getDamageValue() <= 2) {
                ItemStack shattered = com.never_albert.vampirismadditions.item.ShatteredArmorItem.shatter(armor);
                player.setItemSlot(slot, ItemStack.EMPTY);
                if (!player.getInventory().add(shattered)) {
                    player.drop(shattered, false);
                }
                player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0F, 0.7F);
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.vampirism_additions.armor_shattered")
                    .withStyle(net.minecraft.ChatFormatting.RED), true);
            }
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(net.minecraftforge.event.AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (!left.is(com.never_albert.vampirismadditions.registry.ModItems.SHATTERED_ARMOR.get())) return;
        if (!com.never_albert.vampirismadditions.item.ShatteredArmorItem.isValidRepairMaterial(left, right)) return;
        ItemStack repaired = com.never_albert.vampirismadditions.item.ShatteredArmorItem.repair(left);
        if (!repaired.isEmpty()) {
            event.setOutput(repaired);
            event.setCost(3);
            event.setMaterialCost(1);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow
            && arrow.getOwner() instanceof net.minecraft.world.entity.LivingEntity shooter) {
            int lvl = Math.max(
                net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    com.never_albert.vampirismadditions.registry.ModEnchantments.PRECISION.get(), shooter.getMainHandItem()),
                net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(
                    com.never_albert.vampirismadditions.registry.ModEnchantments.PRECISION.get(), shooter.getOffhandItem())
            );
            if (lvl > 0) {
                double speed = arrow.getDeltaMovement().length() * (1.0D + 0.18D * lvl);
                net.minecraft.world.phys.Vec3 look = shooter.getLookAngle().normalize();
                arrow.setDeltaMovement(look.scale(speed));
                arrow.hurtMarked = true;
                if (lvl >= 3) {
                    arrow.setNoGravity(true);
                }
            }
        }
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
                    var speedAttr = minion.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                    if (speedAttr != null && speedAttr.getModifier(BARON_MINION_SPEED_UUID) == null) {
                        speedAttr.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                            BARON_MINION_SPEED_UUID, "Baron Minion Speed", 0.38D,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL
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
        boolean isMaxHunter = de.teamlapen.vampirism.entity.player.hunter.HunterPlayer.getOpt(player)
            .map(hp -> hp.getLevel() >= 14).orElse(false);
        if (isMaxHunter) {
            if (!event.getLevel().isClientSide()) {
                boolean marshall = com.never_albert.vampirismadditions.capability.KingProvider.get(player)
                    .map(com.never_albert.vampirismadditions.capability.KingData::isMarshall).orElse(false);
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
    public static void onLivingChangeTarget(net.minecraftforge.event.entity.living.LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof de.teamlapen.vampirism.entity.vampire.VampireBaronEntity baron)) return;
        net.minecraft.world.entity.LivingEntity target = event.getNewTarget();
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
    public static void onLevelTickHeritage(net.minecraftforge.event.TickEvent.LevelTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && event.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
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
    }

    @SubscribeEvent
    public static void onPlayerDeathHeritage(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            com.never_albert.vampirismadditions.heritage.HeritageManager.cancelPendingTransition(sp);
        }
    }

    @Mod.EventBusSubscriber(modid = VampirismAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
            event.register(BatWingsData.class);
            event.register(com.never_albert.vampirismadditions.capability.KingData.class);
        }
    }
}
