package voltaic;

import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.type.*;
import voltaic.prefab.utilities.*;

class NativeTransferTest {
    @Test void energyViewsShareDetachedStateAndRollbackNestedTransfers() {
        double[] stored={100};int[] notifications={0};
        var journal=new NativeStorageJournal<Double>(()->stored[0],value->{stored[0]=value;notifications[0]++;},value->value,Double::equals);
        var legacy=new net.neoforged.neoforge.energy.IEnergyStorage(){
            public int receiveEnergy(int amount,boolean simulate){int accepted=(int)Math.min(amount,1000-journal.current());if(!simulate)journal.replace(journal.current()+accepted);return accepted;}
            public int extractEnergy(int amount,boolean simulate){int extracted=(int)Math.min(amount,journal.current());if(!simulate)journal.replace(journal.current()-extracted);return extracted;}
            public int getEnergyStored(){return journal.current().intValue();}public int getMaxEnergyStored(){return 1000;}public boolean canExtract(){return true;}public boolean canReceive(){return true;}
        };
        var input=NativeTransfers.energy(legacy,journal,journal::current,()->1000);var output=NativeTransfers.energy(legacy,journal,journal::current,()->1000);
        try(var outer=Transaction.openRoot()){
            assertEquals(250,input.insert(250,outer));assertEquals(350,output.getAmountAsLong());assertEquals(100,stored[0]);
            try(var inner=Transaction.open(outer)){assertEquals(75,output.extract(75,inner));}
            assertEquals(350,input.getAmountAsLong());assertEquals(0,notifications[0]);
        }
        assertEquals(100,stored[0]);assertEquals(100,input.getAmountAsLong());assertEquals(0,notifications[0]);
        try(var transaction=Transaction.openRoot()){assertEquals(900,input.insert(1000,transaction));transaction.commit();}
        assertEquals(1000,stored[0]);assertEquals(1,notifications[0]);
    }
}
