package com.cookingtycoon.economy;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/**
 * 코인(golden_nugget + custom_data 태깅) 관련 전부 여기서 처리.
 * 데이터팩 방식과 달리 exact 매치가 아니라 코드에서 직접 NBT 파싱하니까
 * 위조(이름만 갈아치우기) 걱정 없음 - custom_data 없으면 무조건 코인 아님.
 */
public class CoinUtil {

    private static final String ROOT_KEY = "cooking_tycoon";
    private static final String COIN_KEY = "coin";
    public static final Identifier COIN_MODEL_ID = Identifier.of("cooking_tycoon", "coin");

    /** 이 스택이 코인인지 판별 (커스텀 데이터 존재 여부로만 판단, 이름/로어 위조 불가) */
    public static boolean isCoin(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.GOLD_NUGGET) return false;
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return false;
        NbtCompound nbt = data.copyNbt();
        return nbt.contains(ROOT_KEY) && nbt.getCompound(ROOT_KEY).getBoolean(COIN_KEY);
    }

    /** 코인 스택 생성 (지급용) */
    public static ItemStack createCoins(int count) {
        ItemStack stack = new ItemStack(Items.GOLD_NUGGET, count);
        NbtCompound inner = new NbtCompound();
        inner.putBoolean(COIN_KEY, true);
        NbtCompound tag = new NbtCompound();
        tag.put(ROOT_KEY, inner);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(tag));
        stack.set(DataComponentTypes.ITEM_MODEL, COIN_MODEL_ID);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("코인").formatted(Formatting.GOLD));
        return stack;
    }

    /** 플레이어 인벤토리 전체에서 코인 총 개수 세기 */
    public static int countCoins(PlayerEntity player) {
        int total = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (isCoin(stack)) total += stack.getCount();
        }
        return total;
    }

    /**
     * 코인 amount개 차감. 부족하면 false 리턴하고 아무것도 안 건드림.
     * 여러 스택에 걸쳐 나눠 갖고 있어도 순서대로 소모함.
     */
    public static boolean takeCoins(PlayerEntity player, int amount) {
        if (countCoins(player) < amount) return false;
        Inventory inv = player.getInventory();
        int remaining = amount;
        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack stack = inv.getStack(i);
            if (!isCoin(stack)) continue;
            int take = Math.min(remaining, stack.getCount());
            stack.decrement(take);
            remaining -= take;
        }
        return true;
    }

    /** 코인 지급 (인벤토리에 넣거나, 안 들어가면 드롭) */
    public static void giveCoins(PlayerEntity player, int amount) {
        ItemStack stack = createCoins(amount);
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }
}
