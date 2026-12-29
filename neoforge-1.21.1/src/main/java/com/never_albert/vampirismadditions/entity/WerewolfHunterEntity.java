package com.never_albert.vampirismadditions.entity;

import com.never_albert.vampirismadditions.item.MoonPearlItem;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.factions.IFaction;
import de.teamlapen.vampirism.api.entity.hunter.IHunterMob;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Specialized Werewolf Hunter inspired by Howling Moon 1.12.2 (NeoForge 1.21.1).
 * Wields a Silver Sword (when Werewolves is installed), deals bonus silver damage & applies
 * Silver/Weakness against werewolves, reveals hidden werewolves in combat, and rarely drops a Moon Pearl.
 */
public class WerewolfHunterEntity extends PathfinderMob implements IHunterMob {
    private static final ResourceLocation WEREWOLF_SILVER_SWORD_ID = ResourceLocation.fromNamespaceAndPath("werewolves", "silver_sword");
    private static final ResourceLocation WEREWOLF_SILVER_EFFECT_ID = ResourceLocation.fromNamespaceAndPath("werewolves", "silver");

    public WerewolfHunterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 12;
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 38.0D)
            .add(Attributes.ATTACK_DAMAGE, 6.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.31D)
            .add(Attributes.ARMOR, 6.0D)
            .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                LivingEntity attacker = WerewolfHunterEntity.this.getLastHurtByMob();
                if (attacker != null && Helper.isHunter(attacker)) {
                    return false;
                }
                return super.canUse();
            }
        });
        // Primary specialization: hunt werewolves only (neutral to vampires)
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
            target -> target != this && target.isAlive() && MoonPearlItem.isWerewolf(target)));
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                                  @NotNull MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        if (!net.neoforged.fml.ModList.get().isLoaded("werewolves")) {
            notifyMissingWerewolves(level);
            this.discard();
            return spawnGroupData;
        }
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        Item sword = BuiltInRegistries.ITEM.getOptional(WEREWOLF_SILVER_SWORD_ID).orElse(Items.IRON_SWORD);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(sword));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.04F);
        if (this.random.nextFloat() < 0.25F) {
            this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.MOON_PEARL.get()));
            this.setDropChance(EquipmentSlot.OFFHAND, 0.0F); // Drops controlled strictly by loot table
        }
        return data;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide && this.tickCount % 60 == 0) {
            LivingEntity target = this.getTarget();
            if (target != null && target.isAlive() && MoonPearlItem.isWerewolf(target) && this.distanceToSqr(target) <= 256.0D) {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, true, false, true));
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.GLOW, target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                        6, 0.3D, 0.4D, 0.3D, 0.02D);
                }
            }
        }
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && MoonPearlItem.isWerewolf(living)) {
            // Specialized anti-werewolf silver strike (+60% bonus magic/silver damage & silver debuff)
            float bonus = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.6D);
            living.invulnerableTime = 0;
            living.hurt(this.damageSources().mobAttack(this), bonus);
            BuiltInRegistries.MOB_EFFECT.getHolder(WEREWOLF_SILVER_EFFECT_ID).ifPresent(
                silver -> living.addEffect(new MobEffectInstance(silver, 100, 1))
            );
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CRIT, living.getX(), living.getY() + living.getBbHeight() * 0.5D, living.getZ(),
                    10, 0.3D, 0.35D, 0.3D, 0.1D);
            }
        }
        return hit;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && !net.neoforged.fml.ModList.get().isLoaded("werewolves")) {
            if (this.level() instanceof ServerLevel sl) {
                notifyMissingWerewolves(sl);
            }
            this.discard();
            return;
        }
        super.tick();
    }

    private void notifyMissingWerewolves(ServerLevelAccessor level) {
        net.minecraft.network.chat.Component msg = net.minecraft.network.chat.Component
            .translatable("message.vampirism_additions.werewolf_hunter.requires_werewolves")
            .withStyle(net.minecraft.ChatFormatting.RED);
        for (Player p : level.players()) {
            if (p.distanceToSqr(this) <= 4096.0D) {
                p.displayClientMessage(msg, true);
            }
        }
    }

    public static boolean checkHunterSpawnRules(EntityType<WerewolfHunterEntity> type, ServerLevelAccessor level,
                                                MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!net.neoforged.fml.ModList.get().isLoaded("werewolves")) {
            return false;
        }
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) {
            return true;
        }
        return level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), type)
            && level.canSeeSky(pos);
    }

    @Override
    public @NotNull LivingEntity getRepresentingEntity() {
        return this;
    }

    @Override
    public @NotNull IFaction<?> getFaction() {
        return VReference.HUNTER_FACTION;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }
}
