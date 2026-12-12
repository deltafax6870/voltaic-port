package voltaic.client.render.nativebridge;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.List;

/** Replays only surface geometry into the native destruction pass; normal subnodes were already submitted. */
public final class NativeCrumblingGeometry extends SubmitNodeStorage {
    private final SubmitNodeCollector target;
    private final ModelFeatureRenderer.CrumblingOverlay breaking;
    public NativeCrumblingGeometry(SubmitNodeCollector target,ModelFeatureRenderer.CrumblingOverlay breaking){this.target=target;this.breaking=breaking;}
    private void draw(PoseStack pose,SubmitNodeCollector.CustomGeometryRenderer geometry){
        target.submitCustomGeometry(pose,ModelBakery.DESTROY_TYPES.get(breaking.progress()),(root,vertices)->geometry.render(root,new SheetedDecalTextureGenerator(vertices,breaking.cameraPose(),1.0F)));
    }
    @Override public void submitCustomGeometry(PoseStack pose,RenderType type,SubmitNodeCollector.CustomGeometryRenderer geometry){if(type.affectsCrumbling())draw(pose,geometry);}
    @Override public <S> void submitModel(Model<? super S> model,S state,PoseStack pose,RenderType type,int light,int overlay,int color,TextureAtlasSprite sprite,int outline,ModelFeatureRenderer.CrumblingOverlay unused){
        if(type.affectsCrumbling())draw(pose,(root,vertices)->{
            var local=new PoseStack();local.last().set(root);model.setupAnim(state);model.renderToBuffer(local,sprite==null?vertices:sprite.wrap(vertices),light,overlay,color);
        });
    }
    @Override public void submitModelPart(ModelPart part,PoseStack pose,RenderType type,int light,int overlay,TextureAtlasSprite sprite,boolean sheeted,boolean foil,int color,ModelFeatureRenderer.CrumblingOverlay unused,int outline){
        if(type.affectsCrumbling())draw(pose,(root,vertices)->{var local=new PoseStack();local.last().set(root);part.render(local,sprite==null?vertices:sprite.wrap(vertices),light,overlay,color);});
    }
    @Override public void submitItem(PoseStack pose,ItemDisplayContext context,int light,int overlay,int outline,int[] tints,List<BakedQuad> quads,ItemStackRenderState.FoilType foil){
        draw(pose,(root,vertices)->{var instance=new QuadInstance();instance.setLightCoords(light);instance.setOverlayCoords(overlay);for(var quad:quads)if(quad.materialInfo().itemRenderType().affectsCrumbling())vertices.putBakedQuad(root,quad,instance);});
    }
    @Override public void submitBlockModel(PoseStack pose,RenderType type,List<BlockStateModelPart> parts,int[] tints,int light,int overlay,int outline){if(type.affectsCrumbling())parts(pose,parts,light,overlay);}
    @Override public void submitMultiLayerBlockModel(PoseStack pose,List<BlockStateModelPart> parts,boolean translucent,int[] tints,int light,int overlay,int outline){parts(pose,parts,light,overlay);}
    private void parts(PoseStack pose,List<BlockStateModelPart> parts,int light,int overlay){
        draw(pose,(root,vertices)->{
            var instance=new QuadInstance();instance.setLightCoords(light);instance.setOverlayCoords(overlay);
            for(var part:parts){for(var face:Direction.values())for(var quad:part.getQuads(face))vertices.putBakedQuad(root,quad,instance);for(var quad:part.getQuads(null))vertices.putBakedQuad(root,quad,instance);}
        });
    }
}
