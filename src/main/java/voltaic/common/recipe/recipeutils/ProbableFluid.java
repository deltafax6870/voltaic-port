package voltaic.common.recipe.recipeutils;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;

public class ProbableFluid extends AbstractProbable<FluidStack> {

    public static final Codec<ProbableFluid> CODEC = RecordCodecBuilder.create(instance -> instance
	    .group(BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid")
		    .forGetter(instance0 -> instance0.template.fluid().value()),
		    Codec.INT.fieldOf("amount").forGetter(instance0 -> instance0.template.amount()),
		    Codec.DOUBLE.fieldOf("chance").forGetter(ProbableFluid::getChance))
	    .apply(instance, (fluid, amt, chance) -> new ProbableFluid(new FluidStackTemplate(fluid, amt), chance)));

    public static final Codec<List<ProbableFluid>> LIST_CODEC = CODEC.listOf();

    public static final StreamCodec<RegistryFriendlyByteBuf, ProbableFluid> STREAM_CODEC = new StreamCodec<>() {
	@Override
	public ProbableFluid decode(RegistryFriendlyByteBuf buf) {
	    return new ProbableFluid(FluidStackTemplate.STREAM_CODEC.decode(buf), buf.readDouble());
	}

	@Override
	public void encode(RegistryFriendlyByteBuf buf, ProbableFluid fluid) {
	    FluidStackTemplate.STREAM_CODEC.encode(buf, fluid.template);
	    buf.writeDouble(fluid.getChance());
	}
    };

    public static final StreamCodec<RegistryFriendlyByteBuf, List<ProbableFluid>> LIST_STREAM_CODEC = new StreamCodec<>() {

	@Override
	public void encode(RegistryFriendlyByteBuf buf, List<ProbableFluid> probable) {
	    buf.writeInt(probable.size());
	    for (ProbableFluid fluid : probable) {
		STREAM_CODEC.encode(buf, fluid);
	    }
	}

	@Override
	public List<ProbableFluid> decode(RegistryFriendlyByteBuf buf) {
	    int count = buf.readInt();
	    List<ProbableFluid> fluids = new ArrayList<>();
	    for (int i = 0; i < count; i++) {
		fluids.add(STREAM_CODEC.decode(buf));
	    }
	    return fluids;
	}
    };

    public static final List<ProbableFluid> NONE = List.of();

    public ProbableFluid(FluidStack stack, double chance) {
        this(FluidStackTemplate.fromNonEmptyStack(stack),chance);
    }

    private final FluidStackTemplate template;
    public ProbableFluid(FluidStackTemplate template,double chance){super(template::create,chance);this.template=template;}

    public FluidStack roll() {
	double random = nextRoll();
	if (passesChance(random)) {
            FluidStack stack=getFullStack();
	    double amount = isGuaranteed() ? stack.getAmount() : stack.getAmount() * random;
	    int fluidAmount = (int) Math.ceil(amount);
	    return stack.copyWithAmount(fluidAmount);
	}
	return FluidStack.EMPTY;
    }

}
