package dev.wrench.mixin;

import dev.wrench.module.movement.Velocity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    /** Optional: if this method is missing, Velocity simply does nothing. */
    @Inject(method = "onEntityVelocityUpdate", at = @At("HEAD"), cancellable = true, require = 0)
    private void wrench$noKnockback(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        if (Velocity.shouldCancel(packet.getEntityId())) ci.cancel();
    }
}
