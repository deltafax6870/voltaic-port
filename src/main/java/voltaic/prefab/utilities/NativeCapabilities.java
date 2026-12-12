package voltaic.prefab.utilities;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/** Native capability lookups for the library's nontransactional legacy consumers. */
@SuppressWarnings("removal")
public final class NativeCapabilities {
    private NativeCapabilities() {}
    public static @Nullable IFluidHandler fluidBlock(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity entity, @Nullable Direction side) {
        var handler=level.getCapability(Capabilities.Fluid.BLOCK,pos,state,entity,side);
        return handler==null ? null : IFluidHandler.of(handler);
    }
    public static @Nullable IItemHandler itemBlock(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity entity, @Nullable Direction side) {
        var handler=level.getCapability(Capabilities.Item.BLOCK,pos,state,entity,side);
        return handler==null ? null : IItemHandler.of(handler);
    }
}
