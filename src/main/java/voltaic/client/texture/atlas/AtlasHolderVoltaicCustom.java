package voltaic.client.texture.atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import voltaic.Voltaic;

/** Sprite access for the native managed atlas; AtlasManager owns reloads and GPU disposal. */
public final class AtlasHolderVoltaicCustom {
    public static final Identifier TEXTURE = Voltaic.rl("textures/voltaic/" + VoltaicTextureAtlases.ELECTRODYNAMICS_CUSTOM_NAME + ".png");
    private static final AtlasHolderVoltaicCustom INSTANCE = new AtlasHolderVoltaicCustom();
    private AtlasHolderVoltaicCustom() {}
    public static AtlasHolderVoltaicCustom initialize(TextureManager manager) { return INSTANCE; }
    public static AtlasHolderVoltaicCustom getInstance() { return INSTANCE; }
    public TextureAtlasSprite getSprite(Identifier location) {
        if(location.getPath().startsWith("block/custom/"))location=location.withPath("custom/"+location.getPath().substring("block/custom/".length()));
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(VoltaicTextureAtlases.ELECTRODYNAMICS_CUSTOM).getSprite(location);
    }
    public static TextureAtlasSprite get(Identifier location) {return INSTANCE.getSprite(location);}
}
