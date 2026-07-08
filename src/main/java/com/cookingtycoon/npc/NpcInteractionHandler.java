package com.cookingtycoon.npc;

import com.cookingtycoon.CookingTycoonMod;
import com.cookingtycoon.cook.CookScreenHandler;
import com.cookingtycoon.shop.ShopScreenHandler;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class NpcInteractionHandler {

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide()) return InteractionResult.PASS;
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

            if (entity.entityTags().contains(NpcTags.COOK)) {
                openCook(serverPlayer);
                return InteractionResult.SUCCESS;
            }
            if (entity.entityTags().contains(NpcTags.SHOP)) {
                openShop(serverPlayer);
                return InteractionResult.SUCCESS;
            }
            if (entity.entityTags().contains(NpcTags.CUSTOMER) && world instanceof ServerLevel serverLevel) {
                ItemStack held = serverPlayer.getItemInHand(hand);
                if (!held.isEmpty()
                        && CookingTycoonMod.getCustomerManager().tryServe(serverLevel, serverPlayer, held)) {
                    held.shrink(1);
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });
    }

    private static void openCook(ServerPlayer player) {
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.literal("요리사");
            }

            @Nullable
            @Override
            public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player p) {
                return new CookScreenHandler(syncId, inv);
            }
        });
    }

    private static void openShop(ServerPlayer player) {
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.literal("재료 상점");
            }

            @Nullable
            @Override
            public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player p) {
                return new ShopScreenHandler(syncId, inv);
            }
        });
    }
}
