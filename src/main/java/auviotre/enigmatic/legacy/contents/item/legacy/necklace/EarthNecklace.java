package auviotre.enigmatic.legacy.contents.item.legacy.necklace;

import java.util.ArrayList;
import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import auviotre.enigmatic.legacy.api.item.IItemHelper;
import auviotre.enigmatic.legacy.contents.item.legacy.TheNecklace;
import auviotre.enigmatic.legacy.handlers.TooltipHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;

public class EarthNecklace extends GenericNecklace {
    public EarthNecklace() {
        super(IItemHelper.singleProperties().rarity(Rarity.EPIC));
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
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.earthNecklaceEffect1", ChatFormatting.GOLD, 1);
                TooltipHandler.line(list, "tooltip.enigmaticlegacy.earthNecklaceEffect2", ChatFormatting.GOLD, 1);
            } else TooltipHandler.holdShift(list);
            TooltipHandler.line(list);
            TooltipHandler.line(list, "tooltip.enigmaticlegacy.theNecklaceLevel", ChatFormatting.GOLD, info.level());
        } finally {
            list.forEach(tooltip);
        }
    }

    public int getLootingLevel(SlotContext context, @Nullable LootContext lootContext, ItemStack stack) {
        return super.getLootingLevel(context, lootContext, stack) + 1;
    }

    public int getFortuneLevel(SlotContext context, LootContext lootContext, ItemStack stack) {
        return super.getFortuneLevel(context, lootContext, stack) + 1;
    }
}
