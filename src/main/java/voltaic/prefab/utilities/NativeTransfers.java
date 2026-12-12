package voltaic.prefab.utilities;

import java.util.*;
import java.util.function.*;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.transfer.*;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.*;

/** Transactional native views over authored storage and its unchanged sided insertion/extraction rules. */
@SuppressWarnings("removal")
public final class NativeTransfers {
    private NativeTransfers() {}
    public static EnergyHandler energy(IEnergyStorage legacy,SnapshotJournal<?> snapshots,DoubleSupplier stored,DoubleSupplier capacity) {
        return new EnergyHandler() {
            @Override public long getAmountAsLong(){return (long)Math.max(0,stored.getAsDouble());}
            @Override public long getCapacityAsLong(){return (long)Math.max(0,capacity.getAsDouble());}
            @Override public int insert(int amount,TransactionContext transaction){
                TransferPreconditions.checkNonNegative(amount);int accepted=legacy.receiveEnergy(amount,true);
                if(accepted==0)return 0;snapshots.updateSnapshots(transaction);return legacy.receiveEnergy(amount,false);
            }
            @Override public int extract(int amount,TransactionContext transaction){
                TransferPreconditions.checkNonNegative(amount);int accepted=legacy.extractEnergy(amount,true);
                if(accepted==0)return 0;snapshots.updateSnapshots(transaction);return legacy.extractEnergy(amount,false);
            }
        };
    }
}
