package auviotre.enigmatic.legacy.compat.processors;

import com.google.common.base.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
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
            return stacks(this.recipe.getIngredient(), level);
        else if (key.startsWith("input"))
            return stacks(this.recipe.getInput(), level);
        else if (key.startsWith("output"))
            return IVariable.from(this.recipe.getOutput(), level.registryAccess());
        return null;
    }

    // 26.1.2 port: the page reads item stacks. A potion is a component ingredient, whose JSON Patchouli cannot read as a
    // stack, and one page that fails to build empties the whole book.
    private static IVariable stacks(Ingredient ingredient, Level level) {
        List<IVariable> stacks = ingredient.display().resolveForStacks(SlotDisplayContext.fromLevel(level)).stream()
                .map(stack -> IVariable.from(stack, level.registryAccess())).toList();
        return IVariable.wrapList(stacks, level.registryAccess());
    }
}
