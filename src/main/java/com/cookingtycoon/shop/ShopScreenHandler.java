package com.cookingtycoon.shop;

import com.cookingtycoon.economy.CoinUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

/**
 * GENERIC_9X3 (27칸) 카탈로그. 슬롯 클릭해서 집으면 코인 차감하고 재고 자동 리필됨(무한 판매).
 * 코인 부족하면 애초에 집을 수가 없음(canTakeItems 에서 막음).
 */
public class ShopScreenHandler extends ScreenHandler {

    private final Inventory catalog;

    public ShopScreenHandler(int syncId, PlayerInventory playerInventory) {
        super(ScreenHandlerType.GENERIC_9X3, syncId);
        this.catalog = new SimpleInventory(27);

        for (int i = 0; i < ShopRegistry.ITEMS.size() && i < 27; i++) {
            ShopItem item = ShopRegistry.ITEMS.get(i);
            catalog.setStack(i, item.sample.copy());
            int col = i % 9;
            int row = i / 9;
            this.addSlot(new ShopSlot(catalog, i, 8 + col * 18, 18 + row * 18, item.price, item.sample));
        }

        // 플레이어 인벤토리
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
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        // 카탈로그 슬롯 shift-클릭 구매는 막고, 일반 클릭 구매만 지원 (가격 체크 단순화 위해)
        return ItemStack.EMPTY;
    }

    private static class ShopSlot extends Slot {
        private final int price;
        private final ItemStack restockSample;

        public ShopSlot(Inventory inventory, int index, int x, int y, int price, ItemStack restockSample) {
            super(inventory, index, x, y);
            this.price = price;
            this.restockSample = restockSample.copy();
        }

        @Override
        public boolean canTakeItems(PlayerEntity player) {
            return CoinUtil.countCoins(player) >= price;
        }

        @Override
        public void onTakeItem(PlayerEntity player, ItemStack stack) {
            CoinUtil.takeCoins(player, price);
            this.setStack(restockSample.copy()); // 무한 재고 - 즉시 리필
            this.markDirty();
        }
    }
}
