package com.streetfood.core.content;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

public final class CinnamonHarvest {
    private static final int COOLDOWN_TICKS = 200;
    private static final Map<ServerLevel, LinkedHashMap<BlockPos, Long>> COOLDOWNS = new WeakHashMap<>();

    private CinnamonHarvest() { }

    public static InteractionResult interact(Level level, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || player.isSpectator()
                || player.getOffhandItem().getItem() instanceof AxeItem || !player.getAbilities().mayBuild || !level.getBlockState(pos).is(Blocks.JUNGLE_LOG)
                || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) tryHarvest(serverLevel, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void tryHarvest(ServerLevel level, BlockPos pos) {
        expire(level);
        var active = COOLDOWNS.computeIfAbsent(level, key -> new LinkedHashMap<>());
        if (active.putIfAbsent(pos.immutable(), level.getGameTime() + COOLDOWN_TICKS) == null
                && level.random.nextFloat() < 0.30F) {
            Block.popResource(level, pos, new ItemStack(ModContent.CINNAMON_BARK.get()));
        }
    }

    public static void expire(ServerLevel level) {
        var active = COOLDOWNS.get(level);
        if (active == null) return;
        // Insertion order is expiry order. Each position lives at most 200 level ticks.
        var entries = active.values().iterator();
        while (entries.hasNext() && entries.next() <= level.getGameTime()) entries.remove();
        if (active.isEmpty()) COOLDOWNS.remove(level);
    }
}
