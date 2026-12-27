package com.never_albert.vampirismadditions.capability;

import com.never_albert.vampirismadditions.mixin.AnimationStateAccessor;
import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.entity.player.vampire.VampirePlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Vampirism 2.0.0 DraculaPlayer wings state machine & swing physics.
 */
public class BatWingsData {
    public static final float GROW_SECONDS = 0.6F;
    public static final int GROW_TICKS = (int) (GROW_SECONDS * 20.0F);
    public static final float GROW_SPEED = 1.0F;

    public enum WingsState {
        CLOSED,
        OPENING,
        OPEN,
        FLYING,
        CLOSING
    }

    private boolean wingsEnabled = true;
    private WingStyle wingStyle = WingStyle.GOTHIC;
    private WingsState wingsState = WingsState.CLOSED;
    private boolean wingsRebornFlying = false;
    private int prevTimeFlying = 0;
    private int timeFlying = 0;
    private int growTicks = 0;
    private int growStartTick = Integer.MIN_VALUE;
    private int flyStartTick = Integer.MIN_VALUE;
    private int flapCooldown = 0;

    public final AnimationState flyAnimationState = new AnimationState();
    public final AnimationState growAnimationState = new AnimationState();

    public boolean isWingsEnabled() {
        return wingsEnabled;
    }

    public void setWingsEnabled(boolean wingsEnabled) {
        this.wingsEnabled = wingsEnabled;
        if (!wingsEnabled) {
            this.wingsState = WingsState.CLOSED;
            this.wingsRebornFlying = false;
            this.timeFlying = 0;
            this.prevTimeFlying = 0;
            this.flyAnimationState.stop();
            this.growAnimationState.stop();
            this.growStartTick = Integer.MIN_VALUE;
            this.flyStartTick = Integer.MIN_VALUE;
        }
    }

    public WingStyle getWingStyle() {
        return wingStyle;
    }

    public void setWingStyle(WingStyle style) {
        if (style == null) return;
        if (this.wingStyle != style) {
            this.wingStyle = style;
            this.wingsRebornFlying = false;
            this.timeFlying = 0;
            this.prevTimeFlying = 0;
        }
    }

    public boolean isWingsRebornFlying() {
        return wingsRebornFlying;
    }

    public int getTimeFlying() {
        return timeFlying;
    }

    public void setWingsRebornFlying(boolean flying) {
        this.wingsRebornFlying = flying;
    }

    public float getFlyingAmount(float partialTick) {
        float t = Mth.clamp(Mth.lerp(partialTick, this.prevTimeFlying, this.timeFlying) / 20.0F, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    public void setWingsRebornFlight(Player player, boolean next) {
        if (next && (!this.wingStyle.isWingsReborn() || !wingsFunctionalOpen() || !canUseWings(player) || player.isInWater())) {
            this.wingsRebornFlying = false;
            return;
        }
        if (this.wingsRebornFlying == next) return;
        this.wingsRebornFlying = next;
        if (next) {
            setWingsState(WingsState.FLYING, player.tickCount);
            if (player.isEffectiveAi()) {
                Vec3 look = player.getLookAngle();
                Vec3 mot = player.getDeltaMovement();
                if (player.onGround()) {
                    player.setDeltaMovement(
                        mot.x + look.x * 0.35D,
                        Math.max(mot.y, 0.52D),
                        mot.z + look.z * 0.35D
                    );
                } else {
                    player.setDeltaMovement(
                        mot.x + look.x * 0.25D,
                        Math.max(mot.y + 0.25D, 0.28D),
                        mot.z + look.z * 0.25D
                    );
                }
            }
            if (!player.level().isClientSide) {
                player.level().playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.ENDER_DRAGON_FLAP,
                    SoundSource.PLAYERS,
                    0.7F,
                    0.95F + player.getRandom().nextFloat() * 0.2F
                );
            }
        } else {
            if (wingsFunctionalOpen()) {
                setWingsState(WingsState.OPEN, player.tickCount);
            }
        }
    }

    public void toggleWingsRebornFlight(Player player) {
        setWingsRebornFlight(player, !this.wingsRebornFlying);
    }

    public int getFlyStartTick() {
        return this.flyStartTick;
    }

    public WingsState getWingsState() {
        return wingsState;
    }

    public boolean wingsFunctionalOpen() {
        return wingsEnabled && (wingsState == WingsState.OPENING || wingsState == WingsState.OPEN || wingsState == WingsState.FLYING);
    }

    public void setWingsState(WingsState state, int tickCount) {
        if (this.wingsState == state) return;
        if (state == WingsState.CLOSING && this.wingsState == WingsState.CLOSED) return;
        if (state == WingsState.OPENING && this.wingsState == WingsState.OPEN) return;

        this.wingsState = state;
        this.growTicks = 0;
        switch (state) {
            case OPEN -> {
                this.flyStartTick = tickCount;
                this.flyAnimationState.start(tickCount);
                this.growAnimationState.stop();
                this.growStartTick = Integer.MIN_VALUE;
            }
            case FLYING -> {
                this.growAnimationState.stop();
                this.growStartTick = Integer.MIN_VALUE;
                if (!this.flyAnimationState.isStarted()) {
                    this.flyStartTick = tickCount;
                    this.flyAnimationState.start(tickCount);
                }
            }
            case CLOSED -> {
                this.flyAnimationState.stop();
                this.growAnimationState.stop();
                this.growStartTick = Integer.MIN_VALUE;
                this.flyStartTick = Integer.MIN_VALUE;
            }
            case OPENING, CLOSING -> {
                int startTicks = tickCount;
                if (this.growAnimationState.isStarted() && this.growStartTick != Integer.MIN_VALUE) {
                    int elapsed = tickCount - this.growStartTick;
                    if (elapsed < GROW_TICKS) {
                        startTicks -= GROW_TICKS - elapsed;
                    }
                }
                this.growStartTick = startTicks;
                this.growAnimationState.start(startTicks);
                this.flyAnimationState.stop();
            }
        }
    }

    public static boolean hasSkill(Player player) {
        return VampirePlayer.getOpt(player)
            .map(v -> v.getLevel() > 0 && v.getSkillHandler().isSkillEnabled(ModSkills.BAT_WINGS.get()))
            .orElse(false);
    }

    public boolean canUseWings(Player player) {
        return wingsEnabled
            && hasSkill(player)
            && !player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
            && !player.isSpectator();
    }

    public boolean openWings(Player player) {
        if (!canUseWings(player)) return false;
        if (this.wingStyle.isWingsReborn()) {
            setWingsState(WingsState.OPEN, player.tickCount);
        } else {
            setWingsState(WingsState.OPENING, player.tickCount);
            if (!player.onGround() && !player.isInWater() && !player.horizontalCollision) {
                player.startFallFlying();
            }
        }
        return true;
    }

    public void closeWings(Player player, boolean force) {
        this.wingsRebornFlying = false;
        this.timeFlying = 0;
        this.prevTimeFlying = 0;
        setWingsState((force || this.wingStyle.isWingsReborn()) ? WingsState.CLOSED : WingsState.CLOSING, player.tickCount);
    }

    public void toggleWings(Player player) {
        if (!canUseWings(player)) {
            if (wingsState != WingsState.CLOSED) {
                closeWings(player, true);
            }
            return;
        }
        switch (this.wingsState) {
            case OPENING, OPEN, FLYING -> closeWings(player, false);
            case CLOSING, CLOSED -> openWings(player);
        }
    }

    public void swingWings(Player player) {
        if (this.wingStyle.isWingsReborn() || !wingsFunctionalOpen() || !canUseWings(player) || player.isInWater() || this.flapCooldown > 0) {
            return;
        }
        if (!player.isFallFlying()) {
            if (player.onGround() || player.horizontalCollision) {
                return;
            }
            player.startFallFlying();
            setWingsState(WingsState.FLYING, player.tickCount);
        }
        this.flapCooldown = 8;
        Vec3 deltaMovement = player.getDeltaMovement();
        Vec3 newDeltaMovement;
        if (player.horizontalCollision) {
            newDeltaMovement = new Vec3(deltaMovement.x * 0.25D, Math.max(deltaMovement.y, 0.28D), deltaMovement.z * 0.25D);
        } else {
            Vec3 lookAngle = player.getLookAngle();
            double speed = deltaMovement.lengthSqr();
            double speedMultiplier = Mth.clamp(speed, 0.25D, 1.0D);

            newDeltaMovement = deltaMovement.add(
                new Vec3(
                    lookAngle.x * 0.1D + (lookAngle.x * 1.5D - deltaMovement.x) * 0.5D,
                    lookAngle.y * 0.1D + (lookAngle.y * 1.5D - deltaMovement.y) * 0.5D,
                    lookAngle.z * 0.1D + (lookAngle.z * 1.5D - deltaMovement.z) * 0.5D
                ).scale(speedMultiplier)
            ).add(0.0D, 0.15D, 0.0D);

            if (newDeltaMovement.lengthSqr() > 1.8D) {
                newDeltaMovement = newDeltaMovement.normalize().scale(Math.sqrt(1.8D));
            }
        }

        player.setDeltaMovement(newDeltaMovement);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        if (!player.level().isClientSide) {
            player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS,
                0.75F,
                0.9F + player.getRandom().nextFloat() * 0.2F
            );
        }
        if (this.flyAnimationState.isStarted()) {
            ((AnimationStateAccessor) (Object) this.flyAnimationState)
                .vampirismAdditionsSetAccumulatedTime(this.flyAnimationState.getAccumulatedTime() + 250L);
        }
    }

    public void tick(Player player) {
        if (this.flapCooldown > 0) {
            this.flapCooldown--;
        }
        if (!player.level().isClientSide && (!hasSkill(player) || !wingsEnabled)) {
            if (this.wingsState != WingsState.CLOSED) {
                closeWings(player, true);
            }
            return;
        }

        if (this.wingsState != WingsState.CLOSED && (player.onGround() || player.isInWater()) && player.isFallFlying()) {
            player.stopFallFlying();
        }

        if (this.wingStyle.isWingsReborn()) {
            this.prevTimeFlying = this.timeFlying;
            if (this.wingsRebornFlying) {
                if (!wingsFunctionalOpen() || !canUseWings(player) || player.isInWater()) {
                    this.wingsRebornFlying = false;
                    if (wingsFunctionalOpen()) {
                        setWingsState(WingsState.OPEN, player.tickCount);
                    }
                } else {
                    if (this.timeFlying < 20) {
                        this.timeFlying++;
                    }
                    if (player.isEffectiveAi()) {
                        float speed = (float) Mth.clampedLerp(0.042F, 0.085F, player.zza);
                        float absPitch = Math.abs(player.getXRot());
                        float elevationBoost = Mth.clamp((90.0F - absPitch) / 45.0F, 0.0F, 1.0F);
                        float pitch = -Mth.DEG_TO_RAD * (player.getXRot() - 30.0F * elevationBoost);
                        float yaw = -Mth.DEG_TO_RAD * player.getYRot() - Mth.PI;
                        float vxz = -Mth.cos(pitch);
                        float vy = Mth.sin(pitch);
                        float vz = Mth.cos(yaw);
                        float vx = Mth.sin(yaw);
                        Vec3 nextMot = player.getDeltaMovement().add(
                            vx * vxz * speed,
                            vy * speed + 0.068F * (player.getXRot() > 0.0F ? elevationBoost : 1.0D),
                            vz * vxz * speed
                        );
                        if (nextMot.y < 0.0D) {
                            nextMot = new Vec3(nextMot.x, nextMot.y * 0.9D, nextMot.z);
                        }
                        if (nextMot.lengthSqr() > 2.25D) {
                            nextMot = nextMot.normalize().scale(1.5D);
                        }
                        player.setDeltaMovement(nextMot);
                    }
                    player.fallDistance = 0.0F;
                    if (!player.level().isClientSide && player.tickCount % 14 == 0 && player.getDeltaMovement().y > -0.08D) {
                        player.level().playSound(
                            null,
                            player.getX(),
                            player.getY(),
                            player.getZ(),
                            SoundEvents.ENDER_DRAGON_FLAP,
                            SoundSource.PLAYERS,
                            0.45F,
                            0.95F + player.getRandom().nextFloat() * 0.2F
                        );
                    }
                }
            } else {
                if (this.timeFlying > 0) this.timeFlying--;
                if (wingsFunctionalOpen() && !player.isCrouching() && !player.isInWater() && player.getDeltaMovement().y < 0.0D) {
                    if (player.isEffectiveAi()) {
                        Vec3 mot = player.getDeltaMovement();
                        player.setDeltaMovement(mot.x, mot.y * 0.9D, mot.z);
                    }
                    player.fallDistance = 0.0F;
                }
            }
        } else {
            this.wingsRebornFlying = false;
            this.prevTimeFlying = 0;
            this.timeFlying = 0;
        }

        if (this.wingsState != WingsState.CLOSED) {
            this.growTicks++;
            switch (this.wingsState) {
                case OPENING -> {
                    if (this.growTicks > GROW_TICKS) {
                        setWingsState(WingsState.OPEN, player.tickCount);
                    }
                    if (!this.wingStyle.isWingsReborn() && player.isFallFlying()) {
                        setWingsState(WingsState.FLYING, player.tickCount);
                    }
                }
                case CLOSING -> {
                    if (this.growTicks > GROW_TICKS) {
                        setWingsState(WingsState.CLOSED, player.tickCount);
                    }
                }
                case OPEN -> {
                    if (this.wingStyle.isWingsReborn()) {
                        if (this.wingsRebornFlying) {
                            setWingsState(WingsState.FLYING, player.tickCount);
                        }
                    } else if (player.isFallFlying()) {
                        setWingsState(WingsState.FLYING, player.tickCount);
                    }
                }
                case FLYING -> {
                    if (this.wingStyle.isWingsReborn()) {
                        if (!this.wingsRebornFlying) {
                            setWingsState(WingsState.OPEN, player.tickCount);
                        }
                    } else if (!player.isFallFlying()) {
                        setWingsState(WingsState.OPEN, player.tickCount);
                    }
                }
                default -> {}
            }

            // Soften landing while the wings are functional
            if (wingsFunctionalOpen() && player.getDeltaMovement().y < 0.0D && !player.isCrouching()) {
                player.fallDistance = 0.0F;
            }
        }

        if (player.level().isClientSide) {
            switch (this.wingsState) {
                case OPENING, CLOSING -> {
                    if (!this.growAnimationState.isStarted()) {
                        this.growStartTick = player.tickCount;
                    }
                    this.growAnimationState.startIfStopped(player.tickCount);
                }
                case OPEN, FLYING -> {
                    if (!this.flyAnimationState.isStarted()) {
                        this.flyStartTick = player.tickCount;
                    }
                    this.flyAnimationState.startIfStopped(player.tickCount);
                }
                case CLOSED -> {
                    this.flyAnimationState.stop();
                    this.growAnimationState.stop();
                    this.growStartTick = Integer.MIN_VALUE;
                    this.flyStartTick = Integer.MIN_VALUE;
                }
            }
        }
    }

    public boolean isFlying() {
        return wingsState == WingsState.FLYING;
    }

    public void copyFrom(BatWingsData other) {
        this.wingsEnabled = other.wingsEnabled;
        this.wingStyle = other.wingStyle;
        this.wingsState = WingsState.CLOSED;
        this.wingsRebornFlying = false;
        this.timeFlying = 0;
        this.prevTimeFlying = 0;
        this.growTicks = 0;
        this.growStartTick = Integer.MIN_VALUE;
        this.flyStartTick = Integer.MIN_VALUE;
    }

    public CompoundTag saveNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("WingsEnabled", wingsEnabled);
        tag.putInt("WingStyle", wingStyle.ordinal());
        return tag;
    }

    public void loadNBT(CompoundTag tag) {
        this.wingsEnabled = !tag.contains("WingsEnabled") || tag.getBoolean("WingsEnabled");
        this.wingStyle = tag.contains("WingStyle") ? WingStyle.byOrdinal(tag.getInt("WingStyle")) : WingStyle.GOTHIC;
        this.wingsState = WingsState.CLOSED;
        this.growTicks = 0;
        this.growStartTick = Integer.MIN_VALUE;
        this.flyStartTick = Integer.MIN_VALUE;
    }
}
