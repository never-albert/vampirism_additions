package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.registry.ModMinionTasks;
import de.teamlapen.vampirism.api.entity.minion.IMinionTask;
import de.teamlapen.vampirism.entity.minion.HunterMinionEntity;
import de.teamlapen.vampirism.entity.minion.VampireMinionEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Exposes our 5 Vampirism 2.0 specialized minion collection tasks (wood, ores, fish, plants, mob loot)
 * in both Vampire and Hunter minion task lists (NeoForge 1.21.1).
 */
@Mixin(value = {VampireMinionEntity.class, HunterMinionEntity.class}, remap = false)
public abstract class MinionTasksExposeMixin {
    @Inject(method = "getAvailableTasks()Ljava/util/List;", at = @At("RETURN"), cancellable = true)
    private void vampirismAdditions$appendSpecializedCollectTasks(CallbackInfoReturnable<List<IMinionTask<?, ?>>> cir) {
        List<IMinionTask<?, ?>> list = new ArrayList<>(cir.getReturnValue());
        list.add(ModMinionTasks.COLLECT_WOOD.get());
        list.add(ModMinionTasks.COLLECT_ORES.get());
        list.add(ModMinionTasks.COLLECT_FISH.get());
        list.add(ModMinionTasks.COLLECT_PLANTS.get());
        list.add(ModMinionTasks.COLLECT_MOB_LOOT.get());
        cir.setReturnValue(list);
    }
}
