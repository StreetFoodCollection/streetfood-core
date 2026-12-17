package com.streetfood.core.device;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Read-only display data for a device at the targeted block. */
public interface DeviceInformation {
    String PREFIX = "tooltip.streetfood_core.device.";

    Snapshot deviceInformation();

    record Product(Component name, int quantity, Optional<Component> vessel) {}

    record Snapshot(Optional<Product> product, boolean showBuffer, int elapsedTicks, int totalTicks,
                    List<Component> lines) {
        public boolean processing() {
            return totalTicks > 0;
        }
    }

    static Snapshot buffered(Optional<Product> product, String action, int elapsed, int total, boolean heat) {
        Component status = total > 0 && heat ? progress(action, elapsed, total)
            : product.isPresent() ? ready() : total > 0 ? noHeat()
            : Component.translatable("tooltip.streetfood_core.mixing_bowl.idle").withStyle(ChatFormatting.GRAY);
        return new Snapshot(product, true, elapsed, total, List.of(status));
    }

    static Snapshot status(Component... lines) {
        return status(List.of(lines));
    }

    static Snapshot status(List<Component> lines) {
        return new Snapshot(Optional.empty(), false, 0, 0, lines);
    }

    static List<Component> fuelLines(ItemStack fuel, String status) {
        var lines = new ArrayList<Component>();
        lines.add(Component.translatable(PREFIX + status));
        if (!fuel.isEmpty()) {
            lines.add(Component.translatable(PREFIX + "fuel", fuel.getHoverName(), fuel.getCount()));
        }
        return lines;
    }

    static Component progress(String action, int elapsed, int total) {
        return Component.translatable(PREFIX + "progress",
            Component.translatable(PREFIX + action).withStyle(ChatFormatting.GRAY),
            Component.literal((long) elapsed * 100 / total + "%").withStyle(ChatFormatting.WHITE));
    }

    static Component ready() {
        return Component.translatable(PREFIX + "ready").withStyle(ChatFormatting.GREEN);
    }

    static Component noHeat() {
        return Component.translatable(PREFIX + "no_heat").withStyle(ChatFormatting.RED);
    }
}
