package com.never_albert.vampirismadditions.registry;

import com.never_albert.vampirismadditions.VampirismAdditions;
import com.never_albert.vampirismadditions.capability.BatWingsData;
import com.never_albert.vampirismadditions.capability.FaceCustomizationData;
import com.never_albert.vampirismadditions.capability.KingData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, VampirismAdditions.MOD_ID);

    public static final Supplier<AttachmentType<BatWingsData>> BAT_WINGS = ATTACHMENTS.register(
        "bat_wings",
        () -> AttachmentType.serializable(BatWingsData::new).copyOnDeath().build()
    );

    public static final Supplier<AttachmentType<FaceCustomizationData>> FACE_CUSTOMIZATION = ATTACHMENTS.register(
        "face_customization",
        () -> AttachmentType.serializable(FaceCustomizationData::new).copyOnDeath().build()
    );

    public static final Supplier<AttachmentType<KingData>> KING_DATA = ATTACHMENTS.register(
        "king_data",
        () -> AttachmentType.serializable(KingData::new).copyOnDeath().build()
    );

    public static BatWingsData getBatWings(Player player) {
        return player.getData(BAT_WINGS);
    }

    public static FaceCustomizationData getFaceCustomization(Player player) {
        return player.getData(FACE_CUSTOMIZATION);
    }

    public static KingData getKingData(Player player) {
        return player.getData(KING_DATA);
    }

    public static void register(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
    }
}
