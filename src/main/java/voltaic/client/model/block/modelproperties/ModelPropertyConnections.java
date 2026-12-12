package voltaic.client.model.block.modelproperties;

import java.util.Objects;
import java.util.function.Supplier;
import net.neoforged.neoforge.model.data.ModelData;
import net.neoforged.neoforge.model.data.ModelProperty;
import voltaic.common.block.connect.EnumConnectType;

public class ModelPropertyConnections extends ModelProperty<Supplier<EnumConnectType[]>> {
    public static final ModelPropertyConnections INSTANCE=new ModelPropertyConnections();
    public static Snapshot snapshot(ModelData data) {
        if(!data.has(INSTANCE))return null;
        var supplier=data.get(INSTANCE);
        return supplier instanceof Snapshot snapshot?snapshot:new Snapshot(supplier.get());
    }
    /** Six two-bit values, independent of the publishing tile and its mutable array. */
    public static final class Snapshot implements Supplier<EnumConnectType[]> {
        private static final EnumConnectType[] TYPES=EnumConnectType.values();
        public static final Snapshot EMPTY=new Snapshot(new EnumConnectType[0]);
        private final int packed;
        public Snapshot(EnumConnectType[] connections) {
            if(connections.length>6)throw new IllegalArgumentException("A connection snapshot has at most six directions");
            int value=connections.length<<12;
            for(int i=0;i<connections.length;i++){
                int ordinal=Objects.requireNonNull(connections[i]).ordinal();
                if(ordinal>=4)throw new IllegalArgumentException("Connection kind exceeds the snapshot encoding");
                value|=ordinal<<(i*2);
            }
            packed=value;
        }
        public int size(){return packed>>>12;}
        public EnumConnectType at(int index){Objects.checkIndex(index,size());return TYPES[(packed>>>(index*2))&3];}
        @Override public EnumConnectType[] get(){var result=new EnumConnectType[size()];for(int i=0;i<result.length;i++)result[i]=at(i);return result;}
        @Override public boolean equals(Object other){return other instanceof Snapshot snapshot&&snapshot.packed==packed;}
        @Override public int hashCode(){return Integer.rotateLeft(packed*0x9e3779b9,13);}
    }
}
