package voltaic.client.guidebook.utils.pagedata.graphics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import voltaic.client.guidebook.utils.components.Page;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.Color;

public class FluidWrapperObject extends AbstractGraphicWrapper<FluidWrapperObject> {

    public final Fluid fluid;

    public FluidWrapperObject(int xOffset, int yOffset, int width, int height, int trueHeight, Fluid fluid,
	    GraphicTextDescriptor... descriptors) {
	super(xOffset, yOffset, xOffset, yOffset, width, height, trueHeight, descriptors);
	this.fluid = fluid;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int wrapperX, int wrapperY, int xShift, int guiWidth, int guiHeight,
	    Page page) {

	TextureAtlasSprite sprite = RenderingUtils.fluidSprite(fluid);

	RenderingUtils.setShaderColor(new Color(RenderingUtils.fluidColor(fluid)));

	graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, guiWidth + wrapperX + xShift, guiHeight + wrapperY,
		width, height, RenderingUtils.getGuiTint());

	RenderingUtils.resetShaderColor();

    }

}
