package owo.pigeon.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import owo.pigeon.modules.impl.client.ClickGui;
import owo.pigeon.utils.ModuleUtil;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> ModuleUtil.getModule(ClickGui.class).getClickGuiScreen(parent);
    }
}
