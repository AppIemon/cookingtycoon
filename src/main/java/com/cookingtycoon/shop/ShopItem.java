package com.cookingtycoon.shop;

import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class ShopItem {
    public final ItemStack sample;
    public final int price;

    public ShopItem(ItemStack base, int price) {
        this.sample = base.copy();
        this.price = price;
        this.sample.setCustomName(base.getName().copy().append(Text.literal(" - " + price + "코인").formatted(Formatting.GOLD)));
        this.sample.set(net.minecraft.component.DataComponentTypes.LORE,
                new net.minecraft.component.type.LoreComponent(
                        List.of(Text.literal("클릭해서 구매 (코인 " + price + "개 차감)").formatted(Formatting.GRAY))));
    }
}
