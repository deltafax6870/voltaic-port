package voltaic.api.screen.component;

import javax.annotation.Nullable;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.fluids.IFluidTank;

@FunctionalInterface
public interface FluidTankSupplier {
    @Nullable
    IFluidTank getTank();
}