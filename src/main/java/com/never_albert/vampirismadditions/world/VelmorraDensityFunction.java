package com.never_albert.vampirismadditions.world;

import com.mojang.serialization.Codec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Exact port of Vampirism 2.0.0 VelmorraDensityFunction.
 */
public class VelmorraDensityFunction implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<VelmorraDensityFunction> CODEC =
        KeyDispatchDataCodec.of(Codec.unit(new VelmorraDensityFunction(0L)));

    private static final int FLAT_HALF_SIZE = 135;
    private static final int TRANSITION_SIZE = 32;
    private static final float ISLAND_SCALE = 1.5F;

    @SuppressWarnings("unused")
    private final SimplexNoise islandNoise;

    public VelmorraDensityFunction(long seed) {
        RandomSource randomSource = new LegacyRandomSource(seed);
        randomSource.consumeCount(45745);
        this.islandNoise = new SimplexNoise(randomSource);
    }

    private static float getHeightValue(int x, int z) {
        int blockX = x * 8;
        int blockZ = z * 8;

        int distFromEdgeX = Math.abs(blockX) - FLAT_HALF_SIZE;
        int distFromEdgeZ = Math.abs(blockZ) - FLAT_HALF_SIZE;
        int distFromEdge = Math.max(distFromEdgeX, distFromEdgeZ);

        float flatHeight = 150.0F;
        float distance = Mth.sqrt((float) (x * x + z * z));
        float scaledDistance = distance / ISLAND_SCALE;
        float naturalHeight = flatHeight - scaledDistance * 4.0F;
        naturalHeight = Mth.clamp(naturalHeight, -100.0F, flatHeight);

        if (distFromEdge <= 0) {
            return flatHeight;
        } else if (distFromEdge < TRANSITION_SIZE) {
            float t = (float) distFromEdge / TRANSITION_SIZE;
            float smoothT = t * t * (3.0F - 2.0F * t);
            return Mth.lerp(smoothT, flatHeight, naturalHeight);
        } else {
            return naturalHeight;
        }
    }

    @Override
    public double compute(FunctionContext context) {
        return ((double) getHeightValue(context.blockX() / 8, context.blockZ() / 8) - 8.0D) / 128.0D;
    }

    @Override
    public double minValue() {
        return -0.84375D;
    }

    @Override
    public double maxValue() {
        return 0.8625D;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
