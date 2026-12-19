package dev.rndmorris.salisarcana.mixins.late.thaumcraft.common.entities.golems;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import thaumcraft.common.entities.golems.ItemGolemBell;

@Mixin(ItemGolemBell.class)
abstract class MixinItemGolemBell_PreserveClientTags {

    @ModifyExpressionValue(
        method = "itemInteractionForEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;hasTagCompound()Z"))
    private boolean onlyClearTagsOnServer(boolean original, ItemStack stack, EntityPlayer player,
        EntityLivingBase target) {
        return original && !target.worldObj.isRemote;
    }
}
