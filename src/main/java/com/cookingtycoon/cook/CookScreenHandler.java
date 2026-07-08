package com.cookingtycoon.cook;

import com.cookingtycoon.CookingTycoonMod;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * 슬롯 0-7: 재료 투입칸
 * 슬롯 8: 결과물 (재료 맞으면 자동으로 미리보기 뜨고, 꺼내가면 재료 소모됨)
 */
public class CookScreenHandler extends AbstractContainerMenu {

    private static final int INGREDIENT_SLOTS = 8;
    private static final int OUTPUT_SLOT_INDEX = 8;

    private final Container inventory;

    public CookScreenHandler(int syncId, Inventory playerInventory) {
        super(MenuType.GENERIC_9x1, syncId);
        this.inventory = new SimpleContainer(9);

        for (int i = 0; i < INGREDIENT_SLOTS; i++) {
            this.addSlot(new Slot(inventory, i, 8 + i * 18, 20));
        }

        this.addSlot(new OutputSlot(inventory, OUTPUT_SLOT_INDEX, 152, 20));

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
            ingredients.add(inventory.getItem(i));
        }
        CookRecipe match = CookRecipeRegistry.findMatch(ingredients);
        inventory.setItem(OUTPUT_SLOT_INDEX, match != null ? match.result.copy() : ItemStack.EMPTY);
    }

    private void consumeIngredientsForResult() {
        List<ItemStack> ingredients = new ArrayList<>();
        for (int i = 0; i < INGREDIENT_SLOTS; i++) {
            ingredients.add(inventory.getItem(i));
        }
        CookRecipe match = CookRecipeRegistry.findMatch(ingredients);
        if (match == null) return;
        for (var entry : match.ingredients.entrySet()) {
            int need = entry.getValue();
            for (int i = 0; i < INGREDIENT_SLOTS && need > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.getItem() == entry.getKey()) {
                    int take = Math.min(need, stack.getCount());
                    stack.shrink(take);
                    need -= take;
                }
            }
        }
        refreshPreview();
    }

    @Override
    public void slotsChanged(Container inv) {
        super.slotsChanged(inv);
        refreshPreview();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        if (index == OUTPUT_SLOT_INDEX) return ItemStack.EMPTY;

        ItemStack original = slot.getItem().copy();
        if (index < INGREDIENT_SLOTS) {
            if (!this.moveItemStackTo(slot.getItem(), INGREDIENT_SLOTS + 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(slot.getItem(), 0, INGREDIENT_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (slot.getItem().isEmpty()) slot.set(ItemStack.EMPTY);
        slot.setChanged();
        return original;
    }

    private class OutputSlot extends Slot {
        public OutputSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            consumeIngredientsForResult();
            super.onTake(player, stack);

            if (player instanceof ServerPlayer serverPlayer && player.level() instanceof ServerLevel serverLevel) {
                if (CookingTycoonMod.getCustomerManager().tryServe(serverLevel, serverPlayer, stack)) {
                    removeTakenDishFromPlayer(player, stack);
                }
            }
        }
    }

    private static void removeTakenDishFromPlayer(Player player, ItemStack reference) {
        ItemStack carried = player.containerMenu.getCarried();
        if (!carried.isEmpty() && carried.is(reference.getItem())) {
            carried.shrink(reference.getCount());
            return;
        }
        player.getInventory().removeItem(new ItemStack(reference.getItem(), reference.getCount()));
    }
}
