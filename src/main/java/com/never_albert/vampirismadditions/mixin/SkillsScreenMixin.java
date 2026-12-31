package com.never_albert.vampirismadditions.mixin;

import com.never_albert.vampirismadditions.capability.KingProvider;
import com.never_albert.vampirismadditions.registry.ModSkills;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.SkillType;
import de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen;
import de.teamlapen.vampirism.client.gui.screens.skills.SkillsTabScreen;
import de.teamlapen.vampirism.core.ModItems;
import de.teamlapen.vampirism.entity.player.skills.SkillNode;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = SkillsScreen.class, remap = false)
public abstract class SkillsScreenMixin extends Screen {
    @Shadow
    @Final
    private List<SkillsTabScreen> tabs;

    @Shadow
    @Final
    private IFactionPlayer<?> factionPlayer;

    protected SkillsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"), remap = true)
    private void vampirismAdditions$addKingTab(CallbackInfo ci) {
        if (this.minecraft == null || this.minecraft.player == null || this.factionPlayer == null) return;
        if (this.factionPlayer.getFaction() == VReference.HUNTER_FACTION) {
            if (!KingProvider.getOrDefault(this.minecraft.player).isMarshall()) return;
            SkillNode root = new SkillNode(
                VReference.HUNTER_FACTION,
                ModSkills.MARSHALL_ROOT.get(),
                SkillType.LORD
            );
            new SkillNode(
                new ResourceLocation("vampirism_additions", "marshall_master_alchemist"),
                root,
                new ISkill<?>[]{ModSkills.MASTER_ALCHEMIST.get()}
            );
            new SkillNode(
                new ResourceLocation("vampirism_additions", "marshall_ultimate_brewer"),
                root,
                new ISkill<?>[]{ModSkills.ULTIMATE_BREWER.get()}
            );
            this.tabs.add(new SkillsTabScreen(
                this.minecraft,
                (SkillsScreen) (Object) this,
                this.tabs.size(),
                new ItemStack(ModItems.STAKE.get()),
                root,
                this.factionPlayer.getSkillHandler(),
                Component.translatable("gui.vampirism_additions.skills.marshall")
            ));
            return;
        }
        if (this.factionPlayer.getFaction() != VReference.VAMPIRE_FACTION) return;
        if (!KingProvider.getOrDefault(this.minecraft.player).isKing()) return;

        SkillNode root = new SkillNode(
            VReference.VAMPIRE_FACTION,
            ModSkills.KING_ROOT.get(),
            SkillType.LORD
        );
        new SkillNode(
            new ResourceLocation("vampirism_additions", "king_mist"),
            root,
            new ISkill<?>[]{ModSkills.MIST.get()}
        );
        new SkillNode(
            new ResourceLocation("vampirism_additions", "king_aura_of_darkness"),
            root,
            new ISkill<?>[]{ModSkills.AURA_OF_DARKNESS.get()}
        );

        this.tabs.add(new SkillsTabScreen(
            this.minecraft,
            (SkillsScreen) (Object) this,
            this.tabs.size(),
            new ItemStack(ModItems.VAMPIRE_CLOTHING_HAT.get()),
            root,
            this.factionPlayer.getSkillHandler(),
            Component.translatable("gui.vampirism_additions.skills.king")
        ));
    }
}
