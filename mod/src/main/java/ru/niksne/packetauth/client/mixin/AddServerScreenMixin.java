package ru.niksne.packetauth.client.mixin;

import net.minecraft.client.gui.screens.multiplayer.AddServerScreen;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AddServerScreen.class)
public interface AddServerScreenMixin {
    @Accessor("serverData")
    ServerData packetauth$getServerData();
}
