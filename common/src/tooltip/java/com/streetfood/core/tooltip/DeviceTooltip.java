package com.streetfood.core.tooltip;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.streetfood.core.device.DeviceInformation;
import com.streetfood.core.device.DeviceInformation.Product;
import com.streetfood.core.device.DeviceInformation.Snapshot;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

final class DeviceTooltip {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("streetfood_core", "mixing_bowl_info");
    private static final String KEY = ID.toString();
    private static final Codec<Product> PRODUCT = RecordCodecBuilder.create(instance -> instance.group(
        ComponentSerialization.CODEC.fieldOf("name").forGetter(Product::name),
        Codec.intRange(1, Integer.MAX_VALUE).fieldOf("quantity").forGetter(Product::quantity),
        ComponentSerialization.CODEC.optionalFieldOf("vessel").forGetter(Product::vessel)
    ).apply(instance, Product::new));
    private static final Codec<Snapshot> SNAPSHOT = RecordCodecBuilder.create(instance -> instance.group(
        PRODUCT.optionalFieldOf("product").forGetter(Snapshot::product),
        Codec.BOOL.fieldOf("buffer").forGetter(Snapshot::showBuffer),
        Codec.INT.fieldOf("elapsed").forGetter(Snapshot::elapsedTicks),
        Codec.INT.fieldOf("total").forGetter(Snapshot::totalTicks),
        ComponentSerialization.CODEC.listOf().fieldOf("lines").forGetter(Snapshot::lines)
    ).apply(instance, Snapshot::new));

    static void write(CompoundTag data, BlockEntity target, HolderLookup.Provider registry) {
        if (!(target instanceof DeviceInformation device)) return;
        SNAPSHOT.encodeStart(registry.createSerializationContext(NbtOps.INSTANCE), device.deviceInformation())
            .result().ifPresent(snapshot -> {
                CompoundTag payload = new CompoundTag();
                payload.putLong("position", target.getBlockPos().asLong());
                payload.put("snapshot", snapshot);
                data.put(KEY, payload);
            });
    }

    static Optional<Snapshot> read(CompoundTag data, BlockPos position, HolderLookup.Provider registry) {
        CompoundTag payload = data.getCompound(KEY);
        if (!payload.contains("snapshot") || payload.getLong("position") != position.asLong()) return Optional.empty();
        return SNAPSHOT.parse(registry.createSerializationContext(NbtOps.INSTANCE), payload.get("snapshot")).result();
    }

    static void append(Snapshot snapshot, Consumer<Component> line) {
        if (snapshot.showBuffer()) snapshot.product().ifPresentOrElse(product -> {
            line.accept(Component.translatable("tooltip.streetfood_core.mixing_bowl.product", product.name(), product.quantity()));
            product.vessel().ifPresent(vessel ->
                line.accept(Component.translatable("tooltip.streetfood_core.mixing_bowl.vessel", vessel)));
        }, () -> line.accept(Component.translatable("tooltip.streetfood_core.mixing_bowl.empty")));
        snapshot.lines().forEach(line);
    }
}
