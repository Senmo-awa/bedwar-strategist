package com.senmo.bedwarstrategist;

import com.senmo.bedwarstrategist.chat.QuickChatController;
import com.senmo.bedwarstrategist.chat.QuickChatHud;
import com.senmo.bedwarstrategist.config.StrategistConfig;
import com.senmo.bedwarstrategist.ui.StrategistConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端入口：加载配置、注册按键绑定、HUD 层与周期性逻辑。
 */
public final class BedwarStrategistClient implements ClientModInitializer {
    public static final String MOD_ID = "bedwar_strategist";
    public static final String MOD_NAME = "起床战争战术家";

    private static StrategistConfig config = new StrategistConfig();

    private static KeyBinding openListOneKey;
    private static KeyBinding openListTwoKey;
    private static KeyBinding openConfigKey;

    public static StrategistConfig config() {
        return config;
    }

    public static void replaceConfig(StrategistConfig newConfig) {
        config = newConfig;
    }

    @Override
    public void onInitializeClient() {
        config = StrategistConfig.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "general"));
        openListOneKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bedwar_strategist.open_list_1",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_Z,
                category
        ));
        openListTwoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bedwar_strategist.open_list_2",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_X,
                category
        ));
        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bedwar_strategist.open_config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(BedwarStrategistClient::onEndClientTick);
        HudElementRegistry.addLast(Identifier.of(MOD_ID, "quick_chat"), new QuickChatHud());
    }

    private static void onEndClientTick(MinecraftClient client) {
        boolean inWorld = client.player != null && client.world != null;
        if (!inWorld || client.currentScreen != null || client.options.hudHidden) {
            QuickChatController.close();
            drain(openListOneKey);
            drain(openListTwoKey);
            drain(openConfigKey);
            return;
        }

        while (openListOneKey.wasPressed()) {
            QuickChatController.toggle(QuickChatController.LIST_1);
        }
        while (openListTwoKey.wasPressed()) {
            QuickChatController.toggle(QuickChatController.LIST_2);
        }
        while (openConfigKey.wasPressed()) {
            QuickChatController.close();
            client.setScreen(new StrategistConfigScreen(null));
        }
    }

    /**
     * 丢弃界面打开期间可能积压的按键次数，避免关闭聊天栏后突然弹出菜单。
     */
    private static void drain(KeyBinding keyBinding) {
        if (keyBinding == null) {
            return;
        }
        while (keyBinding.wasPressed()) {
            // 仅消费按键次数
        }
    }
}
