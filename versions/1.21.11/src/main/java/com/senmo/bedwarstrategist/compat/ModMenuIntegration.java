package com.senmo.bedwarstrategist.compat;

import com.senmo.bedwarstrategist.ui.StrategistConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Mod Menu 可选集成。只有安装了 Mod Menu 时这个入口才会被加载。
 */
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return StrategistConfigScreen::new;
    }
}
