package auviotre.enigmatic.legacy.contents.item.combat;

import auviotre.enigmatic.legacy.EnigmaticLegacy;
import auviotre.enigmatic.legacy.api.item.IItemHelper;
import auviotre.enigmatic.legacy.client.ClientAccess;
import auviotre.enigmatic.legacy.contents.item.generic.CursedCurioItem;
import auviotre.enigmatic.legacy.contents.item.rings.RedemptionRing;
import auviotre.enigmatic.legacy.handlers.EnigmaticHandler;
import auviotre.enigmatic.legacy.handlers.TooltipHandler;
import auviotre.enigmatic.legacy.registries.EnigmaticComponents;
import auviotre.enigmatic.legacy.registries.EnigmaticItems;
import auviotre.enigmatic.legacy.registries.EnigmaticTags;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.NotNull;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Function;

public class TotemOfSprite extends CursedCurioItem {
    public TotemOfSprite() {
        super(IItemHelper.singleProperties().rarity(Rarity.RARE).fireResistant(), true);
    }

    public static boolean checkNotEvilItem(Level level, ItemLike item) {
        if (new ItemStack(item).is(EnigmaticTags.Items.ABYSSAL_ITEMS)) return false;
        // 26.1.2 port: recipes only exist on the server; the client cannot tell, so it assumes the item is fine.
        if (!(level instanceof ServerLevel serverLevel)) return true;
        ContextMap context = SlotDisplayContext.fromLevel(level);
        for (RecipeHolder<CraftingRecipe> holder : serverLevel.recipeAccess().recipeMap().byType(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            boolean produces = false;
            for (RecipeDisplay display : recipe.display()) {
                if (display.result().resolveForStacks(context).stream().anyMatch(result -> result.is(item.asItem()))) {
                    produces = true;
                    break;
                }
            }
            if (produces && recipe.placementInfo().ingredients().stream().anyMatch(ingredient -> ingredient.test(EnigmaticItems.EVIL_ESSENCE.toStack())
                    || ingredient.test(EnigmaticItems.EVIL_INGOT.toStack()) || ingredient.test(EnigmaticItems.ABYSSAL_HEART.toStack()))) {
                return false;
            }
        }
        return true;
    }

    public static float getBetrayAmount(LivingEntity entity) {
        AtomicInteger amount = new AtomicInteger();
        Function<ItemStack, Integer> func = stack -> stack.has(EnigmaticComponents.BETRAYED) ? 1 : 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot.getType() == EquipmentSlot.Type.HAND) amount.addAndGet(func.apply(entity.getItemBySlot(slot)));
        }
        CuriosApi.getCuriosInventory(entity).ifPresent(handler -> {
            IItemHandlerModifiable curios = handler.getEquippedCurios();
            for (int i = 0; i < curios.getSlots(); i++) {
                amount.addAndGet(func.apply(curios.getStackInSlot(i)));
            }
        });
        return amount.get();
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        List<Component> list = new ArrayList<>();
        try {
            if (Minecraft.getInstance().hasShiftDown()) {
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.totemofSprite1");
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.totemofSprite2", ChatFormatting.GOLD, "15%");
                TooltipHandler.line(list);
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.totemofSprite3");
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.totemofSprite4");
                if (RedemptionRing.Helper.getLevel(ClientAccess.player()) > 6)
                    TooltipHandler.line(list, "tooltip.enigmaticlegacy.totemofSprite5");
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.totemofSprite6");
            } else TooltipHandler.holdShift(list);
            TooltipHandler.line(list);
            TooltipHandler.cursedOnly(list, stack);
        } finally {
            list.forEach(tooltip);
        }
    }

    @Mod(value = EnigmaticLegacy.MODID)
    @EventBusSubscriber(modid = EnigmaticLegacy.MODID)
    public static class Events {
        @SubscribeEvent
        private static void onAttack(@NotNull LivingIncomingDamageEvent event) {
            if (event.getAmount() >= Float.MAX_VALUE) return;
            if (event.getSource().is(Tags.DamageTypes.IS_TECHNICAL)) return;
            LivingEntity victim = event.getEntity();
            if (EnigmaticHandler.hasItem(victim, EnigmaticItems.TOTEM_OF_SPRITE) || EnigmaticHandler.hasCurio(victim, EnigmaticItems.TOTEM_OF_SPRITE)) {
                if (victim.getRandom().nextFloat() < 0.15F) event.setCanceled(true);
            }
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        private static void onBetray(@NotNull LivingIncomingDamageEvent event) {
            if (event.getAmount() >= Float.MAX_VALUE) return;
            LivingEntity victim = event.getEntity();
            if (EnigmaticHandler.isTheCursedOne(victim)) {
                float amount = getBetrayAmount(victim);
                if (amount > 0) event.setAmount(event.getAmount() * (1 + 0.08F * amount));
            }
        }
    }
}
