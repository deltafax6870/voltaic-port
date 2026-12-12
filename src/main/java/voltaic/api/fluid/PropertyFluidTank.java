package voltaic.api.fluid;

import java.util.function.Predicate;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import voltaic.Voltaic;
import voltaic.prefab.properties.types.PropertyTypes;
import voltaic.prefab.properties.variant.SingleProperty;
import voltaic.prefab.tile.GenericTile;

/**
 * Modification of the FluidTank class incorporating the property system. The
 * protected constructor should remain protected
 * 
 * @author skip999
 *
 */
public class PropertyFluidTank extends FluidTank implements net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.fluid.FluidResource> {

    private final voltaic.prefab.utilities.NativeStorageJournal<FluidStack> nativeSnapshots;

    protected SingleProperty<FluidStack> fluidStackProperty;
    protected SingleProperty<Integer> capacityProperty;
    protected GenericTile holder;

    public PropertyFluidTank(int capacity, GenericTile holder, String key) {
	super(capacity);
	this.holder = holder;
	fluidStackProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(),
		PropertyTypes.FLUID_STACK, "propertyfluidtankstack" + key, FluidStack.EMPTY));
	capacityProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(), PropertyTypes.INTEGER,
		"propertyfluidtankcapacity" + key, capacity));
            nativeSnapshots = new voltaic.prefab.utilities.NativeStorageJournal<>(()->fluidStackProperty.getValue(), value->{fluidStackProperty.setValue(value);holder.onFluidTankChange(this);}, FluidStack::copy, FluidStack::matches);
    }

    public PropertyFluidTank(int capacity, Predicate<FluidStack> validator, GenericTile holder, String key) {
	super(capacity, validator);
	this.holder = holder;
	fluidStackProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(),
		PropertyTypes.FLUID_STACK, "propertyfluidtankstack" + key, FluidStack.EMPTY));
	capacityProperty = holder.property(new SingleProperty<>(holder.getPropertyManager(), PropertyTypes.INTEGER,
		"propertyfluidtankcapacity" + key, capacity));
            nativeSnapshots = new voltaic.prefab.utilities.NativeStorageJournal<>(()->fluidStackProperty.getValue(), value->{fluidStackProperty.setValue(value);holder.onFluidTankChange(this);}, FluidStack::copy, FluidStack::matches);
    }

    protected PropertyFluidTank(PropertyFluidTank other) {
	super(other.capacity, other.validator);
	holder = other.holder;
	fluidStackProperty = other.fluidStackProperty;
	capacityProperty = other.capacityProperty;
            nativeSnapshots = other.nativeSnapshots;
    }

    public PropertyFluidTank[] asArray() {
	return new PropertyFluidTank[] { this };
    }

    @Override
    public String toString() {
	return "Fluid: " + getFluid().getFluidType().getDescriptionId() + "\nAmount: " + getFluidAmount()
		+ "\nCapacity: " + getCapacity();
    }

    public CompoundTag writeToNBT(HolderLookup.Provider lookupProvider, CompoundTag nbt) {
	CompoundTag tag = new CompoundTag();
	// TODO(1.21.8-behaviour-change): FluidStack.save(Provider) was removed in
	// 1.21.8; fluid stacks
	// now serialize through FluidStack.CODEC, so the stored "fluid" compound uses
	// the codec layout
	// ({id, amount, components}) rather than the old save() form. Unused within
	// Volt (persistence
	// runs through the synced fluidStackProperty); kept functional for dependants.
	FluidStack.CODEC.encodeStart(NbtOps.INSTANCE, getFluid()).resultOrPartial(msg -> Voltaic.LOGGER.error(msg))
		.ifPresent(encrypted -> tag.put("fluid", encrypted));
	tag.putInt("capacity", getCapacity());
	nbt.put(fluidStackProperty.getName() + "tank", tag);
	return nbt;
    }

    public FluidTank readFromNBT(HolderLookup.Provider lookupProvider, CompoundTag nbt) {
	CompoundTag tag = nbt.getCompoundOrEmpty(fluidStackProperty.getName() + "tank");
	// TODO(1.21.8-behaviour-change): FluidStack.parseOptional removed in 1.21.8;
	// decode through
	// FluidStack.CODEC instead (see writeToNBT for the stored-layout note).
	FluidStack.CODEC.decode(NbtOps.INSTANCE, tag.getCompoundOrEmpty("fluid"))
		.resultOrPartial(msg -> Voltaic.LOGGER.error(msg)).ifPresent(decoded -> setFluid(decoded.getFirst()));
	setCapacity(tag.getIntOr("capacity", 0));
	return this;
    }

    @Override
    public PropertyFluidTank setCapacity(int capacity) {
	capacityProperty.setValue(capacity);
	onContentsChanged();
	return this;
    }

    @Override
    public int getCapacity() {
	return capacityProperty.getValue();
    }

    @Override
    public FluidStack getFluid() {
	return nativeSnapshots==null ? fluidStackProperty.getValue() : nativeSnapshots.current();
    }

    @Override
    public int getFluidAmount() {
	return getFluid().getAmount();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
	if (resource.isEmpty() || !isFluidValid(resource))
	    return 0;
	if (action.simulate()) {
	    if (getFluid().isEmpty())
		return Math.min(getCapacity(), resource.getAmount());
	    if (!FluidStack.isSameFluidSameComponents(getFluid(), resource))
		return 0;
	    return Math.min(getCapacity() - getFluidAmount(), resource.getAmount());
	}
	if (isEmpty()) {
	    setFluid(resource.copyWithAmount(Math.min(getCapacity(), resource.getAmount())));
	    onContentsChanged();
	    return getFluidAmount();
	}
	if (!FluidStack.isSameFluidSameComponents(getFluid(), resource))
	    return 0;
	int filled = getCapacity() - getFluidAmount();

	if (resource.getAmount() < filled) {
	    FluidStack stack = getFluid().copyWithAmount(resource.getAmount() + getFluidAmount());
	    setFluid(stack);
	    filled = resource.getAmount();
	} else {
	    setFluid(getFluid().copyWithAmount(getCapacity()));
	}
	if (filled > 0) {
	    onContentsChanged();
	}
	return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
	if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(getFluid(), resource))
	    return FluidStack.EMPTY;
	return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
	int drained = maxDrain;
	if (getFluidAmount() < drained) {
	    drained = getFluidAmount();
	}
	FluidStack stack = getFluid().copyWithAmount(drained);
	if (action.execute() && drained > 0) {
	    setFluid(getFluid().copyWithAmount(getFluidAmount() - drained));
	    onContentsChanged();
	}
	return stack;
    }

    @Override
    public void setFluid(FluidStack stack) {
        if(nativeSnapshots!=null&&nativeSnapshots.isInTransaction()){nativeSnapshots.replace(stack);return;}
	onContentsChanged();
	fluidStackProperty.setValue(stack);
    }

    @Override
    public boolean isEmpty() {
	return getFluid().isEmpty();
    }

    @Override
    public int getSpace() {
	return Math.max(0, getCapacity() - getFluidAmount());
    }

    @Override
    protected void onContentsChanged() {
	if(nativeSnapshots==null||!nativeSnapshots.isInTransaction())holder.onFluidTankChange(this);
    }

    @Override public int size(){return 1;}
    private void nativeIndex(int index){java.util.Objects.checkIndex(index,1);}
    @Override public net.neoforged.neoforge.transfer.fluid.FluidResource getResource(int index){nativeIndex(index);return net.neoforged.neoforge.transfer.fluid.FluidResource.of(getFluid());}
    @Override public long getAmountAsLong(int index){nativeIndex(index);return getFluidAmount();}
    @Override public long getCapacityAsLong(int index,net.neoforged.neoforge.transfer.fluid.FluidResource resource){nativeIndex(index);return getCapacity();}
    @Override public boolean isValid(int index,net.neoforged.neoforge.transfer.fluid.FluidResource resource){nativeIndex(index);net.neoforged.neoforge.transfer.TransferPreconditions.checkNonEmpty(resource);return isFluidValid(resource.toStack(1));}
    @Override public int insert(int index,net.neoforged.neoforge.transfer.fluid.FluidResource resource,int amount,net.neoforged.neoforge.transfer.transaction.TransactionContext transaction){
        nativeIndex(index);net.neoforged.neoforge.transfer.TransferPreconditions.checkNonEmptyNonNegative(resource,amount);if(amount==0)return 0;
        int accepted=fill(resource.toStack(amount),FluidAction.SIMULATE);if(accepted==0)return 0;
        nativeSnapshots.updateSnapshots(transaction);return fill(resource.toStack(amount),FluidAction.EXECUTE);
    }
    @Override public int extract(int index,net.neoforged.neoforge.transfer.fluid.FluidResource resource,int amount,net.neoforged.neoforge.transfer.transaction.TransactionContext transaction){
        nativeIndex(index);net.neoforged.neoforge.transfer.TransferPreconditions.checkNonEmptyNonNegative(resource,amount);if(amount==0)return 0;
        int accepted=drain(resource.toStack(amount),FluidAction.SIMULATE).getAmount();if(accepted==0)return 0;
        nativeSnapshots.updateSnapshots(transaction);return drain(resource.toStack(amount),FluidAction.EXECUTE).getAmount();
    }
}
