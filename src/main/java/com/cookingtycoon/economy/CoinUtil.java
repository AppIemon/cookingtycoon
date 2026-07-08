package com.cookingtycoon.economy;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;

/**
 * 코인(golden_nugget + custom_data 태깅) 관련 전부 여기서 처리.
 * 데이터팩 방식과 달리 exact 매치가 아니라 코드에서 직접 NBT 파싱하니까
 * 위조(이름만 갈아치우기) 걱정 없음 - custom_data 없으면 무조건 코인 아님.
 */
public class CoinUtil {

    private static final String ROOT_KEY = "cooking_tycoon";
    private static final String COIN_KEY = "coin";
    public static final Identifier COIN_MODEL_ID = Identifier.fromNamespaceAndPath("cooking_tycoon", "coin");

    public static boolean isCoin(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.GOLD_NUGGET) return false;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;
        CompoundTag nbt = data.copyTag();
        return nbt.contains(ROOT_KEY) && nbt.getCompoundOrEmpty(ROOT_KEY).getBooleanOr(COIN_KEY, false);
    }

    public static ItemStack createCoins(int count) {
        ItemStack stack = new ItemStack(Items.GOLD_NUGGET, count);
        CompoundTag inner = new CompoundTag();
        inner.putBoolean(COIN_KEY, true);
        CompoundTag tag = new CompoundTag();
        tag.put(ROOT_KEY, inner);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.ITEM_MODEL, COIN_MODEL_ID);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("코인").withStyle(ChatFormatting.GOLD));
        return stack;
    }

    public static int countCoins(Player player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isCoin(stack)) total += stack.getCount();
        }
        return total;
    }

    public static boolean takeCoins(Player player, int amount) {
        if (countCoins(player) < amount) return false;
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!isCoin(stack)) continue;
            int take = Math.min(remaining, stack.getCount());
            stack.shrink(take);
            remaining -= take;
        }
        return true;
    }

    public static void giveCoins(Player player, int amount) {
        ItemStack stack = createCoins(amount);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
