package com.cookingtycoon.cook;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * 재료 아이템 -> 필요 개수 매핑 + 완성품.
 * 예시 레시피 몇 개 넣어놨음 - 실제 요리 목록으로 갈아끼우면 됨.
 */
public class CookRecipe {

    public final Map<Item, Integer> ingredients;
    public final ItemStack result;
    public final String displayName;

    public CookRecipe(String displayName, ItemStack result, Map<Item, Integer> ingredients) {
        this.displayName = displayName;
        this.result = result;
        this.ingredients = ingredients;
    }

    /** ingredientSlots 안의 아이템들이 이 레시피 요구량과 정확히 일치(이상)하는지 체크 */
    public boolean matches(Map<Item, Integer> given) {
        for (Map.Entry<Item, Integer> req : ingredients.entrySet()) {
            Integer have = given.get(req.getKey());
            if (have == null || have < req.getValue()) return false;
        }
        return true;
    }

    public static Map<Item, Integer> toCountMap(java.util.List<ItemStack> stacks) {
        Map<Item, Integer> map = new HashMap<>();
        for (ItemStack s : stacks) {
            if (s.isEmpty()) continue;
            map.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        return map;
    }
}
