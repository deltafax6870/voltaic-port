package voltaic.client.particle.fluid;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;

public class ParticleFluid extends SingleQuadParticle {
    public ParticleFluid(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
	super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprite);
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
	return SingleQuadParticle.Layer.bySprite(sprite);
    }
}
