package com.cookingtycoon.shop;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * !!! 여기가 실제 "재료 상점" 판매 목록 !!!
 */
public class ShopRegistry {

    public static final List<ShopItem> ITEMS = new ArrayList<>();

    static {
        register(new ItemStack(Items.POTATO, 8), 2);
        register(new ItemStack(Items.WHEAT, 8), 2);
        register(new ItemStack(Items.EGG, 4), 3);
        register(new ItemStack(Items.BEEF, 4), 5);
        register(new ItemStack(Items.CARROT, 8), 2);
    }

    private static void register(ItemStack stack, int price) {
        ITEMS.add(new ShopItem(stack, price));
    }
}
