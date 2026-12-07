package auviotre.enigmatic.legacy.compat.processors;

import com.google.common.base.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.brewing.BrewingRecipe;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import vazkii.patchouli.api.IComponentProcessor;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.api.IVariableProvider;

import java.util.List;

public class BrewingRecipeProcessor implements IComponentProcessor {
    private BrewingRecipe recipe;

    public void setup(@NotNull Level level, @NotNull IVariableProvider variables) {
        // 26.1.2 port: a missing or unknown recipe leaves the page empty instead of crashing the book.
        this.recipe = null;
        if (!variables.has("result") || !variables.has("index")) return;
        Identifier location = Identifier.tryParse(variables.get("result", level.registryAccess()).asString());
        int index = variables.get("index", level.registryAccess()).asNumber().intValue();
        if (location == null) return;
        Item item = BuiltInRegistries.ITEM.getValue(location);
        if (item != Items.AIR) {
            Predicate<IBrewingRecipe> predicate = recipe -> recipe instanceof BrewingRecipe brewing && brewing.getOutput().is(item);
            List<IBrewingRecipe> list = level.potionBrewing().getRecipes().stream().filter(predicate).toList();
            if (index < 0 || index >= list.size()) return;
            this.recipe = (BrewingRecipe) list.get(index);
        }
    }

    public @Nullable IVariable process(Level level, @NotNull String key) {
        if (this.recipe == null) return null;
        if (key.startsWith("catalyst"))
            return IVariable.from(this.recipe.getIngredient(), level.registryAccess());
        else if (key.startsWith("input"))
            return IVariable.from(this.recipe.getInput(), level.registryAccess());
        else if (key.startsWith("output"))
            return IVariable.from(this.recipe.getOutput(), level.registryAccess());
        return null;
    }
}
