package dev.wrench.mixin;

import dev.wrench.module.visual.Esp;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    /** ESP: forces the glow outline. */
    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
    private void wrench$glow(CallbackInfoReturnable<Boolean> cir) {
        if (Esp.shouldGlow((Entity) (Object) this)) cir.setReturnValue(true);
    }

    /** ESP: outline color. Optional; if this method is missing the outline just stays white. */
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true, require = 0)
    private void wrench$glowColor(CallbackInfoReturnable<Integer> cir) {
        int c = Esp.glowColor((Entity) (Object) this);
        if (c >= 0) cir.setReturnValue(c);
    }
}
