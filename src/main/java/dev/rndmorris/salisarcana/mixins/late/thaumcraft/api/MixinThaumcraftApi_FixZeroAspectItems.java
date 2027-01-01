package dev.rndmorris.salisarcana.mixins.late.thaumcraft.api;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

@Mixin(value = ThaumcraftApi.class, remap = false)
public abstract class MixinThaumcraftApi_FixZeroAspectItems {

    @ModifyExpressionValue(
        method = "registerComplexObjectTag",
        at = @At(
            value = "INVOKE",
            target = "Lthaumcraft/api/aspects/AspectList;getAmount(Lthaumcraft/api/aspects/Aspect;)I",
            ordinal = 1))
    private static int useTheRightAspectList(int original, @Local(name = "aspects", argsOnly = true) AspectList aspects,
        @Local(name = "tag") Aspect tag) {
        return aspects.getAmount(tag);
    }
}
