package com.streetfood.core.visual;
import com.google.gson.*;
import com.streetfood.core.StreetFoodCore;
import java.util.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
/** Atomic per-file parsing. Lexically later file wins a duplicate visual ID; broken files change nothing. */
public record RoasterVisualMapping(Map<ResourceLocation,Phases> visuals) {
    public record Phases(ResourceLocation raw,ResourceLocation partial,List<ResourceLocation> ready){
        public Phases{ready=List.copyOf(ready);}
        public ResourceLocation model(int phase,int bucket){return phase==2?ready.get(Math.clamp(bucket,1,4)-1):phase==1?partial:raw;}
    }
    public RoasterVisualMapping{visuals=Map.copyOf(visuals);}
    public static final ResourceLocation ROD=StreetFoodCore.id("block/roaster/skewer");
    public static Phases fallback(){return new Phases(StreetFoodCore.id("block/roaster/raw_100"),StreetFoodCore.id("block/roaster/partial_100"),List.of(StreetFoodCore.id("block/roaster/ready_33"),StreetFoodCore.id("block/roaster/ready_33"),StreetFoodCore.id("block/roaster/ready_66"),StreetFoodCore.id("block/roaster/ready_100")));}
    public ResourceLocation model(ResourceLocation visual,int phase,int bucket){return visuals.getOrDefault(visual,fallback()).model(phase,bucket);}
    public Set<ResourceLocation> models(){var result=new HashSet<ResourceLocation>();result.add(ROD);var phases=new ArrayList<>(visuals.values());phases.add(fallback());for(var p:phases){result.add(p.raw);result.add(p.partial);result.addAll(p.ready);}return Set.copyOf(result);}
    public static RoasterVisualMapping load(ResourceManager manager){
        var map=new HashMap<ResourceLocation,Phases>();var files=manager.listResources("roaster_visuals",id->id.getPath().endsWith(".json"));
        for(var id:files.keySet().stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList())try(var reader=files.get(id).openAsReader()){
            var root=JsonParser.parseReader(reader).getAsJsonObject();if(!root.keySet().equals(Set.of("version","visual","raw","partial","ready"))||!root.get("version").isJsonPrimitive()||!root.getAsJsonPrimitive("version").isNumber()||!root.get("version").getAsString().equals("1"))throw new IllegalArgumentException("Invalid mapping fields/version");
            var ready=root.getAsJsonObject("ready");if(!ready.keySet().equals(Set.of("25","50","75","100")))throw new IllegalArgumentException("Ready buckets");
            var values=new ArrayList<ResourceLocation>();for(String size:List.of("25","50","75","100"))values.add(model(manager,ready.get(size).getAsString()));
            var parsed=new Phases(model(manager,root.get("raw").getAsString()),model(manager,root.get("partial").getAsString()),values);
            map.put(ResourceLocation.parse(root.get("visual").getAsString()),parsed);
        }catch(Exception error){org.slf4j.LoggerFactory.getLogger(RoasterVisualMapping.class).warn("Ignoring invalid roaster visual {}: {}",id,error.toString());}
        return new RoasterVisualMapping(map);
    }
    private static void validateGeometry(JsonObject element) {
        var from = element.getAsJsonArray("from");
        var to = element.getAsJsonArray("to");
        if (from.size() != 3 || to.size() != 3) throw new IllegalArgumentException("Expected three coordinates");
        int flatAxes = 0;
        for (int axis = 0; axis < 3; axis++) {
            double min = from.get(axis).getAsDouble();
            double max = to.get(axis).getAsDouble();
            if (!Double.isFinite(min) || !Double.isFinite(max)
                    || min < 0 || max > (axis == 1 ? 22 : 16) || min > max) {
                throw new IllegalArgumentException("Geometry bounds");
            }
            if (min == max) flatAxes++;
        }
        if (flatAxes > 1) throw new IllegalArgumentException("Expected a volume or plane");

        double angle = 0;
        double originX = 8;
        double originZ = 8;
        double scale = 1;
        if (element.has("rotation")) {
            var rotation = element.getAsJsonObject("rotation");
            double degrees = rotation.get("angle").getAsDouble();
            if (!rotation.get("axis").getAsString().equals("y")
                    || !(degrees == 0 || Math.abs(degrees) == 22.5 || Math.abs(degrees) == 45)) {
                throw new IllegalArgumentException("Unsupported element rotation");
            }
            var origin = rotation.getAsJsonArray("origin");
            if (origin.size() != 3
                    || !origin.asList().stream().allMatch(value -> Float.isFinite(value.getAsFloat()))) {
                throw new IllegalArgumentException("Invalid rotation origin");
            }
            originX = origin.get(0).getAsDouble();
            originZ = origin.get(2).getAsDouble();
            angle = Math.toRadians(degrees);
            if (rotation.has("rescale") && rotation.get("rescale").getAsBoolean()) {
                // FaceBakery uses the 45-degree rescale for angles other than ±22.5.
                scale = 1 / Math.cos(Math.toRadians(Math.abs(degrees) == 22.5 ? 22.5 : 45));
            }
        }
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        for (var xBound : List.of(from, to)) {
            for (var zBound : List.of(from, to)) {
                double x = xBound.get(0).getAsDouble() - originX;
                double z = zBound.get(2).getAsDouble() - originZ;
                double radius = Math.hypot(originX + scale * (x * cos + z * sin) - 8,
                        originZ + scale * (z * cos - x * sin) - 8);
                if (!(radius < 4)) throw new IllegalArgumentException("Rotated meat exceeds roaster clearance");
            }
        }
    }
    private static ResourceLocation model(ResourceManager manager,String name)throws java.io.IOException{
        var id=ResourceLocation.parse(name);if(!id.getPath().startsWith("block/"))throw new IllegalArgumentException("Expected block model");
        try(var reader=manager.getResource(ResourceLocation.fromNamespaceAndPath(id.getNamespace(),"models/"+id.getPath()+".json")).orElseThrow().openAsReader()){
            var json=JsonParser.parseReader(reader).getAsJsonObject();if(json.has("parent")||!json.has("elements")||json.getAsJsonArray("elements").size()<1||json.getAsJsonArray("elements").size()>128)throw new IllegalArgumentException("Expected concrete bounded model");
            var textures=json.getAsJsonObject("textures");
            for(var raw:json.getAsJsonArray("elements")){
                var e=raw.getAsJsonObject();
                validateGeometry(e);
                for(var f:e.getAsJsonObject("faces").entrySet()){
                    var face=f.getValue().getAsJsonObject();var uv=face.getAsJsonArray("uv");if(uv.size()!=4)throw new IllegalArgumentException("UV count");for(var v:uv){double n=v.getAsDouble();if(!Double.isFinite(n)||n<0||n>16)throw new IllegalArgumentException("UV bounds");}
                    String texture=face.get("texture").getAsString();var seen=new HashSet<String>();while(texture.startsWith("#")){if(!seen.add(texture)||!textures.has(texture.substring(1)))throw new IllegalArgumentException("Missing/cyclic texture");texture=textures.get(texture.substring(1)).getAsString();}
                    var t=ResourceLocation.parse(texture);if(manager.getResource(ResourceLocation.fromNamespaceAndPath(t.getNamespace(),"textures/"+t.getPath()+".png")).isEmpty())throw new IllegalArgumentException("Missing texture");
                }
            }
        }return id;
    }
}
