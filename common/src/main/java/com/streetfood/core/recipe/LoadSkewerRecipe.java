package com.streetfood.core.recipe;
import com.streetfood.core.content.ModContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
/** Dynamic snapshot output; deliberately special, since the recipe book cannot preview datapack batches. */
public final class LoadSkewerRecipe extends CustomRecipe {
    public LoadSkewerRecipe(CraftingBookCategory category){super(category);}
    @Override public boolean matches(CraftingInput input,Level level){return RoastingRecipe.select(input,level).isPresent();}
    @Override public ItemStack assemble(CraftingInput input,HolderLookup.Provider registry){
        // No cached level/player ownership in a shared recipe. Loader-independent server manager supplied below.
        return select(input,registry);
    }
    private static volatile java.lang.ref.WeakReference<net.minecraft.server.MinecraftServer> server=new java.lang.ref.WeakReference<>(null);
    private static volatile java.util.function.Supplier<Level> client=()->null;
    public static void client(java.util.function.Supplier<Level> supplier){client=supplier;}
    public static synchronized void bind(net.minecraft.server.MinecraftServer value){server=new java.lang.ref.WeakReference<>(value);}
    public static synchronized void unbind(net.minecraft.server.MinecraftServer stopped){if(server.get()==stopped)server.clear();}
    private static ItemStack select(CraftingInput input,HolderLookup.Provider registry){var current=server.get();Level level=current!=null&&current.isSameThread()?current.overworld():client.get();if(level==null)return ItemStack.EMPTY;return RoastingRecipe.select(input,level).map(r->r.value().snapshot(r.id(),input)).orElse(ItemStack.EMPTY);}
    @Override public boolean canCraftInDimensions(int w,int h){return w*h>=2;}
    @Override public RecipeSerializer<?> getSerializer(){return ModContent.LOAD_SKEWER_SERIALIZER.get();}
}
