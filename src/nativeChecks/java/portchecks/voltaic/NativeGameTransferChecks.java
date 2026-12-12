package portchecks.voltaic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import voltaic.api.fluid.PropertyFluidTank;
import voltaic.prefab.tile.components.type.ComponentInventory;

/** Runs after a real server world has bound the game's item and fluid components. */
@net.neoforged.fml.common.Mod("voltaic_native_checks")
public final class NativeGameTransferChecks {
    public NativeGameTransferChecks(){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(this::started);}
    private void started(net.neoforged.neoforge.event.server.ServerStartedEvent event){
        var server=event.getServer();if(!server.isDedicatedServer())return;server.execute(()->{
            try {
                for(var recipe : java.util.List.of("upgrade_basic_speed_noelectro","upgrade_advanced_speed_noelectro")) {
                    var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,net.minecraft.resources.Identifier.fromNamespaceAndPath("voltaic",recipe));
                    assertTrue(server.getRecipeManager().byKey(key).isPresent());
                }
                fluidNestedAbortAndCommitKeepComponentsAndDeferObservers();
                canonicalSidedInventoryRestoresAbortsAndOnlyNotifiesOnCommit();
                forwardingViewsShareNativeStorage();
                productionEnergyKeepsObserversOutsideTransactions();
                detachedStorageRoundTripsWithWorldRegistryLookup(server.registryAccess());
                var legacyCharge=new net.minecraft.nbt.CompoundTag();legacyCharge.putDouble("joules",123);
                assertEquals(123.0,voltaic.common.blockitem.BlockItemDescriptable.storedJoules(legacyCharge));
                var nestedCharge=new net.minecraft.nbt.CompoundTag();nestedCharge.putDouble("joules",456);
                legacyCharge.put(voltaic.prefab.properties.PropertyManager.NBT_KEY,nestedCharge);
                assertEquals(456.0,voltaic.common.blockitem.BlockItemDescriptable.storedJoules(legacyCharge));
                java.nio.file.Files.writeString(java.nio.file.Path.of("native-transfers.passed"),"Fluid and item component preservation, nested commit/abort and observer isolation passed in a real server world.\n");
                System.out.println("NATIVE_TRANSFERS_PASSED");
            }catch(Exception e){throw new IllegalStateException(e);}finally{server.halt(false);}
        });
    }
    private static void assertEquals(Object expected,Object actual){if(!java.util.Objects.equals(expected,actual))throw new AssertionError("Expected "+expected+", got "+actual);}
    private static void assertTrue(boolean value){if(!value)throw new AssertionError("Expected true");}
    private static class CountingTile extends voltaic.api.multiblock.assemblybased.TileMultiblockSlave {
        int fluidNotifications,inventoryNotifications,energyNotifications;
        CountingTile(){super(BlockPos.ZERO,voltaic.registers.VoltaicBlocks.BLOCK_MULTIBLOCK_SLAVE.get().defaultBlockState());}
        @Override public void onFluidTankChange(net.neoforged.neoforge.fluids.capability.templates.FluidTank tank){fluidNotifications++;}
        @Override public void onInventoryChange(ComponentInventory inventory,int slot){inventoryNotifications++;}
        @Override public void onEnergyChange(voltaic.prefab.tile.components.type.ComponentElectrodynamic storage){energyNotifications++;}
    }
    static void fluidNestedAbortAndCommitKeepComponentsAndDeferObservers() {
        var owner=new CountingTile();var tank=new PropertyFluidTank(1000,owner,"test");
        var water=new FluidStack(Fluids.WATER,1);water.set(DataComponents.CUSTOM_NAME,Component.literal("Tagged water"));
        var resource=FluidResource.of(water);owner.fluidNotifications=0;
        try(var outer=Transaction.openRoot()) {
            assertEquals(600,tank.insert(0,resource,600,outer));assertEquals(600,tank.getFluidAmount());
            assertEquals(0,owner.fluidNotifications);
            try(var inner=Transaction.open(outer)){assertEquals(200,tank.extract(0,resource,200,inner));assertEquals(400,tank.getFluidAmount());}
            assertEquals(600,tank.getFluidAmount());assertEquals(resource,tank.getResource(0));
        }
        assertEquals(0,tank.getFluidAmount());assertEquals(0,owner.fluidNotifications);
        try(var transaction=Transaction.openRoot()){assertEquals(700,tank.insert(0,resource,700,transaction));transaction.commit();}
        assertEquals(700,tank.getFluidAmount());assertEquals(resource,tank.getResource(0));assertEquals(1,owner.fluidNotifications);
        try(var transaction=Transaction.openRoot()){assertEquals(150,tank.extract(0,resource,150,transaction));transaction.commit();}
        assertEquals(550,tank.getFluidAmount());assertEquals(resource,tank.getResource(0));assertEquals(2,owner.fluidNotifications);
        var other=water.copy();other.set(DataComponents.CUSTOM_NAME,Component.literal("Replacement water"));var replacement=FluidResource.of(other);
        try(var transaction=Transaction.openRoot()){assertEquals(550,tank.extract(0,resource,550,transaction));assertEquals(550,tank.insert(0,replacement,550,transaction));transaction.commit();}
        assertEquals(replacement,tank.getResource(0));assertEquals(3,owner.fluidNotifications);

    }
    static void canonicalSidedInventoryRestoresAbortsAndOnlyNotifiesOnCommit() {
        var owner=new CountingTile();var inventory=new ComponentInventory(owner,ComponentInventory.InventoryBuilder.newInv().forceSize(3)).getSlots(direction->java.util.List.of(0,1,2));
        // A native worldly view uses real container policy and per-slot journals.
        var handler=new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(inventory,Direction.NORTH);
        var stack=new ItemStack(Items.DIAMOND);stack.set(DataComponents.CUSTOM_NAME,Component.literal("Tagged diamond"));
        var resource=ItemResource.of(stack);owner.inventoryNotifications=0;
        try(var outer=Transaction.openRoot()) {
            assertEquals(20,handler.insert(0,resource,20,outer));assertEquals(20,inventory.getItem(0).getCount());
            try(var inner=Transaction.open(outer)){assertEquals(8,handler.extract(0,resource,8,inner));}
            assertEquals(20,inventory.getItem(0).getCount());assertEquals(0,owner.inventoryNotifications);
        }
        assertTrue(inventory.getItem(0).isEmpty());assertEquals(0,owner.inventoryNotifications);
        try(var transaction=Transaction.openRoot()){assertEquals(11,handler.insert(0,resource,11,transaction));transaction.commit();}
        assertEquals(11,inventory.getItem(0).getCount());assertEquals(resource,handler.getResource(0));assertEquals(1,owner.inventoryNotifications);
    }

    private static class ForwardingTile extends CountingTile {
        net.neoforged.neoforge.items.IItemHandler items;
        net.neoforged.neoforge.fluids.capability.IFluidHandler fluid;
        @Override public net.neoforged.neoforge.items.IItemHandler getItemHandlerCapability(Direction side){return items;}
        @Override public net.neoforged.neoforge.fluids.capability.IFluidHandler getFluidHandlerCapability(Direction side){return fluid;}
    }
    private static void forwardingViewsShareNativeStorage() {
        var owner=new CountingTile();var inventory=new ComponentInventory(owner,ComponentInventory.InventoryBuilder.newInv().forceSize(2)).getSlots(side->java.util.List.of(0,1));
        var fluid=new PropertyFluidTank(1000,owner,"forward");
        var first=new ForwardingTile();var second=new ForwardingTile();
        first.items=new voltaic.api.inventory.IndexedSidedInvWrapper(inventory,Direction.NORTH);
        second.items=new voltaic.api.inventory.IndexedSidedInvWrapper(inventory,Direction.SOUTH);
        first.fluid=fluid;second.fluid=fluid;
        var diamonds=ItemResource.of(Items.DIAMOND);var water=FluidResource.of(Fluids.WATER);
        try(var outer=Transaction.openRoot()){
            assertEquals(12,first.getNativeItemHandlerCapability(Direction.NORTH).insert(0,diamonds,12,outer));
            assertEquals(400,first.getNativeFluidHandlerCapability(Direction.NORTH).insert(0,water,400,outer));
            try(var inner=Transaction.open(outer)){
                assertEquals(4,second.getNativeItemHandlerCapability(Direction.SOUTH).extract(0,diamonds,4,inner));
                assertEquals(100,second.getNativeFluidHandlerCapability(Direction.SOUTH).extract(0,water,100,inner));inner.commit();
            }
            assertEquals(8,inventory.getItem(0).getCount());assertEquals(300,fluid.getFluidAmount());
        }
        assertTrue(inventory.getItem(0).isEmpty());assertEquals(0,fluid.getFluidAmount());assertEquals(0,owner.fluidNotifications);assertEquals(0,owner.inventoryNotifications);
    }
    private static void productionEnergyKeepsObserversOutsideTransactions() {
        var owner=new CountingTile();
        var storage=new voltaic.prefab.tile.components.type.ComponentElectrodynamic(owner,true,true).maxJoules(1000).voltage(120);
        owner.addComponent(storage);owner.addComponent(new voltaic.prefab.tile.components.type.ComponentForgeEnergy(owner));storage.joules(100);owner.energyNotifications=0;
        var first=owner.getNativeForgeEnergyCapability(Direction.NORTH);var second=owner.getNativeForgeEnergyCapability(Direction.SOUTH);
        if(first==null||second==null)throw new AssertionError("Missing native production energy capability");
        try(var outer=Transaction.openRoot()){
            assertEquals(200,first.insert(200,outer));assertEquals(300.0,storage.getJoulesStored());
            try(var inner=Transaction.open(outer)){assertEquals(50,second.extract(50,inner));}
            assertEquals(300.0,storage.getJoulesStored());assertEquals(0,owner.energyNotifications);
        }
        assertEquals(100.0,storage.getJoulesStored());assertEquals(0,owner.energyNotifications);
        try(var transaction=Transaction.openRoot()){assertEquals(900,first.insert(1000,transaction));transaction.commit();}
        assertEquals(1000.0,storage.getJoulesStored());assertEquals(1,owner.energyNotifications);
        try(var transaction=Transaction.openRoot()){assertEquals(1000,second.extract(1000,transaction));transaction.commit();}
        assertEquals(0.0,storage.getJoulesStored());assertEquals(2,owner.energyNotifications);
    }
    private static void detachedStorageRoundTripsWithWorldRegistryLookup(net.minecraft.core.HolderLookup.Provider registries) {
        var owner=new CountingTile();var fluid=new PropertyFluidTank(1000,owner,"persist");
        var inventory=new ComponentInventory(owner,ComponentInventory.InventoryBuilder.newInv().forceSize(2));owner.addComponent(inventory);
        var taggedWater=new FluidStack(Fluids.WATER,240);taggedWater.set(DataComponents.CUSTOM_NAME,Component.literal("Saved water"));fluid.setFluid(taggedWater);
        var item=new ItemStack(Items.DIAMOND,7);item.set(DataComponents.CUSTOM_NAME,Component.literal("Saved diamond"));item.enchant(registries.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),3);inventory.setItem(1,item);
        var saved=owner.saveCustomOnly(registries);
        var loaded=new CountingTile();var loadedFluid=new PropertyFluidTank(1000,loaded,"persist");var loadedInventory=new ComponentInventory(loaded,ComponentInventory.InventoryBuilder.newInv().forceSize(2));loaded.addComponent(loadedInventory);
        loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,registries,saved));
        assertTrue(net.neoforged.neoforge.fluids.FluidStack.matches(taggedWater,loadedFluid.getFluid()));
        assertTrue(ItemStack.matches(item,loadedInventory.getItem(1)));
    }
}
