package com.clickgui.mixin;

import com.clickgui.ClickGuiMod;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public class ClientConnectionMixin {

    // Przechwytywanie pakietow wychodzacych (C2S) dla Fake Lag
    @Inject(method = "send(Lnet/minecraft/network/packet/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void onSendPacket(Packet<?> packet, CallbackInfo ci) {
        if (ClickGuiMod.fakeLagModule != null && ClickGuiMod.fakeLagModule.onOutgoingPacket(packet)) {
            ci.cancel();
        }
    }

    // Przechwytywanie pakietow przychodzacych (S2C) dla Backtrack
    @Inject(method = "handlePacket", at = @At("HEAD"), cancellable = true)
    private static <T extends PacketListener> void onHandlePacket(Packet<T> packet, PacketListener listener, CallbackInfo ci) {
        if (ClickGuiMod.backtrackModule != null && ClickGuiMod.backtrackModule.onIncomingPacket(packet, listener)) {
            ci.cancel();
        }
    }
}
