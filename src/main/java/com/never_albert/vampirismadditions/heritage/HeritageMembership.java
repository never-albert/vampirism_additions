package com.never_albert.vampirismadditions.heritage;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public record HeritageMembership(
    UUID heritageId,
    HeritageOrigin origin,
    @Nullable UUID parentPlayerId,
    @Nullable String namedNpc,
    @Nullable String parentNpcId
) {}
