package ru.niksne.packetauth.server;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import ru.niksne.packetauth.*;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import ru.niksne.packetauth.payload.AuthPayload;
import ru.niksne.packetauth.payload.TokenPayload;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public final class PacketAuth implements DedicatedServerModInitializer, ServerPlayNetworking.PlayPayloadHandler<AuthPayload> {

    private static final ConfigManager config = new ConfigManager(FabricLoader.getInstance().getGameDir() + "/config/PacketAuth","config", "config");
    private static ConfigManager tokens;
    private static ConfigManager disabled;

    private static MySQLManager db;

    private final Set<String> verified = new HashSet<>();
    private Set<String> outdated = new HashSet<>();

    @Override
    public void onInitializeServer() {
        PayloadTypeRegistry.serverboundPlay().register(AuthPayload.TYPE, AuthPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TokenPayload.TYPE, TokenPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AuthPayload.TYPE, this);

        new MigrateConfig(config, tokens);
        Utils.checkAutogen(config);
        db = Utils.checkStorageType(config);

        if (db == null) tokens = new ConfigManager(FabricLoader.getInstance().getGameDir() + "/config/PacketAuth","tokens", "empty");
        if (Utils.checkTokenDisabling(config, db)) disabled = new ConfigManager(FabricLoader.getInstance().getGameDir() + "/config/PacketAuth","disabled_tokens", "empty");

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            LoginPreparer preparer = new LoginPreparer(config, db, outdated, player.getName().getString(), handler.getLatency());
            outdated = preparer.getOutdated();
            db = preparer.getDb();
            preparer.getService().scheduleWithFixedDelay(
                () -> {
                    preparer.getService().shutdown();
                    if (player.connection.isAcceptingMessages()) {
                        LoginChecker checker = new LoginChecker(preparer, player.getName().getString(), config, db, disabled, tokens, verified);
                        switch (checker.getAction()) {
                            case "kick" -> player.connection.disconnect(Component.literal(checker.getReason().replace("&", "§")));
                            case "send_token" -> ServerPlayNetworking.send(player, new TokenPayload(checker.getToken()));
                            case "pass" -> verified.remove(player.getName().getString());
                        }
                    }
                    outdated.remove(player.getName().getString());
                }, preparer.getDelay(), preparer.getDelay(), TimeUnit.MILLISECONDS
            );
        });

    }

    @Override
    public void receive(AuthPayload payload, ServerPlayNetworking.Context context) {
        Utils.verify(payload.token().getBytes(), outdated, context.player().getName().getString(), config, tokens, verified);
    }
}