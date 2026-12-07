package auviotre.enigmatic.legacy.compat.processors;

import auviotre.enigmatic.legacy.client.ClientRecipes;
import auviotre.enigmatic.legacy.contents.crafting.SpellstoneTableRecipe;
import auviotre.enigmatic.legacy.registries.EnigmaticItems;
import auviotre.enigmatic.legacy.registries.EnigmaticRecipes;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import vazkii.patchouli.api.IComponentProcessor;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.api.IVariableProvider;

import java.util.ArrayList;
import java.util.List;

public class SpellstoneRecipeProcessor implements IComponentProcessor {
    private RecipeHolder<SpellstoneTableRecipe> recipe;

    public void setup(@NotNull Level level, @NotNull IVariableProvider variables) {
        // 26.1.2 port: clients only know the recipes the server syncs (see ClientRecipes), and a missing recipe
        // leaves the page empty instead of crashing the book.
        this.recipe = null;
        if (!variables.has("recipe")) return;
        Identifier location = Identifier.tryParse(variables.get("recipe", level.registryAccess()).asString());
        if (location == null) return;
        Item item = BuiltInRegistries.ITEM.getValue(location);
        for (RecipeHolder<SpellstoneTableRecipe> recipe : ClientRecipes.byType(EnigmaticRecipes.SPELLSTONE_CRAFTING.get())) {
            if (recipe.value().getResultItem().is(item)) {
                this.recipe = recipe;
                break;
            }
        }
    }

    public @Nullable IVariable process(Level level, @NotNull String key) {
        if (this.recipe == null) return null;
        SpellstoneTableRecipe recipe = this.recipe.value();
        RegistryAccess access = level.registryAccess();
        if (key.startsWith("core"))
            return IVariable.from(EnigmaticItems.SPELLCORE.toStack(), access);
        else if (key.startsWith("output"))
            return IVariable.from(recipe.getResultItem(), access);
        else if (key.startsWith("input")) {
            List<Ingredient> ingredients = recipe.getIngredients();
            int id = Integer.parseInt(key.substring(5));
            if (id > 0 && id <= ingredients.size()) {
                List<Holder<Item>> items = ingredients.get(id - 1).items().toList();
                if (items.size() > 1 && recipe.isAllDifferent()) {
                    List<Holder<Item>> list = new ArrayList<>(items);
                    for (int j = 0; j < items.size(); j++) {
                        list.set(j, items.get((j + id) % items.size()));
                    }
                    return IVariable.from(Ingredient.of(list.stream().map(Holder::value)), access);
                }
                return IVariable.from(ingredients.get(id - 1), access);
            }
        }
        return null;
    }
}
