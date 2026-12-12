package portchecks.voltaic;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import voltaic.client.VoltaicClientRegister;
import voltaic.client.render.AbstractTileRenderer;
import voltaic.client.render.cape.CapeRenderer;
import voltaic.client.texture.atlas.AtlasHolderVoltaicCustom;
import voltaic.prefab.utilities.RenderingUtils;
import voltaic.prefab.utilities.math.Color;
import voltaic.registers.*;

/** Real native world, tile/item/cape submission and per-blit tint checks under a virtual display. */
@Mod(value="voltaic_native_checks",dist=Dist.CLIENT)
public final class NativeClientChecks {
    private static final AtomicInteger EXTRACTS=new AtomicInteger(),SUBMITS=new AtomicInteger(),CAPES=new AtomicInteger();
    private boolean requested,placed,overlay,screenshot;
    private int ticks;
    private volatile BlockPos placedPos;
    private volatile boolean captured;
    private volatile Throwable failure;
    private java.lang.reflect.Field capePlayers,capeGeometry;
    public NativeClientChecks(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event)->event.registerBlockEntityRenderer(VoltaicTiles.TILE_MULTI.get(),TileRenderer::new));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(this::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(this::avatar);
    }
    private void avatar(RenderPlayerEvent.Post event) {
        if(capeGeometry==null)return;
        try {
            var key=(net.minecraft.util.context.ContextKey<voltaic.client.render.nativebridge.NativeRenderBuffers.Snapshot>)capeGeometry.get(null);
            var snapshot=event.getRenderState().getRenderData(key);if(snapshot!=null&&!snapshot.draws().isEmpty())CAPES.incrementAndGet();
        }catch(Exception e){failure=e;}
    }
    private void tick(ClientTickEvent.Post event) {
        var client=Minecraft.getInstance();if(client.getOverlay()!=null)return;
        if(failure!=null)throw new AssertionError("Native client checks failed",failure);
        if(captured){try{Files.writeString(Path.of("native-client.passed"),"Native item models, actual custom atlas sprites, detached tile/item/cape submission and framebuffer tint checks passed.\n");}catch(Exception e){throw new RuntimeException(e);}System.out.println("NATIVE_VOLTAIC_CLIENT_PASSED extracts="+EXTRACTS+" submits="+SUBMITS+" capes="+CAPES);client.stop();return;}
        if(!requested) {
            if(client.screen instanceof net.neoforged.neoforge.client.gui.LoadingErrorScreen) {
                String proceed=net.neoforged.fml.i18n.FMLTranslations.parseMessage("fml.button.continue.launch");
                for(var child:client.screen.children())if(child instanceof net.minecraft.client.gui.components.Button b&&b.active&&b.getMessage().getString().equals(proceed)){b.onPress(new net.minecraft.client.input.KeyEvent(257,0,0));return;}
                throw new AssertionError("Mod loading error; refusing to continue");
            }
            if(!(client.screen instanceof TitleScreen))return;
            requested=true;var missing=client.getModelManager().getItemModel(Identifier.parse("voltaic_native_checks:missing"));int checked=0;
            for(var item:BuiltInRegistries.ITEM) {
                var id=BuiltInRegistries.ITEM.getKey(item);if(!id.getNamespace().equals("voltaic"))continue;
                if(client.getModelManager().getItemModel(id)==missing)throw new AssertionError("Missing item definition "+id);checked++;
            }
            if(checked<10)throw new AssertionError("Incomplete item registry "+checked);
            for(var id:List.of(VoltaicClientRegister.TEXTURE_WHITE,VoltaicClientRegister.TEXTURE_GAS,VoltaicClientRegister.TEXTURE_MERCURY)){
                var sprite=VoltaicClientRegister.getSprite(id);if(sprite==null||sprite.contents().name().getPath().equals("missingno"))throw new AssertionError("Missing custom sprite "+id);
            }
            var custom=AtlasHolderVoltaicCustom.get(VoltaicClientRegister.TEXTURE_GAS);if(custom.contents().name().getPath().equals("missingno"))throw new AssertionError("Managed custom atlas did not load its authored texture directory");
            System.out.println("NATIVE_VOLTAIC_ITEMS_AND_ATLAS_PASSED items="+checked);
            var settings=new net.minecraft.world.level.LevelSettings("Native Voltaic validation",net.minecraft.world.level.GameType.CREATIVE,new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.PEACEFUL,false,false),true,net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
            client.createWorldOpenFlows().createFreshLevel("native-voltaic-"+System.currentTimeMillis(),settings,new net.minecraft.world.level.levelgen.WorldOptions(12345L,false,false),net.minecraft.world.level.levelgen.presets.WorldPresets::createFlatWorldDimensions,client.screen);return;
        }
        if(client.level==null||client.player==null)return;
        try {
            if(capePlayers==null){capePlayers=CapeRenderer.class.getDeclaredField("capePlayers");capePlayers.setAccessible(true);capeGeometry=CapeRenderer.class.getDeclaredField("GEOMETRY");capeGeometry.setAccessible(true);}
            capePlayers.set(null,Map.of(client.player.getName().getString().toLowerCase(Locale.ROOT),"dev"));
        }catch(Exception e){throw new RuntimeException(e);}
        if(!placed){placed=true;client.options.setCameraType(CameraType.THIRD_PERSON_BACK);client.player.setYRot(0);client.player.setXRot(12);
            client.getSingleplayerServer().execute(()->{var server=client.getSingleplayerServer();var player=server.getPlayerList().getPlayers().getFirst();placedPos=player.blockPosition().offset(0,0,4);server.overworld().setBlockAndUpdate(placedPos,VoltaicBlocks.BLOCK_MULTISUBNODE.get().defaultBlockState());});return;}
        if(++ticks<120)return;
        if(!overlay){if(placedPos==null||!(client.level.getBlockEntity(placedPos) instanceof voltaic.api.multiblock.subnodebased.TileMultiSubnode))throw new AssertionError("Native scene tile was not replicated: "+placedPos);overlay=true;client.setScreen(new Overlay());return;}
        if(ticks<200||screenshot)return;
        if(EXTRACTS.get()<3||SUBMITS.get()<3||CAPES.get()<3)throw new AssertionError("Native scene did not submit expected detached geometry: "+EXTRACTS+" / "+SUBMITS+" / "+CAPES);
        screenshot=true;int guiWidth=client.screen.width,guiHeight=client.screen.height;
        Screenshot.takeScreenshot(client.getMainRenderTarget(),image->{try(image){
            int white=image.getPixel(24*image.getWidth()/guiWidth,48*image.getHeight()/guiHeight);
            int tinted=image.getPixel(72*image.getWidth()/guiWidth,48*image.getHeight()/guiHeight);
            checkColor(white,0xFFFFFFFF);checkColor(tinted,0xFF33CC59);
            image.writeToFile(Path.of("native-client.png"));captured=true;
        }catch(Throwable e){failure=e;}});
    }
    private static void checkColor(int actual,int expected){for(int shift:new int[]{0,8,16})if(Math.abs(((actual>>>shift)&255)-((expected>>>shift)&255))>3)throw new AssertionError("Framebuffer color mismatch "+Integer.toHexString(actual)+" vs "+Integer.toHexString(expected));}
    private static final class Overlay extends Screen {
        Overlay(){super(net.minecraft.network.chat.Component.literal("Native validation"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float a){g.fill(0,0,width,78,0xFF000000);}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float a){
            g.text(font,"Native Voltaic: atlas, deferred tile/item/cape, GUI tint",6,6,-1);
            var white=VoltaicClientRegister.whiteSprite();g.blitSprite(RenderPipelines.GUI_TEXTURED,white,8,32,32,32);
            RenderingUtils.setShaderColor(new Color(51,204,89,255));g.blitSprite(RenderPipelines.GUI_TEXTURED,white,56,32,32,32,RenderingUtils.getGuiTint());RenderingUtils.resetShaderColor();
            int index=0;for(var item:BuiltInRegistries.ITEM)if(BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("voltaic")){g.item(new ItemStack(item),100+(index%12)*20,30+(index/12)*20);index++;}
        }
    }
    private static final class TileRenderer extends AbstractTileRenderer<voltaic.api.multiblock.subnodebased.TileMultiSubnode> {
        TileRenderer(BlockEntityRendererProvider.Context context){super(context);}
        @Override public void render(voltaic.api.multiblock.subnodebased.TileMultiSubnode tile,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay,Vec3 camera){
            var nativeBlock=new net.minecraft.client.renderer.block.BlockModelRenderState();
            Minecraft.getInstance().getBlockModelResolver().update(nativeBlock,Blocks.GOLD_BLOCK.defaultBlockState(),net.minecraft.client.renderer.block.model.BlockDisplayContext.create());
            pose.pushPose();pose.translate(1,0,0);
            ((voltaic.client.render.nativebridge.NativeRenderBuffers)buffers).captureBlock(nativeBlock,pose.last(),light,overlay);
            pose.popPose();
            EXTRACTS.incrementAndGet();pose.pushPose();pose.translate(0.5,0.5,0.5);pose.scale(0.65F,0.65F,0.65F);
            var parts=new ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(Blocks.IRON_BLOCK.defaultBlockState()).collectParts(net.minecraft.util.RandomSource.create(0),parts);
            for(var part:parts)RenderingUtils.renderModel(part,net.minecraft.client.renderer.chunk.ChunkSectionLayer.SOLID,pose,buffers,light,overlay);
            pose.popPose();pose.pushPose();pose.translate(0.5,1.25,0.5);pose.scale(0.7F,0.7F,0.7F);renderItem(new ItemStack(Items.DIAMOND),ItemDisplayContext.FIXED,light,overlay,pose,buffers,tile.getLevel(),0);pose.popPose();
            RenderingUtils.renderSolidColorBox(pose,Minecraft.getInstance(),buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entitySolid(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS)),new AABB(0.15,0.1,0.1,0.3,0.85,0.9),0.2F,0.8F,0.3F,1,light,overlay,RenderingUtils.ALL_FACES);
        }
        @Override public void submit(voltaic.client.render.nativebridge.NativeTileRenderState state,PoseStack pose,SubmitNodeCollector output,net.minecraft.client.renderer.state.level.CameraRenderState camera){if(state.geometry==null||state.geometry.draws().size()<4)throw new AssertionError("Tile geometry was not frozen");SUBMITS.incrementAndGet();super.submit(state,pose,output,camera);}
    }
}
