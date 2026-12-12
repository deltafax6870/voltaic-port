package voltaic.client.render.nativebridge;

import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;

/** Freezes tile geometry and native item layers before deferred render submission. */
public final class NativeRenderBuffers implements MultiBufferSource {
    private final Map<RenderType,NativeVertexRecorder> raw=new LinkedHashMap<>();
    private final List<Draw> draws=new ArrayList<>();
    private boolean frozen;
    @Override public VertexConsumer getBuffer(RenderType type) {
        if(frozen)throw new IllegalStateException("Geometry capture is frozen");
        return raw.computeIfAbsent(type,t->new NativeVertexRecorder());
    }
    public void captureModel(BlockStateModelPart part,RenderType type,PoseStack.Pose pose,int light,int overlay) {
        if(frozen)throw new IllegalStateException("Geometry capture is frozen");
        var quads=new ArrayList<net.minecraft.client.resources.model.geometry.BakedQuad>();
        quads.addAll(part.getQuads(null));
        for(var face:net.minecraft.core.Direction.values())quads.addAll(part.getQuads(face));
        var frozenQuads=List.copyOf(quads);var local=pose.copy();
        draws.add((root,collector)->collector.submitCustomGeometry(root,type,(parent,vertices)->{
            var scratch=new PoseStack();compose(scratch.last(),parent,local);
            var instance=new QuadInstance();instance.setLightCoords(light);instance.setOverlayCoords(overlay);
            for(var quad:frozenQuads)vertices.putBakedQuad(scratch.last(),quad,instance);
        }));
    }
    public void captureItem(ItemStackRenderState item,PoseStack.Pose pose,int light,int overlay) {
        if(frozen)throw new IllegalStateException("Geometry capture is frozen");
        var local=pose.copy();
        draws.add((root,collector)->{var scratch=new PoseStack();compose(scratch.last(),root.last(),local);item.submit(scratch,collector,light,overlay,0);});
    }
    /** Captures a resolved native block model, including its tint and special-model layers. */
    public void captureBlock(net.minecraft.client.renderer.block.BlockModelRenderState block,PoseStack.Pose pose,int light,int overlay) {
        if(frozen)throw new IllegalStateException("Geometry capture is frozen");
        var local=pose.copy();
        draws.add((root,collector)->{var scratch=new PoseStack();compose(scratch.last(),root.last(),local);block.submit(scratch,collector,light,overlay,0);});
    }
    public Snapshot freeze() {
        if(frozen)throw new IllegalStateException("Geometry capture is frozen");frozen=true;
        raw.forEach((type,vertices)->{var replay=vertices.freeze();if(!vertices.isEmpty())draws.add((root,collector)->collector.submitCustomGeometry(root,type,replay::accept));});
        return new Snapshot(List.copyOf(draws));
    }
    private static void compose(PoseStack.Pose destination,PoseStack.Pose root,PoseStack.Pose local) {
        destination.set(root);destination.mulPose(local.pose());destination.normal().set(root.normal()).mul(local.normal());
    }
    @FunctionalInterface public interface Draw {void submit(PoseStack pose,SubmitNodeCollector collector);}
    public record Snapshot(List<Draw> draws) {
        public void submit(PoseStack pose,SubmitNodeCollector collector){for(var draw:draws)draw.submit(pose,collector);}
    }
}
