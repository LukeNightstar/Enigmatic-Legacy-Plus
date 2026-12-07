package auviotre.enigmatic.legacy.contents.item.legacy.necklace;

import java.util.ArrayList;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import auviotre.enigmatic.legacy.api.item.IItemHelper;
import auviotre.enigmatic.legacy.contents.item.legacy.TheNecklace;
import auviotre.enigmatic.legacy.handlers.TooltipHandler;
import auviotre.enigmatic.legacy.registries.EnigmaticComponents;
import auviotre.enigmatic.legacy.registries.EnigmaticItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

public class PureNecklace extends GenericNecklace {
    public PureNecklace() {
        super(IItemHelper.singleProperties().rarity(Rarity.EPIC).component(EnigmaticComponents.CURSED, true).component(EnigmaticComponents.BLESSED, true));
    }

    @OnlyIn(Dist.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        List<Component> list = new ArrayList<>();
        try {
            TheNecklace.Info info = TheNecklace.Info.get(stack);
            List<Integer> effects = info.effects();
            TooltipHandler.line(list);
            if (Minecraft.getInstance().hasShiftDown()) {
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.theNecklaceEffects");
                for (Integer effect : effects)
                    TooltipHandler.line(list, "tooltip.enigmaticlegacy.theNecklaceEffect" + effect, ChatFormatting.GOLD);
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.pureNecklaceEffect", ChatFormatting.GOLD);
            } else TooltipHandler.holdShift(list);
            TooltipHandler.line(list);
            TooltipHandler.line(list, "tooltip.enigmaticlegacy.theNecklaceLevel", ChatFormatting.GOLD, info.level());
            TooltipHandler.line(list);
            TooltipHandler.cursedOnly(list, stack);
        } finally {
            list.forEach(tooltip);
        }
    }
}
