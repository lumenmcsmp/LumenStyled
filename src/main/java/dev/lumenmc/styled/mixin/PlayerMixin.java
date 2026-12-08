package dev.lumenmc.styled.mixin;

import dev.lumenmc.styled.Nicks;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    /** Nicknames show wherever the game uses the player's display name: chat, join and death messages, kill feed. */
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void lumenstyled$nick(CallbackInfoReturnable<Component> cir) {
        if ((Object) this instanceof ServerPlayer player) {
            cir.setReturnValue(Nicks.applyToDisplayName(player, cir.getReturnValue()));
        }
    }
}
