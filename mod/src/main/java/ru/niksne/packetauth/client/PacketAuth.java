package ru.niksne.packetauth.client;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import ru.niksne.packetauth.ConfigManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.AddServerScreen;
import net.minecraft.network.chat.Component;
import ru.niksne.packetauth.payload.AuthPayload;
import ru.niksne.packetauth.payload.TokenPayload;
import ru.niksne.packetauth.client.mixin.AddServerScreenMixin;
import ru.niksne.packetauth.client.mixin.ScreenMixin;

import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

public class PacketAuth implements ClientModInitializer, ClientPlayNetworking.PlayPayloadHandler<TokenPayload> {

	private static final ConfigManager config = new ConfigManager(FabricLoader.getInstance().getGameDir() + "/config/PacketAuth","config", "empty");
	private static final Map<Screen, EditBox> tokenFields = new WeakHashMap<>();
	private static final Map<Screen, String> tokenAddresses = new WeakHashMap<>();

	@Override
	public void onInitializeClient() {
		PayloadTypeRegistry.serverboundPlay().register(AuthPayload.TYPE, AuthPayload.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TokenPayload.TYPE, TokenPayload.STREAM_CODEC);
		ClientPlayNetworking.registerGlobalReceiver(TokenPayload.TYPE, this);

		new MigrateConfig(config);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			String ip = handler.getConnection().getRemoteAddress().toString();
			String token = config.getString(String.format("%s%s", ip.substring(0, ip.indexOf("/")), ip.substring(ip.indexOf(":")))).replace(";", "");
			ClientPlayNetworking.send(new AuthPayload("1.6;" + token));
		});
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof AddServerScreen)) return;

			EditBox previous = tokenFields.get(screen);
			EditBox tokenField = new EditBox(
					screen.getFont(), width / 2 - 100, 146, 200, 20, previous,
					Component.translatable("addServer.enterToken")
			);
			tokenField.setMaxLength(4096);
			tokenField.setHint(Component.translatable("addServer.enterToken"));

			String address = ((AddServerScreenMixin) screen).packetauth$getServerData().ip;
			if (!address.contains(":")) address += ":25565";
			tokenField.setValue(previous == null
					? config.getString(address).replace(";", "")
					: previous.getValue());
			for (AbstractWidget widget : Screens.getWidgets(screen)) {
				if (widget instanceof Button || widget instanceof CycleButton<?>) {
					widget.setY(widget.getY() + 42);
				}
			}

			tokenFields.put(screen, tokenField);
			tokenAddresses.put(screen, address);
			((ScreenMixin) (Object) screen).packetauth$addRenderableWidget(tokenField);
			if (previous == null) {
				ScreenEvents.remove(screen).register(closedScreen -> {
					EditBox field = tokenFields.remove(closedScreen);
					String serverAddress = tokenAddresses.remove(closedScreen);
					if (field != null && serverAddress != null) {
						config.putString(serverAddress, field.getValue().replace(";", ""));
					}
				});
			}
		});
	}

	@Override
	public void receive(TokenPayload payload, ClientPlayNetworking.Context context) {
		Minecraft client = context.client();
		String ip = Objects.requireNonNull(client.getConnection()).getConnection().getRemoteAddress().toString();
		config.putString(String.format("%s%s", ip.substring(0, ip.indexOf("/")), ip.substring(ip.indexOf(":"))), payload.token());
	}

	public static ConfigManager getConfig() { return config; }
}
