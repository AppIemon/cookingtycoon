package com.cookingtycoon.cook;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * !!! 여기가 실제 "요리 타이쿤"의 요리 목록 !!!
 * 지금은 예시 3개만 넣어놨음. 재료 조합/완성품/이름 바꿔서 실제 메뉴로 교체하면 됨.
 */
public class CookRecipeRegistry {

    private static final List<CookRecipe> RECIPES = new ArrayList<>();

    static {
        // 예시 1: 감자 3개 -> 구운 감자 3개
        register("구운감자", new ItemStack(Items.BAKED_POTATO, 3), Map.of(Items.POTATO, 3));

        // 예시 2: 밀 2 + 계란 1 -> 빵 (임시)
        register("계란빵", new ItemStack(Items.BREAD, 1), Map.of(Items.WHEAT, 2, Items.EGG, 1));

        // 예시 3: 소고기 1 + 당근 1 -> 스튜
        register("소고기스튜", new ItemStack(Items.BEEF_STEW, 1), Map.of(Items.BEEF, 1, Items.CARROT, 1));
    }

    public static void register(String name, ItemStack result, Map<Item, Integer> ingredients) {
        RECIPES.add(new CookRecipe(name, result, ingredients));
    }

    /** 주어진 재료들과 정확히 매치되는 레시피 찾기 (먼저 등록된 순서 우선) */
    public static CookRecipe findMatch(List<ItemStack> ingredientSlots) {
        Map<Item, Integer> given = CookRecipe.toCountMap(ingredientSlots);
        for (CookRecipe recipe : RECIPES) {
            if (recipe.matches(given)) return recipe;
        }
        return null;
    }
}
