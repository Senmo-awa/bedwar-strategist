package com.senmo.bedwarstrategist.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * 持久化配置。文件位于 {@code config/bedwar-strategist.json}。
 *
 * <p>{@code x}/{@code y} 为 -1 时表示自动：靠右 / 垂直居中。</p>
 */
public final class StrategistConfig {
    public static final int CURRENT_VERSION = 1;
    public static final String FILE_NAME = "bedwar-strategist.json";

    private static final Logger LOGGER = LoggerFactory.getLogger("bedwar-strategist");
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    public int configVersion = CURRENT_VERSION;
    public int x = HudLayout.AUTO;
    public int y = HudLayout.AUTO;
    public List<String> list1 = new ArrayList<>(MessageRules.DEFAULT_LIST_1);
    public List<String> list2 = new ArrayList<>(MessageRules.DEFAULT_LIST_2);

    public static Path defaultPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static StrategistConfig load() {
        return load(defaultPath());
    }

    public static StrategistConfig load(Path path) {
        if (!Files.exists(path)) {
            return new StrategistConfig();
        }

        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            StrategistConfig config = GSON.fromJson(json, StrategistConfig.class);
            if (config == null) {
                LOGGER.warn("配置文件内容为空，已使用默认配置：{}", path);
                return new StrategistConfig();
            }
            config.normalize();
            return config;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("读取配置失败，已回退到默认配置：{}（{}）", path, exception.getMessage());
            return new StrategistConfig();
        }
    }

    public void normalize() {
        configVersion = CURRENT_VERSION;
        x = x < 0 ? HudLayout.AUTO : x;
        y = y < 0 ? HudLayout.AUTO : y;
        list1 = MessageRules.normalizeList(list1, MessageRules.DEFAULT_LIST_1);
        list2 = MessageRules.normalizeList(list2, MessageRules.DEFAULT_LIST_2);
    }

    public String toJson() {
        normalize();
        return GSON.toJson(this);
    }

    public void save(Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Path temp = path.resolveSibling(path.getFileName().toString() + ".tmp");
        Files.writeString(temp, toJson(), StandardCharsets.UTF_8);

        try {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public List<String> messages(int listId) {
        return listId == 2 ? list2 : list1;
    }

    public String messageAt(int listId, int index) {
        List<String> messages = messages(listId);
        if (index < 0 || index >= MessageRules.LIST_SIZE) {
            return "";
        }
        return MessageRules.sanitize(index < messages.size() ? messages.get(index) : "");
    }
}
