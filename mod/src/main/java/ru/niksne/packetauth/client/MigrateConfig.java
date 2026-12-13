package ru.niksne.packetauth.client;

import ru.niksne.packetauth.ConfigManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import java.io.File;
import java.util.Objects;

public class MigrateConfig {
    private static final File serversDatFile = new File(FabricLoader.getInstance().getGameDir() + "/tokens.dat");
    public MigrateConfig(ConfigManager config) {
        try {
            if (serversDatFile.exists()) {
                CompoundTag nbt = NbtIo.read(serversDatFile.toPath());
                for (String key: nbt.keySet()) {
                    config.addString(
                            key,
                            Objects.requireNonNull(nbt.get(key)).getAsString()
                    );
                }
                serversDatFile.delete();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}