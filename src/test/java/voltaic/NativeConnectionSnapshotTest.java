package voltaic;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.neoforged.neoforge.model.data.ModelData;
import voltaic.client.model.block.modelproperties.ModelPropertyConnections;
import voltaic.common.block.connect.EnumConnectType;

class NativeConnectionSnapshotTest {
    @Test void allDirectionalShapesHaveIndependentValueKeys() {
        var values=EnumConnectType.values();var keys=new HashSet<ModelPropertyConnections.Snapshot>();
        for(int encoded=0;encoded<729;encoded++) {
            int number=encoded;var connections=new EnumConnectType[6];
            for(int i=0;i<6;i++){connections[i]=values[number%3];number/=3;}
            var snapshot=new ModelPropertyConnections.Snapshot(connections);
            assertArrayEquals(connections,snapshot.get());assertTrue(keys.add(snapshot));
            var data=ModelData.builder().with(ModelPropertyConnections.INSTANCE,snapshot).build();
            assertSame(snapshot,ModelPropertyConnections.snapshot(data));
            assertEquals(snapshot,new ModelPropertyConnections.Snapshot(connections));
            Arrays.fill(connections,EnumConnectType.NONE);
            var consumerCopy=snapshot.get();Arrays.fill(consumerCopy,EnumConnectType.INVENTORY);
            assertEquals(snapshot,ModelPropertyConnections.snapshot(data));
        }
        assertEquals(729,keys.size());assertNull(ModelPropertyConnections.snapshot(ModelData.EMPTY));
    }
    @Test void publicationAndConsumerArraysCannotMutateTheSnapshot() {
        var source=new EnumConnectType[]{EnumConnectType.WIRE,EnumConnectType.INVENTORY,EnumConnectType.NONE};
        var snapshot=new ModelPropertyConnections.Snapshot(source);source[0]=EnumConnectType.NONE;
        var copy=snapshot.get();copy[1]=EnumConnectType.NONE;
        assertEquals(EnumConnectType.WIRE,snapshot.at(0));assertEquals(EnumConnectType.INVENTORY,snapshot.at(1));
        assertThrows(IndexOutOfBoundsException.class,()->snapshot.at(3));
    }
}
