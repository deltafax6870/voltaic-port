package voltaic.client.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import voltaic.common.fluid.SimpleWaterBasedFluidType;

public class SWBFClientExtensions implements IClientFluidTypeExtensions {

    private final SimpleWaterBasedFluidType fluidType;

    public SWBFClientExtensions(SimpleWaterBasedFluidType fluidType) {
	this.fluidType = fluidType;
    }

    public Identifier getStillTexture() {
	return fluidType.texture;
    }

    public Identifier getFlowingTexture() {
	return fluidType.texture;
    }

    public int getTintColor() {
	return fluidType.color.color();
    }

    public int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
	return getTintColor();
    }

}
