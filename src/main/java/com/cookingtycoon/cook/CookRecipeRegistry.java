package com.cookingtycoon.cook;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * !!! 여기가 실제 "요리 타이쿤"의 요리 목록 !!!
 */
public class CookRecipeRegistry {

    private static final List<CookRecipe> RECIPES = new ArrayList<>();

    static {
        register("구운감자", new ItemStack(Items.BAKED_POTATO, 3), Map.of(Items.POTATO, 3));
        register("계란빵", new ItemStack(Items.BREAD, 1), Map.of(Items.WHEAT, 2, Items.EGG, 1));
        register("소고기스튜", new ItemStack(Items.COOKED_BEEF, 1), Map.of(Items.BEEF, 1, Items.CARROT, 1));
    }

    public static void register(String name, ItemStack result, Map<Item, Integer> ingredients) {
        RECIPES.add(new CookRecipe(name, result, ingredients));
    }

    public static CookRecipe findMatch(List<ItemStack> ingredientSlots) {
        Map<Item, Integer> given = CookRecipe.toCountMap(ingredientSlots);
        for (CookRecipe recipe : RECIPES) {
            if (recipe.matches(given)) return recipe;
        }
        return null;
    }

    public static CookRecipe findByResult(ItemStack result) {
        if (result.isEmpty()) return null;
        for (CookRecipe recipe : RECIPES) {
            if (recipe.resultMatches(result)) return recipe;
        }
        return null;
    }

    public static CookRecipe randomRecipe(Random random) {
        if (RECIPES.isEmpty()) return null;
        return RECIPES.get(random.nextInt(RECIPES.size()));
    }

    public static List<CookRecipe> all() {
        return Collections.unmodifiableList(RECIPES);
    }
}
