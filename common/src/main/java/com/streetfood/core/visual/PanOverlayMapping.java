package com.streetfood.core.visual;

import com.google.gson.*;
import com.streetfood.core.StreetFoodCore;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/** Per-recipe resource mapping: extension packs provide their own namespaced files and block models. */
public record PanOverlayMapping(Map<ResourceLocation,Phases> recipes,Phases fallback) {
    public record Phases(ResourceLocation raw,ResourceLocation partial,ResourceLocation ready){
        public ResourceLocation model(int phase){return phase==2?ready:phase==1?partial:raw;}
    }
    public PanOverlayMapping { recipes=Map.copyOf(recipes); }
    public static PanOverlayMapping load(ResourceManager manager){
        var defaultId=StreetFoodCore.id("block/pan/fallback");Phases fallback=new Phases(defaultId,defaultId,defaultId);
        Map<ResourceLocation,Phases> recipes=new HashMap<>();
        var files=manager.listResources("pan_overlays",id->id.getPath().endsWith(".json"));
        for(var id:files.keySet().stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList()){
            try(var reader=files.get(id).openAsReader()){
                var json=JsonParser.parseReader(reader).getAsJsonObject();
                if(json.get("version").getAsInt()!=1)throw new IllegalArgumentException("Unsupported overlay version");
                Map<ResourceLocation,Phases> parsed=new HashMap<>();
                for(var entry:json.getAsJsonObject("recipes").entrySet()){
                    var phases=entry.getValue().getAsJsonObject();
                    parsed.put(ResourceLocation.parse(entry.getKey()),new Phases(model(manager,phases.get("raw").getAsString()),model(manager,phases.get("partial").getAsString()),model(manager,phases.get("ready").getAsString())));
                }
                Phases next=fallback;
                if(json.has("fallback")){var f=model(manager,json.get("fallback").getAsString());next=new Phases(f,f,f);}
                recipes.putAll(parsed);fallback=next;
            }catch(Exception error){org.slf4j.LoggerFactory.getLogger(PanOverlayMapping.class).warn("Ignoring invalid pan overlay {}: {}",id,error.toString());}
        }
        return new PanOverlayMapping(recipes,fallback);
    }
    private static ResourceLocation model(ResourceManager manager,String name) throws java.io.IOException {
        var id=ResourceLocation.parse(name);Map<String,String> textures=new HashMap<>();Set<String> references=new HashSet<>();
        readModel(manager,id,new HashSet<>(),textures,references);
        references.addAll(textures.values());
        for(String reference:references){
            String texture=reference;Set<String> resolving=new HashSet<>();
            while(texture.startsWith("#")){String key=texture.substring(1);if(!resolving.add(key)||!textures.containsKey(key))throw new IllegalArgumentException("Unresolved/cyclic overlay texture");texture=textures.get(key);}
            var t=ResourceLocation.parse(texture);
            if(manager.getResource(ResourceLocation.fromNamespaceAndPath(t.getNamespace(),"textures/"+t.getPath()+".png")).isEmpty())throw new IllegalArgumentException("Missing overlay texture");
        }
        if(references.isEmpty())throw new IllegalArgumentException("Empty overlay model");
        return id;
    }
    private static void readModel(ResourceManager manager,ResourceLocation id,Set<ResourceLocation> visited,Map<String,String> textures,Set<String> references) throws java.io.IOException {
        if(!id.getPath().startsWith("block/")||!visited.add(id)||visited.size()>16)throw new IllegalArgumentException("Expected block overlay with bounded parent chain");
        var path=ResourceLocation.fromNamespaceAndPath(id.getNamespace(),"models/"+id.getPath()+".json");
        try(var reader=manager.getResource(path).orElseThrow().openAsReader()){
            var json=JsonParser.parseReader(reader).getAsJsonObject();
            if(json.has("parent"))readModel(manager,ResourceLocation.parse(json.get("parent").getAsString()),visited,textures,references);
            if(json.has("textures"))for(var entry:json.getAsJsonObject("textures").entrySet())textures.put(entry.getKey(),entry.getValue().getAsString());
            if(json.has("elements"))for(var raw:json.getAsJsonArray("elements")){
                var e=raw.getAsJsonObject();if(e.has("rotation"))throw new IllegalArgumentException("Use pan FACING, not per-element rotations");
                for(int axis=0;axis<3;axis++){double a=e.getAsJsonArray("from").get(axis).getAsDouble(),b=e.getAsJsonArray("to").get(axis).getAsDouble();if(!Double.isFinite(a)||!Double.isFinite(b)||a>b||a<(axis==1?1.001:0)||b>(axis==1?2.5:16))throw new IllegalArgumentException("Overlay outside pan height/block bounds");}
                for(var f:e.getAsJsonObject("faces").entrySet())references.add(f.getValue().getAsJsonObject().get("texture").getAsString());
            }
        }
    }
    public ResourceLocation model(ResourceLocation recipe,int phase){return (recipe==null?fallback:recipes.getOrDefault(recipe,fallback)).model(phase);}
    public Set<ResourceLocation> models(){Set<ResourceLocation> result=new HashSet<>();for(var p:recipes.values())result.addAll(List.of(p.raw,p.partial,p.ready));result.addAll(List.of(fallback.raw,fallback.partial,fallback.ready));return result;}
}
