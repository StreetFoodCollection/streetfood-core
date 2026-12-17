package com.streetfood.core.content;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Native melee post-hit wear, plus a server-only hook for future successful slicing (not implemented). */
public final class KitchenKnifeItem extends Item {
    public KitchenKnifeItem(){super(new Item.Properties().durability(250).attributes(ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,new AttributeModifier(BASE_ATTACK_DAMAGE_ID,2,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,new AttributeModifier(BASE_ATTACK_SPEED_ID,-2.4,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND).build()));}
    @Override public boolean isEnchantable(ItemStack stack){return false;}
    @Override public int getEnchantmentValue(){return 0;}
    @Override public boolean isValidRepairItem(ItemStack damaged,ItemStack material){return material.is(Items.IRON_INGOT);}
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){return true;}
    @Override public void postHurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){
        // Vanilla invokes this only after successful damage. Never also wear in hurtEnemy.
        if(attacker.level() instanceof ServerLevel&&!(attacker instanceof Player p&&(p.isCreative()||p.isSpectator())))
            stack.hurtAndBreak(1,attacker,EquipmentSlot.MAINHAND);
    }
    /** Call once AFTER a future operation commits successfully; no operation/slicing behavior exists here. */
    public static boolean damageAfterSuccessfulSlice(Player player,InteractionHand hand,boolean successful){
        if(!successful||!(player.level() instanceof ServerLevel)||player.isSpectator())return false;
        var stack=player.getItemInHand(hand);
        if(!(stack.getItem() instanceof KitchenKnifeItem))return false;
        if(!player.isCreative())stack.hurtAndBreak(1,player,hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);
        return true;
    }
    /** Block book/enchantment transfer, not iron repair, plain-tool repair or renaming. */
    public static boolean blocksAnvilEnchanting(ItemStack left,ItemStack right){
        return left.getItem() instanceof KitchenKnifeItem&&(right.is(Items.ENCHANTED_BOOK)
                ||!right.getOrDefault(DataComponents.ENCHANTMENTS,ItemEnchantments.EMPTY).isEmpty()
                ||!right.getOrDefault(DataComponents.STORED_ENCHANTMENTS,ItemEnchantments.EMPTY).isEmpty());
    }
}
