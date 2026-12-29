package com.senmo.bedwarstrategist;

import com.senmo.bedwarstrategist.chat.QuickChatController;
import com.senmo.bedwarstrategist.chat.QuickChatHud;
import com.senmo.bedwarstrategist.config.StrategistConfig;
import com.senmo.bedwarstrategist.ui.StrategistConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.Identifier;

/**
 * 客户端入口：加载配置、注册按键绑定、HUD 层与周期性逻辑（26.x 的 Mojang 映射名）。
 */
public final class BedwarStrategistClient implements ClientModInitializer {
    public static final String MOD_ID = "bedwar_strategist";
    public static final String MOD_NAME = "起床战争战术家";

    private static StrategistConfig config = new StrategistConfig();

    private static KeyMapping openListOneKey;
    private static KeyMapping openListTwoKey;
    private static KeyMapping openConfigKey;

    public static StrategistConfig config() {
        return config;
    }

    public static void replaceConfig(StrategistConfig newConfig) {
        config = newConfig;
    }

    @Override
    public void onInitializeClient() {
        config = StrategistConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "general"));
        openListOneKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.bedwar_strategist.open_list_1",
                InputConstants.KEY_Z,
                category
        ));
        openListTwoKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.bedwar_strategist.open_list_2",
                InputConstants.KEY_X,
                category
        ));
        openConfigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.bedwar_strategist.open_config",
                InputConstants.UNKNOWN.getValue(),
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(BedwarStrategistClient::onEndClientTick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "quick_chat"), new QuickChatHud());
    }

    private static void onEndClientTick(Minecraft client) {
        boolean inWorld = client.player != null && client.level != null;
        if (!inWorld || client.gui.screen() != null || client.gui.hud.isHidden()) {
            QuickChatController.close();
            drain(openListOneKey);
            drain(openListTwoKey);
            drain(openConfigKey);
            return;
        }

        while (openListOneKey.consumeClick()) {
            QuickChatController.toggle(QuickChatController.LIST_1);
        }
        while (openListTwoKey.consumeClick()) {
            QuickChatController.toggle(QuickChatController.LIST_2);
        }
        while (openConfigKey.consumeClick()) {
            QuickChatController.close();
            client.gui.setScreen(new StrategistConfigScreen(null));
        }
    }

    /**
     * 丢弃界面打开期间可能积压的按键次数，避免关闭聊天栏后突然弹出菜单。
     */
    private static void drain(KeyMapping keyMapping) {
        if (keyMapping == null) {
            return;
        }
        while (keyMapping.consumeClick()) {
            // 仅消费按键次数
        }
    }
}
