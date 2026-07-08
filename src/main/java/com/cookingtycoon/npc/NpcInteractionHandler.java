package com.cookingtycoon.npc;

import com.cookingtycoon.cook.CookScreenHandler;
import com.cookingtycoon.shop.ShopScreenHandler;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

public class NpcInteractionHandler {

    public static void register() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient) return ActionResult.PASS;
            if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
            if (!(player instanceof ServerPlayerEntity serverPlayer)) return ActionResult.PASS;

            if (entity.getCommandTags().contains(NpcTags.COOK)) {
                openCook(serverPlayer);
                return ActionResult.SUCCESS;
            }
            if (entity.getCommandTags().contains(NpcTags.SHOP)) {
                openShop(serverPlayer);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
    }

    private static void openCook(ServerPlayerEntity player) {
        player.openHandledScreen(new NamedScreenHandlerFactory() {
            @Override
            public Text getDisplayName() {
                return Text.literal("요리사");
            }

            @Nullable
            @Override
            public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, net.minecraft.entity.player.PlayerEntity p) {
                return new CookScreenHandler(syncId, inv);
            }
        });
    }

    private static void openShop(ServerPlayerEntity player) {
        player.openHandledScreen(new NamedScreenHandlerFactory() {
            @Override
            public Text getDisplayName() {
                return Text.literal("재료 상점");
            }

            @Nullable
            @Override
            public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, net.minecraft.entity.player.PlayerEntity p) {
                return new ShopScreenHandler(syncId, inv);
            }
        });
    }
}
