package dev.lumenmc.styled.mixin;

import dev.lumenmc.styled.Tab;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void lumenstyled$tabName(CallbackInfoReturnable<Component> cir) {
        if (cir.getReturnValue() != null) return; // another mod already chose a name
        Component name = Tab.nameFor((ServerPlayer) (Object) this);
        if (name != null) cir.setReturnValue(name);
    }
}
