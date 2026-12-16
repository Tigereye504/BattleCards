package net.tigereye.mods.battlecards.Recipes;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.BoosterPacks.Json.BoosterPackManager;
import net.tigereye.mods.battlecards.registration.BCItems;

public class PapercraftBoosterRecipe extends SpecialCraftingRecipe {

    public PapercraftBoosterRecipe(CraftingRecipeCategory craftingRecipeCategory) {
        super(craftingRecipeCategory);
    }

    /**
     * Matches a vertical column of three paper.
     * Since 1.21 the crafting input is cropped to the filled slots, so the column arrives as a 1x3 input
     * (wherever it sits in the grid).
     */
    public boolean matches(CraftingRecipeInput input, World world) {
        if (input.getWidth() != 1 || input.getHeight() != 3) {
            return false;
        }
        for (int y = 0; y < 3; y++) {
            if (!input.getStackInSlot(0, y).isOf(Items.PAPER)) {
                return false;
            }
        }
        return true;
    }

    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return BoosterPackManager.generateBoosterPackItemstack(
                Identifier.of(Battlecards.MODID, "passable_papercraft/booster_pack"));
    }

    public boolean fits(int width, int height) {
        return (width >= 1 && height >= 3);
    }

    public RecipeSerializer<?> getSerializer() {
        return BCItems.PAPERCRAFT_BOOSTER_RECIPE_SERIALIZER;
    }
}
