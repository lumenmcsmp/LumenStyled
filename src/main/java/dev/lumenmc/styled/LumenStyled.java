package dev.lumenmc.styled;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class LumenStyled implements ModInitializer {
    public static final String MODID = "lumenstyled";

    @Override
    public void onInitialize() {
        Config.get();
        Data.get();
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> Commands.register(dispatcher));
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(Chat::allow);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Tab.tick(server);
            Sidebar.tick(server);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            Tab.onJoin(server, handler.player);
            Sidebar.update(server, handler.player, Sidebar.sinkOf(handler.player));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Tab.forget(handler.player);
            Sidebar.forget(handler.player);
        });
    }
}
