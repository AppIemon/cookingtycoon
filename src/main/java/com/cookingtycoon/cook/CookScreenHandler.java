package com.cookingtycoon.cook;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

import java.util.ArrayList;
import java.util.List;

/**
 * 슬롯 0-7: 재료 투입칸
 * 슬롯 8: 결과물 (재료 맞으면 자동으로 미리보기 뜨고, 꺼내가면 재료 소모됨)
 * GENERIC_9X1 타입 써서 바닐라 클라이언트가 알아서 상자 UI로 렌더링함 - 클라 모드 필요 없음.
 */
public class CookScreenHandler extends ScreenHandler {

    private static final int INGREDIENT_SLOTS = 8;
    private static final int OUTPUT_SLOT_INDEX = 8;

    private final Inventory inventory;

    public CookScreenHandler(int syncId, PlayerInventory playerInventory) {
        super(ScreenHandlerType.GENERIC_9X1, syncId);
        this.inventory = new SimpleInventory(9);

        for (int i = 0; i < INGREDIENT_SLOTS; i++) {
            this.addSlot(new Slot(inventory, i, 8 + i * 18, 20));
        }

        this.addSlot(new OutputSlot(inventory, OUTPUT_SLOT_INDEX, 152, 20));

        // 플레이어 인벤토리 (표준 배치)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 51 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 109));
        }
    }

    private void refreshPreview() {
        List<ItemStack> ingredients = new ArrayList<>();
        for (int i = 0; i < INGREDIENT_SLOTS; i++) {
            ingredients.add(inventory.getStack(i));
        }
        CookRecipe match = CookRecipeRegistry.findMatch(ingredients);
        inventory.setStack(OUTPUT_SLOT_INDEX, match != null ? match.result.copy() : ItemStack.EMPTY);
    }

    private void consumeIngredientsForResult() {
        List<ItemStack> ingredients = new ArrayList<>();
        for (int i = 0; i < INGREDIENT_SLOTS; i++) {
            ingredients.add(inventory.getStack(i));
        }
        CookRecipe match = CookRecipeRegistry.findMatch(ingredients);
        if (match == null) return;
        for (var entry : match.ingredients.entrySet()) {
            int need = entry.getValue();
            for (int i = 0; i < INGREDIENT_SLOTS && need > 0; i++) {
                ItemStack stack = inventory.getStack(i);
                if (stack.getItem() == entry.getKey()) {
                    int take = Math.min(need, stack.getCount());
                    stack.decrement(take);
                    need -= take;
                }
            }
        }
        refreshPreview();
    }

    @Override
    public void onContentChanged(Inventory inv) {
        super.onContentChanged(inv);
        refreshPreview();
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return true;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        // 심플하게 처리: 결과 슬롯 shift-클릭은 막고(consumeIngredientsForResult 로직과 충돌 방지),
        // 재료/인벤토리 슬롯 간 이동만 허용
        Slot slot = this.slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        if (index == OUTPUT_SLOT_INDEX) return ItemStack.EMPTY;

        ItemStack original = slot.getStack().copy();
        if (index < INGREDIENT_SLOTS) {
            if (!this.insertItem(slot.getStack(), INGREDIENT_SLOTS + 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.insertItem(slot.getStack(), 0, INGREDIENT_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (slot.getStack().isEmpty()) slot.setStack(ItemStack.EMPTY);
        slot.markDirty();
        return original;
    }

    /** 출력 슬롯 전용 - 꺼내가는 순간 재료 소모 */
    private class OutputSlot extends Slot {
        public OutputSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return false; // 결과 슬롯엔 직접 넣을 수 없음
        }

        @Override
        public void onTakeItem(PlayerEntity player, ItemStack stack) {
            consumeIngredientsForResult();
            super.onTakeItem(player, stack);
        }
    }
}
