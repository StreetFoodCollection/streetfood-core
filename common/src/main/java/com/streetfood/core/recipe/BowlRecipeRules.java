package com.streetfood.core.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Metadata for the GUI's action and context-dependent container accounting. */
public record BowlRecipeRules(Action action, Optional<ResourceLocation> outputVessel,
                             Map<ResourceLocation, ResourceLocation> packagedRemainders) {
    public static final BowlRecipeRules DEFAULT = new BowlRecipeRules(Action.MIX, Optional.empty(), Map.of());
    public static final Codec<BowlRecipeRules> CODEC = RecordCodecBuilder.create(i -> i.group(
        Action.CODEC.optionalFieldOf("action", Action.MIX).forGetter(BowlRecipeRules::action),
        ResourceLocation.CODEC.optionalFieldOf("output_vessel").forGetter(BowlRecipeRules::outputVessel),
        Codec.unboundedMap(ResourceLocation.CODEC, ResourceLocation.CODEC)
            .optionalFieldOf("packaged_remainders", Map.of()).forGetter(BowlRecipeRules::packagedRemainders)
    ).apply(i, BowlRecipeRules::new));

    public BowlRecipeRules {
        packagedRemainders = Map.copyOf(packagedRemainders);
    }

    public enum Action implements StringRepresentable {
        MIX, BLEND, WHISK, KNEAD, MARINATE, FERMENT, CURDLE, START;

        public static final Codec<Action> CODEC = StringRepresentable.fromEnum(Action::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
