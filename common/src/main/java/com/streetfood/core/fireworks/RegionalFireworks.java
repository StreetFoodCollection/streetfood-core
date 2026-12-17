package com.streetfood.core.fireworks;

import com.streetfood.core.content.ModContent;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;

/** Register the same addon definitions during mod initialization on dedicated servers and clients. */
public final class RegionalFireworks {
    private static final Map<ResourceLocation, RegionalFireworkPattern> PATTERNS = new ConcurrentHashMap<>();

    private RegionalFireworks() {}

    public static void register(ResourceLocation id, RegionalFireworkPattern pattern) {
        if (PATTERNS.putIfAbsent(id, pattern) != null) {
            throw new IllegalArgumentException("Duplicate regional firework pattern " + id);
        }
    }

    public static Optional<RegionalFireworkPattern> find(ResourceLocation id) {
        return Optional.ofNullable(PATTERNS.get(id));
    }

    public static List<ResourceLocation> starModels() {
        return PATTERNS.values().stream().flatMap(pattern -> pattern.starModel().stream()).distinct().toList();
    }

    public static Optional<ResourceLocation> starPatternId(ItemStack stack) {
        var explosion = stack.get(DataComponents.FIREWORK_EXPLOSION);
        var data = stack.get(ModContent.REGIONAL_FIREWORK.get());
        if (!stack.is(Items.FIREWORK_STAR) || explosion == null
                || explosion.shape() != FireworkExplosion.Shape.SMALL_BALL || data == null) {
            return Optional.empty();
        }
        return data.patternAt(0, 1);
    }

    public static ItemStack createStar(ResourceLocation id, boolean trail, boolean twinkle) {
        var pattern = PATTERNS.get(id);
        if (pattern == null) {
            return ItemStack.EMPTY;
        }
        var colors = pattern.points().stream().mapToInt(point -> point.color().getInt(0)).distinct().toArray();
        var star = new ItemStack(Items.FIREWORK_STAR);
        star.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL,
                IntList.of(colors), IntList.of(), trail, twinkle));
        star.set(ModContent.REGIONAL_FIREWORK.get(), new RegionalFireworkData(List.of(Optional.of(id))));
        star.set(DataComponents.ITEM_NAME, Component.translatable(pattern.translationKey()));
        return star;
    }
}
