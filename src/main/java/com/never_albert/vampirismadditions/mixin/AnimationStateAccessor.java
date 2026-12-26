package com.never_albert.vampirismadditions.mixin;

import net.minecraft.world.entity.AnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AnimationState.class)
public interface AnimationStateAccessor {
    @Accessor("accumulatedTime")
    void vampirismAdditionsSetAccumulatedTime(long value);
}
