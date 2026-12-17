package com.streetfood.core.client;

import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class UncontainedSprites {
    private static final Logger LOGGER = LoggerFactory.getLogger(UncontainedSprites.class);
    private static volatile Map<ResourceLocation, ResourceLocation> sprites = Map.of();

    private UncontainedSprites() {}

    static void reload(ResourceManager manager) {
        sprites = load(manager);
    }

    static Map<ResourceLocation, ResourceLocation> load(ResourceManager manager) {
        var result = new HashMap<ResourceLocation, ResourceLocation>();
        var resources = manager.listResources("bowl_uncontained_sprites", id -> id.getPath().endsWith(".json"));
        for (var id : resources.keySet().stream().sorted().toList()) {
            try (var reader = resources.get(id).openAsReader()) {
                var json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.get("version").getAsInt() != 1) throw new IllegalArgumentException("Unknown sprite mapping version");
                var file = new HashMap<ResourceLocation, ResourceLocation>();
                for (var entry : json.getAsJsonObject("items").entrySet()) {
                    var item = ResourceLocation.parse(entry.getKey());
                    var texture = ResourceLocation.parse(entry.getValue().getAsString());
                    if (!texture.getPath().startsWith("textures/") || !texture.getPath().endsWith(".png")
                            || manager.getResource(texture).isEmpty()) {
                        throw new IllegalArgumentException("Missing sprite texture " + texture);
                    }
                    file.put(item, texture);
                }
                result.putAll(file);
            } catch (Exception error) {
                LOGGER.warn("Ignoring invalid bowl sprite mapping {}: {}", id, error.toString());
            }
        }
        return Map.copyOf(result);
    }

    public static ResourceLocation texture(ItemStack stack) {
        return sprites.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}
