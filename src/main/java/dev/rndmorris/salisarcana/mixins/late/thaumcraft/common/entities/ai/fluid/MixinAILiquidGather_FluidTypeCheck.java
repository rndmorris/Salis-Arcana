package dev.rndmorris.salisarcana.mixins.late.thaumcraft.common.entities.ai.fluid;

import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.lib.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;

import thaumcraft.common.entities.ai.fluid.AILiquidGather;
import thaumcraft.common.entities.golems.EntityGolemBase;
import thaumcraft.common.entities.golems.GolemHelper;

/**
 * The {@link AILiquidGather#updateTask()} method first builds up a list of all possible fluids the golem could pick up,
 * then loops through them one at a time, attempting to extract each fluid in order from its surroundings.
 * <p>
 * When the golem's fluid inventory is empty, the list (built by {@link GolemHelper#getMissingLiquids(EntityGolemBase)})
 * contains every possible fluid matching the filter of the golem. When the golem has a fluid, the list contains only
 * that fluid type.
 * <p>
 * However, if the golem starts out with an empty fluid inventory and picks up a fluid, it doesn't stop it from trying
 * to also pick up the other fluids on the list and add them to the fluid stack it already holds.
 * <p>
 * We prevent this by terminating the loop if we move onto a fluid type that our now-filled inventory cannot support
 * anymore. If the golem's inventory was initially filled, this does nothing, since the list of options contains only
 * the fluid that the golem holds. If it wasn't, the only way this can trigger is if the previous iteration picked up
 * that liquid, which means that the remainder of the fluid list wouldn't be able to enter the inventory of the golem.
 * <p>
 * There's a second, unrelated issue in that the "leftover space" counter ({@code camt}) within the method doesn't get
 * updated when a golem extracts a fluid, allowing the golem to overfill their storage far beyond the normal limits.
 * We fix that by resetting {@code camt} after every successful addition of fluid.
 * <p>
 * Finally, even once
 */
@Mixin(value = AILiquidGather.class)
abstract class MixinAILiquidGather_FluidTypeCheck {

    @Shadow(remap = false)
    private EntityGolemBase theGolem;

    @Definition(id = "FluidStack", type = FluidStack.class)
    @Definition(id = "next", method = "Ljava/util/Iterator;next()Ljava/lang/Object;")
    @Expression("(FluidStack) ?.next()")
    @ModifyExpressionValue(method = "updateTask", at = @At("MIXINEXTRAS:EXPRESSION"))
    private FluidStack stopFluidSearch(FluidStack original, @Cancellable CallbackInfo ci) {
        final FluidStack fluidCarried = this.theGolem.fluidCarried;
        if (fluidCarried != null && !fluidCarried.isFluidEqual(original)) {
            ci.cancel();
        }

        return original;
    }

    @ModifyVariable(
        method = "updateTask",
        at = @At(
            value = "INVOKE",
            target = "Lthaumcraft/common/entities/golems/EntityGolemBase;updateCarried()V",
            remap = false,
            shift = At.Shift.AFTER),
        name = "camt")
    private int updateEmptySpaceCounter(int camt) {
        return this.theGolem.fluidCarried.amount;
    }

    @Inject(
        method = "updateTask",
        at = @At(
            value = "FIELD",
            target = "Lthaumcraft/common/entities/golems/EntityGolemBase;itemWatched:Lnet/minecraft/item/ItemStack;",
            opcode = Opcodes.PUTFIELD,
            shift = At.Shift.AFTER,
            remap = false),
        cancellable = true)
    private void terminateLoopWhenFull(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(
        method = "updateTask",
        at = @At(
            value = "INVOKE",
            target = "Lthaumcraft/common/entities/golems/GolemHelper;getMarkedBlocksAdjacentToGolem(Lnet/minecraft/world/World;Lthaumcraft/common/entities/golems/EntityGolemBase;B)Ljava/util/ArrayList;",
            remap = false),
        cancellable = true)
    private void skipBlockSearchWhenAlmostFull(CallbackInfo ci) {
        final FluidStack fluidCarried = this.theGolem.fluidCarried;
        if (fluidCarried != null && fluidCarried.amount > this.theGolem.getFluidCarryLimit() - 1000) {
            ci.cancel();
        }
    }
}
