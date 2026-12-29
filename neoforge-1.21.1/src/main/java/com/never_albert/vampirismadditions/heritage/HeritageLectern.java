package com.never_albert.vampirismadditions.heritage;

import com.never_albert.vampirismadditions.item.HeritageBookItem;
import com.never_albert.vampirismadditions.network.ModNetwork;
import com.never_albert.vampirismadditions.registry.ModItems;
import de.teamlapen.vampirism.util.Helper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Backport of Vampirism 2.0 HeritageLectern (NeoForge 1.21.1).
 * Handles reading/taking Heritage Books on vanilla lecterns and running away from one's heritage
 * with an Oblivion Potion.
 */
public final class HeritageLectern {
    private static final Map<UUID, GlobalPos> TAKEABLE_LECTERNS = new HashMap<>();

    private HeritageLectern() {}

    public static void read(ServerPlayer player, BlockPos pos) {
        forget(player);
        if (!player.canInteractWithBlock(pos, 1.0)) return;
        getReadableLectern(player, pos).ifPresent(lectern -> {
            if (isHoldingOblivionPotion(player)) {
                if (canRunAway(player, lectern.getBook())) {
                    ModNetwork.sendConfirmRunAway(player, pos);
                } else {
                    player.displayClientMessage(Component.translatable("message.vampirism_additions.heritage_run_away.requirements"), true);
                }
                return;
            }
            ModNetwork.sendOpenLecternHeritage(player, pos, false);
            player.awardStat(Stats.INTERACT_WITH_LECTERN);
            HeritageLibrary.onBookRead(player.serverLevel(), pos);
        });
    }

    public static boolean tryOpen(Level level, BlockPos pos, Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)
            || !(level.getBlockEntity(pos) instanceof LecternBlockEntity lectern)
            || !lectern.getBook().is(ModItems.HERITAGE_BOOK.get())) {
            return false;
        }
        if (isHoldingOblivionPotion(serverPlayer)) {
            return true;
        }
        TAKEABLE_LECTERNS.put(serverPlayer.getUUID(), GlobalPos.of(level.dimension(), pos));
        ModNetwork.sendOpenLecternHeritage(serverPlayer, pos, true);
        return true;
    }

    public static void forget(Player player) {
        TAKEABLE_LECTERNS.remove(player.getUUID());
    }

    public static boolean shouldRejectPlacement(ItemStack stack) {
        return stack.is(ModItems.HERITAGE_BOOK.get()) && HeritageBookItem.getTargetName(stack) == null;
    }

    public static Optional<LecternBlockEntity> getReadableLectern(ServerPlayer player, BlockPos pos) {
        if (!player.canInteractWithBlock(pos, 4.0)) return Optional.empty();
        if (player.level().getBlockEntity(pos) instanceof LecternBlockEntity lectern
            && lectern.getBook().is(ModItems.HERITAGE_BOOK.get())
            && Container.stillValidBlockEntity(lectern, player)) {
            return Optional.of(lectern);
        }
        return Optional.empty();
    }

    public static void takeBook(ServerPlayer player, BlockPos pos) {
        if (!GlobalPos.of(player.level().dimension(), pos).equals(TAKEABLE_LECTERNS.get(player.getUUID()))) {
            return;
        }
        getReadableLectern(player, pos).ifPresent(lectern -> {
            forget(player);
            var menu = lectern.createMenu(0, player.getInventory(), player);
            if (menu != null) {
                menu.clickMenuButton(player, LecternMenu.BUTTON_TAKE_BOOK);
            }
        });
    }

    public static void runAway(ServerPlayer player, BlockPos pos) {
        if (!isHoldingOblivionPotion(player)) return;
        ItemStack potion = player.getMainHandItem();
        getReadableLectern(player, pos)
            .filter(lectern -> canRunAway(player, lectern.getBook()))
            .ifPresent(lectern -> {
                if (!player.getAbilities().instabuild) {
                    potion.shrink(1);
                }
                HeritageManager.runAwayFromHeritage(player);
                HeritageLibrary.startRunAway(player.serverLevel(), pos, player);
            });
    }

    private static boolean canRunAway(ServerPlayer player, ItemStack book) {
        return Helper.isVampire(player)
            && HeritageManager.getMembership(player).isPresent()
            && HeritageBookItem.isResearched(book)
            && player.getGameProfile().getName().equalsIgnoreCase(HeritageBookItem.getTargetName(book));
    }

    private static boolean isHoldingOblivionPotion(ServerPlayer player) {
        return player.getMainHandItem().is(de.teamlapen.vampirism.core.ModItems.OBLIVION_POTION.get());
    }
}
