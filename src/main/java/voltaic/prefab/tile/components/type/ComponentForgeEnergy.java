package voltaic.prefab.tile.components.type;

import javax.annotation.Nullable;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.energy.IEnergyStorage;
import voltaic.Voltaic;
import voltaic.api.electricity.ICapabilityElectrodynamic;
import voltaic.prefab.tile.GenericTile;
import voltaic.prefab.tile.components.CapabilityInputType;
import voltaic.prefab.tile.components.IComponent;
import voltaic.prefab.tile.components.IComponentType;
import voltaic.prefab.utilities.object.TransferPack;

public class ComponentForgeEnergy implements IComponent {

    private final GenericTile holder;

    private final ComponentElectrodynamic electro;

    public ComponentForgeEnergy(GenericTile holder) {
	this.holder = holder;
	if (!holder.hasComponent(IComponentType.Electrodynamic))
	    throw new RuntimeException(
		    "You must define a ComponentElectrodynamic before defining a ComponentForgeEnergy!");
	electro = holder.<ComponentElectrodynamic>getComponent(IComponentType.Electrodynamic).get();
    }

    @Override
    public IComponentType getType() {
	return IComponentType.ForgeEnergy;
    }

    @Override
    public GenericTile getHolder() {
	return holder;
    }

    @Nullable
    public IEnergyStorage getCap(@Nullable Direction side, CapabilityInputType type) {
	if (!Voltaic.isForgeEnergyEnabled() || side == null)
	    return null;

	ICapabilityElectrodynamic electrodynamic = electro.getCapability(side, type);
	return electrodynamic == null ? null : new ElectrodynamicWrapper(electrodynamic,electro);

    }

    private static final class ElectrodynamicWrapper implements IEnergyStorage, net.neoforged.neoforge.transfer.energy.EnergyHandler {

	private final ICapabilityElectrodynamic electro;

	private final net.neoforged.neoforge.transfer.energy.EnergyHandler nativeHandler;
        private ElectrodynamicWrapper(ICapabilityElectrodynamic electro,ComponentElectrodynamic storage) {
            this.electro = electro;
            this.nativeHandler=voltaic.prefab.utilities.NativeTransfers.energy(this,storage.nativeSnapshots,storage::getJoulesStored,storage::getMaxJoulesStored);
	}

        @Override public long getAmountAsLong(){return nativeHandler.getAmountAsLong();}
        @Override public long getCapacityAsLong(){return nativeHandler.getCapacityAsLong();}
        @Override public int insert(int amount,net.neoforged.neoforge.transfer.transaction.TransactionContext transaction){return nativeHandler.insert(amount,transaction);}
        @Override public int extract(int amount,net.neoforged.neoforge.transfer.transaction.TransactionContext transaction){return nativeHandler.extract(amount,transaction);}

	@Override
	public int receiveEnergy(int toReceive, boolean simulate) {
	    return (int) Math.ceil(electro
		    .receivePower(TransferPack.joulesVoltage(toReceive, electro.getVoltage()), simulate).getJoules());
	}

	@Override
	public int extractEnergy(int toExtract, boolean simulate) {
	    return (int) electro.extractPower(TransferPack.joulesVoltage(toExtract, electro.getVoltage()), simulate)
		    .getJoules();
	}

	@Override
	public int getEnergyStored() {
	    return (int) electro.getJoulesStored();
	}

	@Override
	public int getMaxEnergyStored() {
	    return (int) electro.getMaxJoulesStored();
	}

	@Override
	public boolean canExtract() {
	    return electro.isEnergyProducer();
	}

	@Override
	public boolean canReceive() {
	    return electro.isEnergyReceiver();
	}
    }

}
