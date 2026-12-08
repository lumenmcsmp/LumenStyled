package dev.lumenmc.styled.mixin;

import dev.lumenmc.styled.Chat;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    /** Join, leave and death messages all go through this overload. */
    @ModifyVariable(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"), argsOnly = true)
    private Component lumenstyled$rewrite(Component message) {
        return Chat.rewrite(message);
    }
}
