package com.streetfood.core.visual;

import com.google.gson.*;
import com.streetfood.core.StreetFoodCore;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** Resource-only schema shared by native model loaders. */
public record BowlVisualMapping(Map<ResourceLocation,ResourceLocation> items,ResourceLocation water,ResourceLocation fallback) {
    public BowlVisualMapping { items=Map.copyOf(items); }
    public static BowlVisualMapping load(ResourceManager manager) {
        Map<ResourceLocation,ResourceLocation> items=new HashMap<>();
        ResourceLocation water=StreetFoodCore.id("block/bowl_contents/water"), fallback=StreetFoodCore.id("block/bowl_contents/fallback");
        var files=manager.listResources("bowl_visuals",id->id.getPath().endsWith(".json"));
        for(var id:files.keySet().stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList()) {
            try(var reader=files.get(id).openAsReader()) {
                var json=JsonParser.parseReader(reader).getAsJsonObject();
                if(json.get("version").getAsInt()!=1)throw new IllegalArgumentException("Unknown visual mapping version");
                Map<ResourceLocation,ResourceLocation> parsed=new HashMap<>();
                if(json.has("items"))for(var entry:json.getAsJsonObject("items").entrySet())
                    parsed.put(ResourceLocation.parse(entry.getKey()),validModel(manager,entry.getValue().getAsString()));
                ResourceLocation w=json.has("water")?validModel(manager,json.get("water").getAsString()):water;
                ResourceLocation f=json.has("fallback")?validModel(manager,json.get("fallback").getAsString()):fallback;
                items.putAll(parsed);water=w;fallback=f; // Commit whole valid file atomically.
            } catch(Exception error) { org.slf4j.LoggerFactory.getLogger(BowlVisualMapping.class).warn("Ignoring invalid bowl visual mapping {}: {}",id,error.toString()); }
        }
        return new BowlVisualMapping(items,water,fallback);
    }
    private static ResourceLocation validModel(ResourceManager manager,String name) throws java.io.IOException {
        ResourceLocation id=ResourceLocation.parse(name);
        if(id.getPath().contains("/base/"))throw new IllegalArgumentException("Register concrete model children only");
        var path=ResourceLocation.fromNamespaceAndPath(id.getNamespace(),"models/"+id.getPath()+".json");
        try(var reader=manager.getResource(path).orElseThrow().openAsReader()) {
            var model=JsonParser.parseReader(reader).getAsJsonObject();

        }
        validateGeometry(manager,id,new HashSet<>());
        Map<String,String> textures=new HashMap<>();Set<String> refs=new HashSet<>();collectTextures(manager,id,textures,refs);
        refs.addAll(textures.values());
        for(String reference:refs) {
            String texture=reference;
            Set<String> resolving=new HashSet<>();
            while(texture.startsWith("#")) {
                String key=texture.substring(1);
                if(!resolving.add(key)||!textures.containsKey(key))throw new IllegalArgumentException("Unresolved/cyclic bowl texture binding");
                texture=textures.get(key);
            }
            ResourceLocation t=ResourceLocation.parse(texture);
            if(manager.getResource(ResourceLocation.fromNamespaceAndPath(t.getNamespace(),"textures/"+t.getPath()+".png")).isEmpty())throw new IllegalArgumentException("Missing bowl texture");
        }
        return id;
    }
    private static void collectTextures(ResourceManager manager,ResourceLocation id,Map<String,String> textures,Set<String> refs) throws java.io.IOException {
        var path=ResourceLocation.fromNamespaceAndPath(id.getNamespace(),"models/"+id.getPath()+".json");
        try(var reader=manager.getResource(path).orElseThrow().openAsReader()) {
            var json=JsonParser.parseReader(reader).getAsJsonObject();
            if(json.has("parent"))collectTextures(manager,ResourceLocation.parse(json.get("parent").getAsString()),textures,refs);
            if(json.has("elements"))for(var element:json.getAsJsonArray("elements"))
                for(var face:element.getAsJsonObject().getAsJsonObject("faces").entrySet())refs.add(face.getValue().getAsJsonObject().get("texture").getAsString());
            if(json.has("textures"))for(var entry:json.getAsJsonObject("textures").entrySet())textures.put(entry.getKey(),entry.getValue().getAsString());
        }
    }
    private static void validateGeometry(ResourceManager manager,ResourceLocation id,Set<ResourceLocation> visited) throws java.io.IOException {
        if(!visited.add(id)||visited.size()>16)throw new IllegalArgumentException("Cyclic/deep bowl parent chain");
        var path=ResourceLocation.fromNamespaceAndPath(id.getNamespace(),"models/"+id.getPath()+".json");
        try(var reader=manager.getResource(path).orElseThrow().openAsReader()) {
            var json=JsonParser.parseReader(reader).getAsJsonObject();
            if(json.has("elements"))for(var raw:json.getAsJsonArray("elements")) {
                var element=raw.getAsJsonObject();var from=element.getAsJsonArray("from");var to=element.getAsJsonArray("to");
                if(element.has("rotation")&&element.getAsJsonObject("rotation").get("angle").getAsDouble()!=0)throw new IllegalArgumentException("Rotated bowl geometry not supported");
                for(int axis=0;axis<3;axis++) {
                    double a=from.get(axis).getAsDouble(),b=to.get(axis).getAsDouble();
                    double min=axis==1?2.5:0,max=axis==1?6:16;
                    if(!Double.isFinite(a)||!Double.isFinite(b)||a<min||a>b||b>max)throw new IllegalArgumentException("Bowl model outside composition bounds");
                }
            }
            if(json.has("parent"))validateGeometry(manager,ResourceLocation.parse(json.get("parent").getAsString()),visited);
        }
    }
    public Set<ResourceLocation> models(){Set<ResourceLocation> ids=new HashSet<>(items.values());ids.add(water);ids.add(fallback);return ids;}
    public ResourceLocation model(ResourceLocation item){return items.getOrDefault(item,fallback);}
}
