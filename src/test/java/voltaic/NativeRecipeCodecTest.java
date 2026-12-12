package voltaic;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import voltaic.common.recipe.*;
import voltaic.common.recipe.categories.fluid2fluid.*;
import voltaic.common.recipe.recipeutils.*;

/** Decode during the test bootstrap, before the world's item/fluid components are bound. */
class NativeRecipeCodecTest {
    static final class FluidRecipe extends Fluid2FluidRecipe {
        static final Fluid2FluidRecipeSerializer<FluidRecipe> SERIALIZER=new Fluid2FluidRecipeSerializer<>(FluidRecipe::new);
        FluidRecipe(String group,List<FluidIngredient> inputs,FluidStackTemplate output,double experience,int ticks,double usage,List<ProbableItem> items,List<ProbableFluid> fluids,List<ProbableGas> gases){super(group,inputs,output,experience,ticks,usage,items,fluids,gases);}
        @Override public RecipeSerializer<FluidRecipe> getSerializer(){return SERIALIZER.asNative();}
        @Override public RecipeType<FluidRecipe> getType(){return new VoltaicRecipeType<>(net.minecraft.resources.Identifier.parse("voltaic:test_fluid"));}
    }
    @Test void fluidMachineRecipesDecodeWithoutConstructingMutableStacks() {
        var json=JsonParser.parseString("""
                {"group":"test","fluidinputs":[{"fluid":"minecraft:water","amount":250}],
                 "output":{"id":"minecraft:lava","amount":500},"ticks":20,"usagepertick":12,
                 "fluidbi":[{"fluid":"minecraft:water","amount":10,"chance":0.5}],
                 "itembi":[{"item":{"id":"minecraft:diamond","count":2},"chance":0.25}]}
                """);
        var recipe=FluidRecipe.SERIALIZER.codec().codec().parse(JsonOps.INSTANCE,json).getOrThrow();
        assertEquals("test",recipe.group());assertEquals(500,recipe.getFluidRecipeOutputTemplate().amount());
        assertEquals(250,recipe.getFluidIngredients().getFirst().getAmount());
        assertEquals(0.5,recipe.getFluidBiproducts().getFirst().getChance());
        assertEquals(2,recipe.getItemBiproducts().getFirst().getTemplate().count());
        var encoded=FluidRecipe.SERIALIZER.codec().codec().encodeStart(JsonOps.INSTANCE,recipe).getOrThrow();
        var decoded=FluidRecipe.SERIALIZER.codec().codec().parse(JsonOps.INSTANCE,encoded).getOrThrow();
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY));
        try {
            FluidRecipe.SERIALIZER.streamCodec().encode(buffer,recipe);
            var network=FluidRecipe.SERIALIZER.streamCodec().decode(buffer);
            assertEquals(recipe.getFluidRecipeOutputTemplate(),network.getFluidRecipeOutputTemplate());
            assertEquals(recipe.getItemBiproducts().getFirst().getTemplate(),network.getItemBiproducts().getFirst().getTemplate());
        } finally {buffer.release();}
        assertEquals(recipe.getFluidRecipeOutputTemplate(),decoded.getFluidRecipeOutputTemplate());
        assertEquals(recipe.getItemBiproducts().getFirst().getTemplate(),decoded.getItemBiproducts().getFirst().getTemplate());
    }
}
