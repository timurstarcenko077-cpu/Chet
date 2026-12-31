package dev.wrench.mixin;

import dev.wrench.rotation.RotationEngine;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Silent rotation: while movement packets are built, the player briefly carries the silent
 * yaw/pitch, then gets the real camera rotation back. Optional (require = 0): without this
 * hook the "Silent" setting has no effect.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Unique private float wrench$realYaw;
    @Unique private float wrench$realPitch;
    @Unique private boolean wrench$swapped;

    @Inject(method = "sendMovementPackets", at = @At("HEAD"), require = 0)
    private void wrench$silentBegin(CallbackInfo ci) {
        if (!RotationEngine.isSilentActive()) return;
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        wrench$realYaw = self.getYaw();
        wrench$realPitch = self.getPitch();
        self.setYaw(RotationEngine.silentYaw());
        self.setPitch(RotationEngine.silentPitch());
        wrench$swapped = true;
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"), require = 0)
    private void wrench$silentEnd(CallbackInfo ci) {
        if (!wrench$swapped) return;
        wrench$swapped = false;
        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        self.setYaw(wrench$realYaw);
        self.setPitch(wrench$realPitch);
    }
}
