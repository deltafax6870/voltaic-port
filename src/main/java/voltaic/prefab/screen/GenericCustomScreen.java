package voltaic.prefab.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class GenericCustomScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected GenericCustomScreen(T screenContainer, Inventory inv, Component titleIn) {
	this(screenContainer, inv, titleIn, 176, 166);
    }

    protected GenericCustomScreen(T screenContainer, Inventory inv, Component titleIn, int width, int height) {
        super(screenContainer, inv, titleIn, width, height);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        renderBg(graphics, partialTicks, mouseX, mouseY);
        super.extractContents(graphics, mouseX, mouseY, partialTicks);
    }

    protected void renderBg(GuiGraphicsExtractor graphics, float partialTicks, int mouseX, int mouseY) {
	// 1.21.8: RenderSystem.setShaderColor removed; global tint reset is a no-op
	// (see RenderingUtils).
	graphics.blit(RenderPipelines.GUI_TEXTURED, getScreenBackground(), leftPos, topPos, 0, 0, imageWidth,
		imageHeight, imageWidth, imageHeight);
    }

    public abstract Identifier getScreenBackground();
}
