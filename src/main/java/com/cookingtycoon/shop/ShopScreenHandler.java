package com.cookingtycoon.shop;

import com.cookingtycoon.economy.CoinUtil;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * GENERIC_9X3 (27칸) 카탈로그. 슬롯 클릭해서 집으면 코인 차감하고 재고 자동 리필됨(무한 판매).
 */
public class ShopScreenHandler extends AbstractContainerMenu {

    private final Container catalog;

    public ShopScreenHandler(int syncId, Inventory playerInventory) {
        super(MenuType.GENERIC_9x3, syncId);
        this.catalog = new SimpleContainer(27);

        for (int i = 0; i < ShopRegistry.ITEMS.size() && i < 27; i++) {
            ShopItem item = ShopRegistry.ITEMS.get(i);
            catalog.setItem(i, item.sample.copy());
            int col = i % 9;
            int row = i / 9;
            this.addSlot(new ShopSlot(catalog, i, 8 + col * 18, 18 + row * 18, item.price, item.sample));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    private static class ShopSlot extends Slot {
        private final int price;
        private final ItemStack restockSample;

        public ShopSlot(Container inventory, int index, int x, int y, int price, ItemStack restockSample) {
            super(inventory, index, x, y);
            this.price = price;
            this.restockSample = restockSample.copy();
        }

        @Override
        public boolean mayPickup(Player player) {
            return CoinUtil.countCoins(player) >= price;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            CoinUtil.takeCoins(player, price);
            this.set(restockSample.copy());
            this.setChanged();
        }
    }
}
