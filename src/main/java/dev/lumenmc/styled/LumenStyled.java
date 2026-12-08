package dev.lumenmc.styled;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.Event;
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
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.addPhaseOrdering(Event.DEFAULT_PHASE, Chat.LATE);
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(Chat.LATE, Chat::allow);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            // an error in one module must never take the server down with it
            try {
                Tab.tick(server);
            } catch (RuntimeException e) {
                logOnce("tab", e);
            }
            try {
                Sidebar.tick(server);
            } catch (RuntimeException e) {
                logOnce("sidebar", e);
            }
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

    private static final java.util.Set<String> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Prints the first error of each module only, so a broken config does not flood the log every second. */
    private static void logOnce(String module, RuntimeException e) {
        if (LOGGED.add(module)) {
            System.err.println("[LumenStyled] error in the " + module + " module (further errors hidden until restart): " + e);
            e.printStackTrace();
        }
    }
}
