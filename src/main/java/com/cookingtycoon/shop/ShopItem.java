package com.cookingtycoon.shop;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

public class ShopItem {
    public final ItemStack sample;
    public final int price;

    public ShopItem(ItemStack base, int price) {
        this.sample = base.copy();
        this.price = price;
        this.sample.set(DataComponents.CUSTOM_NAME,
                base.getHoverName().copy().append(Component.literal(" - " + price + "코인").withStyle(ChatFormatting.GOLD)));
        this.sample.set(DataComponents.LORE,
                new ItemLore(List.of(Component.literal("클릭해서 구매 (코인 " + price + "개 차감)").withStyle(ChatFormatting.GRAY))));
    }
}
