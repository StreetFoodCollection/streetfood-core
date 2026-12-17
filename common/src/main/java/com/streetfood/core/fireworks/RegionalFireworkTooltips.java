package com.streetfood.core.fireworks;

import com.streetfood.core.content.ModContent;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;

/** Adapts the native tooltip output for one stack at a time. */
public final class RegionalFireworkTooltips {
    private RegionalFireworkTooltips() {}

    public static Consumer<Component> star(ItemStack stack, Consumer<Component> output) {
        var pattern = RegionalFireworks.starPatternId(stack).flatMap(RegionalFireworks::find).orElse(null);
        if (pattern == null) {
            return output;
        }
        return new Consumer<>() {
            private boolean first = true;

            @Override
            public void accept(Component line) {
                if (first) {
                    first = false;
                    output.accept(Component.translatable(pattern.shapeTranslationKey()).setStyle(line.getStyle()));
                } else {
                    output.accept(line);
                }
            }
        };
    }

    public static Consumer<Component> rocket(ItemStack stack, Fireworks fireworks, Consumer<Component> output) {
        var data = stack.get(ModContent.REGIONAL_FIREWORK.get());
        var explosions = fireworks.explosions();
        if (data == null || data.patterns().size() != explosions.size()) {
            return output;
        }

        return new Consumer<>() {
            private int index;

            @Override
            public void accept(Component line) {
                // In 1.21.1 only shape lines have this top-level translation. Flight uses a
                // different key and the native details have an outer literal indentation.
                if (index < explosions.size() && line.getContents().equals(explosions.get(index).shape().getName().getContents())) {
                    var explosion = explosions.get(index);
                    var id = data.patterns().get(index++);
                    if (explosion.shape() == FireworkExplosion.Shape.SMALL_BALL) {
                        var pattern = id.flatMap(RegionalFireworks::find).orElse(null);
                        if (pattern != null) {
                            output.accept(Component.translatable(pattern.shapeTranslationKey()).setStyle(line.getStyle()));
                            return;
                        }
                    }
                }
                output.accept(line);
            }
        };
    }
}
