package voltaic.prefab.screen.component.types.gauges;
import voltaic.prefab.utilities.RenderingUtils;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import voltaic.Voltaic;
import voltaic.api.screen.ITexture;
import voltaic.prefab.screen.component.ScreenComponentGeneric;

public abstract class AbstractScreenComponentGauge extends ScreenComponentGeneric {

    public static final Identifier TEXTURE = Voltaic.rl("textures/screen/component/fluid.png");

    public AbstractScreenComponentGauge(int x, int y) {
	super(GaugeTextures.BACKGROUND_DEFAULT, x, y);
	onTooltip((graphics, component, xAxis, yAxis) -> {
	    List<? extends FormattedCharSequence> tooltips = getTooltips();
	    if (!tooltips.isEmpty()) {
		// TODO(1.21.8-behaviour-change): immediate renderTooltip replaced by the
		// deferred setTooltipForNextFrame model (1.21.6+). Verify the tooltip still
		// appears for this custom screen during the client smoke test.
		graphics.setTooltipForNextFrame(requireScreen().getFontRenderer(), tooltips, xAxis, yAxis);
	    }
	});
    }

    @Override
    public void renderBackground(GuiGraphicsExtractor graphics, int xAxis, int yAxis, int guiWidth, int guiHeight) {
	super.renderBackground(graphics, xAxis, yAxis, guiWidth, guiHeight);
	Identifier texture = getTexture();
	int scale = getScaledLevel();

	if (scale > 0) {
	    Identifier blocks = TextureAtlas.LOCATION_BLOCKS;
	    TextureAtlasSprite sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS).getSprite(texture);
	    // 1.21.5 removed the explicit texture binding this used to do: blitSprite
	    // resolves the sprite's atlas location
	    // through RenderPipelines.GUI_TEXTURED's TextureStateShard, so the render pass
	    // binds
	    // the sampler itself.
	    applyColor();
	    for (int i = 0; i < 16; i += 16) {
		for (int j = 0; j < scale; j += 16) {
		    int drawWidth = Math.min(super.texture.textureWidth() - 2 - i, 16);
		    int drawHeight = Math.min(scale - j, 16);

		    int drawX = guiWidth + xLocation + 1;
		    int drawY = guiHeight + yLocation - 1 + super.texture.textureHeight()
			    - Math.min(scale - j, super.texture.textureHeight());

		    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, drawX, drawY, drawWidth, drawHeight, RenderingUtils.getGuiTint());

		}
	    }
	    RenderingUtils.resetShaderColor();
	}

	graphics.blit(RenderPipelines.GUI_TEXTURED, super.texture.getLocation(), guiWidth + xLocation,
		guiHeight + yLocation, GaugeTextures.LEVEL_DEFAULT.textureU(), 0,
		GaugeTextures.LEVEL_DEFAULT.textureWidth(), GaugeTextures.LEVEL_DEFAULT.textureHeight(),
		GaugeTextures.LEVEL_DEFAULT.imageWidth(), GaugeTextures.LEVEL_DEFAULT.imageHeight(), RenderingUtils.getGuiTint());
    }

    protected abstract void applyColor();

    protected abstract int getScaledLevel();

    protected abstract Identifier getTexture();

    protected abstract List<? extends FormattedCharSequence> getTooltips();

    public enum GaugeTextures implements ITexture {
	BACKGROUND_DEFAULT(14, 49, 0, 0, 256, 256, TEXTURE),
	LEVEL_DEFAULT(14, 49, 14, 0, 256, 256, TEXTURE);

	private final int textureWidth;
	private final int textureHeight;
	private final int textureU;
	private final int textureV;
	private final int imageWidth;
	private final int imageHeight;
	private final Identifier loc;

	GaugeTextures(int textureWidth, int textureHeight, int textureU, int textureV, int imageWidth, int imageHeight,
		Identifier loc) {
	    this.textureWidth = textureWidth;
	    this.textureHeight = textureHeight;
	    this.textureU = textureU;
	    this.textureV = textureV;
	    this.imageWidth = imageWidth;
	    this.imageHeight = imageHeight;
	    this.loc = loc;
	}

	@Override
	public Identifier getLocation() {
	    return loc;
	}

	@Override
	public int imageHeight() {
	    return imageHeight;
	}

	@Override
	public int imageWidth() {
	    return imageWidth;
	}

	@Override
	public int textureHeight() {
	    return textureHeight;
	}

	@Override
	public int textureU() {
	    return textureU;
	}

	@Override
	public int textureV() {
	    return textureV;
	}

	@Override
	public int textureWidth() {
	    return textureWidth;
	}

    }

}
