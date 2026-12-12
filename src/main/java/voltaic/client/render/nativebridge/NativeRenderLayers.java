package voltaic.client.render.nativebridge;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;

/** Preserve declared block layers through native quad materials rather than removed global layer maps. */
public final class NativeRenderLayers {
    private static final Map<Block,ChunkSectionLayer> LAYERS=new ConcurrentHashMap<>();
    private NativeRenderLayers() {}
    public static void register(Block block,ChunkSectionLayer layer){LAYERS.put(Objects.requireNonNull(block),Objects.requireNonNull(layer));}
    public static void apply(Map<BlockState,BlockStateModel> models) {
        var shared=new IdentityHashMap<BlockStateModel,Map<ChunkSectionLayer,LayerModel>>();
        models.replaceAll((state,model)->{
            var layer=LAYERS.get(state.getBlock());if(layer==null)return model;
            return shared.computeIfAbsent(model,k->new EnumMap<>(ChunkSectionLayer.class)).computeIfAbsent(layer,l->new LayerModel(model,l));
        });
    }
    private static int flags(int original,ChunkSectionLayer layer){return (original&~BakedQuad.FLAG_TRANSLUCENT)|(layer.translucent()?BakedQuad.FLAG_TRANSLUCENT:0);}
    private static final class LayerModel implements DynamicBlockStateModel {
        private final BlockStateModel original;
        private final ChunkSectionLayer layer;
        private final Map<BakedQuad,BakedQuad> quads=new ConcurrentHashMap<>();
        LayerModel(BlockStateModel original,ChunkSectionLayer layer){this.original=original;this.layer=layer;}
        @Override public Object createGeometryKey(BlockAndTintGetter level,BlockPos pos,BlockState state,RandomSource random){return original.createGeometryKey(level,pos,state,random);}
        @Override public void collectParts(BlockAndTintGetter level,BlockPos pos,BlockState state,RandomSource random,List<BlockStateModelPart> result) {
            var parts=new ArrayList<BlockStateModelPart>();original.collectParts(level,pos,state,random,parts);
            for(var part:parts)result.add(new LayerPart(part,this));
        }
        BakedQuad convert(BakedQuad q) {
            if(q.materialInfo().layer()==layer)return q;
            if(quads.size()>4096)quads.clear();
            return quads.computeIfAbsent(q,key->{
                var m=key.materialInfo();var changed=new BakedQuad.MaterialInfo(m.sprite(),layer,m.itemRenderType(),m.tintIndex(),m.shade(),m.lightEmission(),m.ambientOcclusion());
                return new BakedQuad(key.position0(),key.position1(),key.position2(),key.position3(),key.packedUV0(),key.packedUV1(),key.packedUV2(),key.packedUV3(),key.direction(),changed,key.bakedNormals(),key.bakedColors());
            });
        }
        @Override public Material.Baked particleMaterial(){var m=original.particleMaterial();return new Material.Baked(m.sprite(),layer.translucent());}
        @Override public Material.Baked particleMaterial(BlockAndTintGetter level,BlockPos pos,BlockState state){var m=original.particleMaterial(level,pos,state);return new Material.Baked(m.sprite(),layer.translucent());}
        @Override public int materialFlags(){return flags(original.materialFlags(),layer);}
        @Override public int materialFlags(BlockAndTintGetter level,BlockPos pos,BlockState state){return flags(original.materialFlags(level,pos,state),layer);}
    }
    private record LayerPart(BlockStateModelPart original,LayerModel owner) implements BlockStateModelPart {
        @Override public java.util.List<BakedQuad> getQuads(net.minecraft.core.Direction face){return original.getQuads(face).stream().map(owner::convert).toList();}
        @Override public boolean useAmbientOcclusion(){return original.useAmbientOcclusion();}
        @Override public net.minecraft.util.TriState ambientOcclusion(){return original.ambientOcclusion();}
        @Override public Material.Baked particleMaterial(){var m=original.particleMaterial();return new Material.Baked(m.sprite(),owner.layer.translucent());}
        @Override public int materialFlags(){return flags(original.materialFlags(),owner.layer);}
    }
}
