package ru.niksne.packetauth.server;

import ru.niksne.packetauth.ConfigManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import java.io.File;
import java.util.Objects;

public class MigrateConfig {
    private static final File configDatFile = new File(FabricLoader.getInstance().getGameDir() + "/settings.dat");
    public MigrateConfig(ConfigManager config, ConfigManager tokens) {
        try {
            if (configDatFile.exists()) {
                CompoundTag oldConfig = NbtIo.read(configDatFile.toPath());
                config.putString(
                        "kick.message",
                        Objects.requireNonNull(oldConfig.get("kick-message")).getAsString()
                );
                config.putString(
                        "kick.delay",
                        Objects.requireNonNull(oldConfig.get("kick-delay")).getAsString()
                );
                CompoundTag oldTokens = oldConfig.getCompoundOrEmpty("tokens");
                for (String key: oldTokens.keySet()) {
                    tokens.addString(
                            key,
                            Objects.requireNonNull(oldTokens.get(key)).getAsString()
                    );
                }
                configDatFile.delete();
            } else if (config.getString("config.version").compareTo("1.6.2") < 0) {
                config.putString("config.version", "1.6.2");
                config.addString("tokenDisabling.enabled", "false");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

    }
}