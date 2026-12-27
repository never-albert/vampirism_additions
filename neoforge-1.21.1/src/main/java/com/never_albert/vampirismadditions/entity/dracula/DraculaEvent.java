package com.never_albert.vampirismadditions.entity.dracula;

import java.util.UUID;

public class DraculaEvent {
    private final UUID id;
    protected float percentage;
    protected FightStage stage;
    protected boolean invulnerable;

    public DraculaEvent(UUID id, float percentage, FightStage stage, boolean invulnerable) {
        this.id = id;
        this.percentage = percentage;
        this.stage = stage;
        this.invulnerable = invulnerable;
    }

    public UUID id() {
        return this.id;
    }

    public void setPercentage(float percentage) {
        this.percentage = percentage;
    }

    public float getPercentage() {
        return this.percentage;
    }

    public void setStage(FightStage stage) {
        this.stage = stage;
    }

    public FightStage getStage() {
        return this.stage;
    }

    public void setInvulnerable(boolean invulnerable) {
        this.invulnerable = invulnerable;
    }

    public boolean isInvulnerable() {
        return this.invulnerable;
    }
}
