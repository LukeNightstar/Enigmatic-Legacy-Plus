package auviotre.enigmatic.legacy.client.screen;

import auviotre.enigmatic.legacy.EnigmaticLegacy;
import auviotre.enigmatic.legacy.contents.gui.NecklaceMenu;
import auviotre.enigmatic.legacy.contents.item.legacy.TheNecklace;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

@OnlyIn(Dist.CLIENT)
public class NecklaceScreen extends AbstractContainerScreen<NecklaceMenu> {
    public static final Identifier TEXTURE = EnigmaticLegacy.location("textures/gui/the_necklace.png");

    public NecklaceScreen(NecklaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!TheNecklace.Info.get(this.menu.getNecklace()).choices().isEmpty()) {
            for (int id = 0; id < 3; id++) {
                if (this.isHovering(61, 14 + 20 * id, 122, 18, event.x(), event.y()) && this.menu.clickMenuButton(this.minecraft.player, id)) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int x, int y) {
        super.extractTooltip(graphics, x, y);
        if (this.menu.getCarried().isEmpty()) {
            for (int id = 0; id < 3; id++) {
                if (this.isHovering(61, 14 + 20 * id, 122, 18, x, y)) {
                    TheNecklace.Info info = TheNecklace.Info.get(this.menu.getNecklace());
                    List<Integer> choices = info.choices();
                    Component component = choices.isEmpty() ? Component.translatable("tooltip.enigmaticlegacy.theNecklaceEffectN") : Component.translatable("tooltip.enigmaticlegacy.theNecklaceEffect" + choices.get(id)).withStyle(ChatFormatting.GOLD);
                    graphics.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable("tooltip.enigmaticlegacy.theNecklaceEffectc"), component), x, y);
                    break;
                }
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractBackground(graphics, mouseX, mouseY, partialTicks);
        int tx = this.leftPos;
        int ty = this.topPos;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, tx, ty, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
        for (int id = 0; id < 3; id++) {
            if (this.isHovering(61, 14 + 20 * id, 122, 18, mouseX, mouseY)) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, tx + 61, ty + 14 + 20 * id, 0.0F, 166.0F, 122, 18, 256, 256);
                break;
            }
        }
    }
}
