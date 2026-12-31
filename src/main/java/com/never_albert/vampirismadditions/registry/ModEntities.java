package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.entity.dracula.BloodProjectileEntity;
import com.never_albert.vampirismadditions.entity.dracula.DraculaEntity;
import com.never_albert.vampirismadditions.entity.dracula.FlyingNeedleEntity;
import com.never_albert.vampirismadditions.entity.dracula.FlyingSwordEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, VampirismAdditions.MOD_ID);

    public static final ResourceKey<DamageType> FLYING_SWORD_DAMAGE = ResourceKey.create(
        Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "flying_sword")
    );

    public static final ResourceKey<DamageType> FLYING_NEEDLE_DAMAGE = ResourceKey.create(
        Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(VampirismAdditions.MOD_ID, "flying_needle")
    );

    public static final RegistryObject<EntityType<DraculaEntity>> DRACULA =
        ENTITY_TYPES.register("dracula", () -> EntityType.Builder.<DraculaEntity>of(DraculaEntity::new, MobCategory.MONSTER)
            .sized(0.6F, 2.8F)
            .clientTrackingRange(10)
            .build("dracula"));

    public static final RegistryObject<EntityType<FlyingSwordEntity>> FLYING_SWORD =
        ENTITY_TYPES.register("flying_sword", () -> EntityType.Builder.<FlyingSwordEntity>of(FlyingSwordEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .fireImmune()
            .noSummon()
            .clientTrackingRange(8)
            .updateInterval(1)
            .build("flying_sword"));

    public static final RegistryObject<EntityType<FlyingNeedleEntity>> FLYING_NEEDLE =
        ENTITY_TYPES.register("flying_needle", () -> EntityType.Builder.<FlyingNeedleEntity>of(FlyingNeedleEntity::new, MobCategory.MISC)
            .sized(0.3F, 0.3F)
            .fireImmune()
            .noSummon()
            .clientTrackingRange(8)
            .updateInterval(1)
            .build("flying_needle"));

    public static final RegistryObject<EntityType<BloodProjectileEntity>> BLOOD_PROJECTILE =
        ENTITY_TYPES.register("blood_projectile", () -> EntityType.Builder.<BloodProjectileEntity>of(BloodProjectileEntity::new, MobCategory.MISC)
            .sized(0.6F, 0.6F)
            .fireImmune()
            .noSummon()
            .clientTrackingRange(8)
            .updateInterval(1)
            .build("blood_projectile"));

    public static final RegistryObject<EntityType<com.never_albert.vampirismadditions.entity.GhostEntity>> GHOST =
        ENTITY_TYPES.register("ghost", () -> EntityType.Builder.<com.never_albert.vampirismadditions.entity.GhostEntity>of(
                com.never_albert.vampirismadditions.entity.GhostEntity::new, MobCategory.MONSTER)
            .sized(0.7F, 1.9F)
            .clientTrackingRange(8)
            .build("ghost"));

    public static final RegistryObject<EntityType<com.never_albert.vampirismadditions.entity.WerewolfHunterEntity>> WEREWOLF_HUNTER =
        ENTITY_TYPES.register("werewolf_hunter", () -> EntityType.Builder.<com.never_albert.vampirismadditions.entity.WerewolfHunterEntity>of(
                com.never_albert.vampirismadditions.entity.WerewolfHunterEntity::new, MobCategory.CREATURE)
            .sized(0.6F, 1.95F)
            .clientTrackingRange(8)
            .build("werewolf_hunter"));

    public static final RegistryObject<EntityType<com.never_albert.vampirismadditions.sit.SitEntity>> SIT =
        ENTITY_TYPES.register("sit", () -> EntityType.Builder.<com.never_albert.vampirismadditions.sit.SitEntity>of(
                com.never_albert.vampirismadditions.sit.SitEntity::new, MobCategory.MISC)
            .sized(0.001F, 0.001F)
            .noSummon()
            .clientTrackingRange(4)
            .updateInterval(20)
            .build("sit"));

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(ModEntities::onRegisterAttributes);
        modEventBus.addListener(ModEntities::onRegisterSpawnPlacements);
    }

    private static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(DRACULA.get(), DraculaEntity.createAttributes().build());
        event.put(GHOST.get(), com.never_albert.vampirismadditions.entity.GhostEntity.createAttributes().build());
        event.put(WEREWOLF_HUNTER.get(), com.never_albert.vampirismadditions.entity.WerewolfHunterEntity.createAttributes().build());
    }

    private static void onRegisterSpawnPlacements(net.minecraftforge.event.entity.SpawnPlacementRegisterEvent event) {
        event.register(
            GHOST.get(),
            net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            com.never_albert.vampirismadditions.entity.GhostEntity::checkGhostSpawnRules,
            net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE
        );
        event.register(
            WEREWOLF_HUNTER.get(),
            net.minecraft.world.entity.SpawnPlacements.Type.ON_GROUND,
            net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            com.never_albert.vampirismadditions.entity.WerewolfHunterEntity::checkHunterSpawnRules,
            net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE
        );
    }
}
