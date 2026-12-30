package owo.pigeon.gui.clickgui.v2;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import owo.pigeon.Pigeon;
import owo.pigeon.gui.clickgui.v2.render.V2Renderer;
import owo.pigeon.gui.clickgui.v2.widgets.V2ScrollArea;
import owo.pigeon.gui.clickgui.v2.widgets.V2SettingWidget;
import owo.pigeon.gui.clickgui.v2.widgets.V2TextInput;
import owo.pigeon.modules.Category;
import owo.pigeon.modules.Module;
import owo.pigeon.modules.impl.client.ClickGui;
import owo.pigeon.modules.impl.client.PigeonQwQ;
import owo.pigeon.settings.AbstractSetting;
import owo.pigeon.settings.ListSetting;
import owo.pigeon.utils.ColorUtil;
import owo.pigeon.utils.ItemUtil;
import owo.pigeon.utils.ModuleUtil;
import owo.pigeon.utils.render.FontUtil;

import java.util.*;

import static owo.pigeon.Pigeon.mc;

public class V2ClickGuiScreen extends Screen {
    private enum Page {
        HOME, CATEGORY, MODULE, SEARCH
    }

    private static final int SIDEBAR_ITEM_HEIGHT = 24;
    private static final int SIDEBAR_ITEM_GAP = 4;
    private static final int MODULE_ROW_HEIGHT = 26;
    private static final int MODULE_ROW_GAP = 5;
    private static final int TITLE_HEIGHT = 30;
    private static final int CONTENT_GAP = 8;
    private static final int SETTING_GAP = 4;

    private static final int COLOR_PANEL = 0xEE11151E;
    private static final int COLOR_PANEL_BORDER = 0x33FFFFFF;
    private static final int COLOR_SIDEBAR = 0x12FFFFFF;
    private static final int COLOR_TITLE = 0x16FFFFFF;
    private static final int COLOR_CARD = 0x14FFFFFF;
    private static final int COLOR_TEXT = 0xFFE6EAF2;
    private static final int COLOR_MUTED = 0xFF9AA4B8;
    private static final int COLOR_ACCENT_FALLBACK = 0xFF7C9CFF;

    private final List<Category> categories = new ArrayList<>();
    private final Map<Category, List<Module>> modulesByCategory = new HashMap<>();
    private final Map<Module, List<V2SettingWidget>> widgetsByModule = new HashMap<>();
    private final V2ScrollArea sidebarScroll = new V2ScrollArea();
    private final V2ScrollArea contentScroll = new V2ScrollArea();
    private final V2ScrollArea editorScroll = new V2ScrollArea();
    private final V2TextInput searchInput = new V2TextInput("");
    private final Map<Module, Float> switchAnims = new HashMap<>();
    private ItemStack homeIcon;

    private Page page = Page.HOME;
    private Category selectedCategory;
    private Module selectedModule;
    private Screen parentScreen;
    private long lastFrameTime = System.nanoTime();
    private float openProgress;
    private float pageProgress = 1.0f;
    private final Deque<PageState> history = new ArrayDeque<>();
    private float moduleToggleAnim;
    private float hideToggleAnim;
    private boolean waitingForModuleKey;
    private V2SettingWidget activeInlineWidget;
    private ListSetting editingListSetting;
    private V2TextInput listInput;
    private boolean searchFocused;

    public V2ClickGuiScreen() {
        super(Component.literal("ClickGui v2"));
        categories.addAll(Arrays.asList(Category.values()));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
        ClickGui clickGui = ModuleUtil.getModule(ClickGui.class);
        switch (clickGui.background.getValue()) {
            case INGAME -> this.extractTransparentBackground(context);
            case PANORAMA -> this.extractPanorama(context, deltaTicks);
            case BLUR -> this.extractBlurredBackground(context);
            case DARKENING -> this.extractMenuBackground(context);
            case NONE -> {
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        float frameDelta = frameDelta();
        ClickGui clickGui = ModuleUtil.getModule(ClickGui.class);
        float animationDuration = clickGui != null ? Math.max(0.05f, clickGui.animationSpeed.getValue()) : 0.3f;
        openProgress = Math.min(1.0f, openProgress + frameDelta / animationDuration);
        pageProgress = Math.min(1.0f, pageProgress + frameDelta / animationDuration);
        sidebarScroll.update(frameDelta);
        contentScroll.update(frameDelta);
        editorScroll.update(frameDelta);

        if (page == Page.MODULE && selectedModule != null) {
            float toggleTarget = selectedModule.isEnable() ? 1.0f : 0.0f;
            moduleToggleAnim += (toggleTarget - moduleToggleAnim) * Math.min(1.0f, frameDelta * 18.0f);
            float hideTarget = selectedModule.isHide() ? 1.0f : 0.0f;
            hideToggleAnim += (hideTarget - hideToggleAnim) * Math.min(1.0f, frameDelta * 18.0f);
            for (V2SettingWidget widget : getWidgets(selectedModule)) {
                widget.update(frameDelta);
            }
        }

        Layout layout = computeLayout();
        int accent = getAccentColor();
        float panelAlpha = ease(openProgress);
        float contentAlpha = panelAlpha * ease(pageProgress);

        V2Renderer.roundedRect(context, layout.panelX - 4, layout.panelY - 4, layout.panelW + 8, layout.panelH + 8, 16, V2Renderer.withAlpha(0x55000000, panelAlpha));
        V2Renderer.roundedBorder(
                context,
                layout.panelX,
                layout.panelY,
                layout.panelW,
                layout.panelH,
                12,
                V2Renderer.withAlpha(COLOR_PANEL_BORDER, panelAlpha),
                V2Renderer.withAlpha(COLOR_PANEL, panelAlpha)
        );
        V2Renderer.roundedRect(
                context,
                layout.sidebarX,
                layout.sidebarY,
                layout.sidebarW,
                layout.sidebarH,
                10,
                V2Renderer.withAlpha(COLOR_SIDEBAR, panelAlpha)
        );

        renderSidebar(context, layout, mouseX, mouseY, frameDelta, accent, panelAlpha);
        renderTitleBar(context, layout, mouseX, mouseY, accent, contentAlpha);
        renderContent(context, layout, mouseX, mouseY, frameDelta, accent, contentAlpha);
        if (editingListSetting != null) {
            renderEditorOverlay(context, mouseX, mouseY, accent);
        }
    }

    private void renderSidebar(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, float delta, int accent, float alpha) {
        context.text(
                FontUtil.font,
                "PigeonQwQ",
                layout.sidebarViewportX + 6,
                layout.sidebarY + 10,
                V2Renderer.withAlpha(accent, alpha),
                false
        );

        int searchBorderColor = searchFocused ? V2Renderer.withAlpha(accent, alpha * 0.8f) : V2Renderer.withAlpha(0x33FFFFFF, alpha);
        V2Renderer.roundedBorder(
                context,
                layout.searchX,
                layout.searchY,
                layout.searchW,
                layout.searchH,
                6,
                searchBorderColor,
                V2Renderer.withAlpha(0x33000000, alpha)
        );
        if (searchInput.getText().isEmpty() && !searchFocused) {
            context.text(
                    FontUtil.font,
                    "Search...",
                    layout.searchX + 6,
                    V2Renderer.textY(layout.searchY, layout.searchH),
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
        } else {
            searchInput.render(context, layout.searchX + 6, layout.searchY, layout.searchW - 12, layout.searchH, V2Renderer.withAlpha(COLOR_TEXT, alpha), accent, alpha);
        }

        int itemCount = 1 + categories.size();
        int itemStride = SIDEBAR_ITEM_HEIGHT + SIDEBAR_ITEM_GAP;
        float totalHeight = itemCount * itemStride - SIDEBAR_ITEM_GAP;
        sidebarScroll.setMaxScroll(Math.max(0.0f, totalHeight - layout.sidebarViewportH));

        context.enableScissor(
                layout.sidebarViewportX,
                layout.sidebarViewportY,
                layout.sidebarViewportX + layout.sidebarViewportW,
                layout.sidebarViewportY + layout.sidebarViewportH
        );

        float scroll = sidebarScroll.getScroll();
        int itemWidth = layout.sidebarViewportW - 6;
        boolean iconsAvailable = Items.COMPASS.builtInRegistryHolder().areComponentsBound();
        for (int i = 0; i < itemCount; i++) {
            int itemY = (int) (layout.sidebarViewportY + i * itemStride - scroll);
            if (itemY + SIDEBAR_ITEM_HEIGHT < layout.sidebarViewportY || itemY > layout.sidebarViewportY + layout.sidebarViewportH) {
                continue;
            }

            boolean selected = i == 0 ? page == Page.HOME : page != Page.HOME && categories.get(i - 1) == selectedCategory;
            boolean hovered = isInside(mouseX, mouseY, layout.sidebarViewportX, layout.sidebarViewportY, layout.sidebarViewportW, layout.sidebarViewportH)
                    && isInside(mouseX, mouseY, layout.sidebarViewportX, itemY, itemWidth, SIDEBAR_ITEM_HEIGHT);

            if (selected || hovered) {
                int background = selected ? V2Renderer.withAlpha(accent, 0.24f) : 0x1CFFFFFF;
                V2Renderer.roundedRect(
                        context,
                        layout.sidebarViewportX,
                        itemY,
                        itemWidth,
                        SIDEBAR_ITEM_HEIGHT,
                        8,
                        V2Renderer.withAlpha(background, alpha)
                );
            }

            if (iconsAvailable) {
                if (homeIcon == null) homeIcon = Items.COMPASS.getDefaultInstance();
                ItemStack icon = i == 0 ? homeIcon : getCategoryIcon(categories.get(i - 1));
                context.pose().pushMatrix();
                context.pose().translate(layout.sidebarViewportX + 7, itemY + 6);
                context.pose().scale(0.75f, 0.75f);
                context.item(icon, 0, 0);
                context.pose().popMatrix();
            } else {
                V2Renderer.roundedRect(
                        context,
                        layout.sidebarViewportX + 9,
                        itemY + 8,
                        9,
                        9,
                        3,
                        V2Renderer.withAlpha(selected ? accent : COLOR_MUTED, alpha * 0.6f)
                );
            }

            String label = i == 0 ? "Home" : formatCategory(categories.get(i - 1));
            int labelColor = selected ? COLOR_TEXT : (hovered ? COLOR_TEXT : COLOR_MUTED);
            context.text(
                    FontUtil.font,
                    label,
                    layout.sidebarViewportX + 26,
                    V2Renderer.textY(itemY, SIDEBAR_ITEM_HEIGHT),
                    V2Renderer.withAlpha(labelColor, alpha),
                    false
            );

        }

        context.disableScissor();
        sidebarScroll.drawScrollbar(
                context,
                layout.sidebarViewportX,
                layout.sidebarViewportY,
                layout.sidebarViewportW,
                layout.sidebarViewportH,
                V2Renderer.withAlpha(accent, alpha)
        );
    }

    private ItemStack getCategoryIcon(Category category) {
        if (category == Category.PLAYER && mc.player != null) {
            GameProfile profile = mc.player.getGameProfile();
            if (profile != null) {
                Collection<Property> textures = profile.properties().get("textures");
                if (!textures.isEmpty()) {
                    String playerTexture = textures.iterator().next().value();
                    if (playerTexture != null && !playerTexture.isEmpty()) {
                        String iconTexture = ItemUtil.getSkullTexture(category.getIcon());
                        if (!playerTexture.equals(iconTexture)) {
                            category.setIcon(ItemUtil.getSkullFromPlayer(mc.player));
                        }
                    }
                }
            }
        }
        return category.getIcon();
    }

    private void renderTitleBar(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, int accent, float alpha) {
        V2Renderer.roundedRect(
                context,
                layout.titleX,
                layout.titleY,
                layout.titleW,
                layout.titleH,
                8,
                V2Renderer.withAlpha(COLOR_TITLE, alpha)
        );

        String title;
        if (page == Page.HOME) {
            title = "Home";
        } else if (page == Page.CATEGORY && selectedCategory != null) {
            title = formatCategory(selectedCategory) + " Modules";
        } else if (page == Page.MODULE && selectedModule != null) {
            title = selectedModule.name + " Settings";
        } else if (page == Page.SEARCH) {
            title = "Search: " + searchInput.getText();
        } else {
            title = "ClickGui";
        }

        int titleMaxWidth = layout.titleW - 24 - (canGoBack() ? layout.backW + 12 : 0);
        String displayTitle = fitTitle(title, Math.max(20, titleMaxWidth));
        context.text(
                FontUtil.font,
                displayTitle,
                layout.titleX + 12,
                V2Renderer.textY(layout.titleY, layout.titleH),
                V2Renderer.withAlpha(COLOR_TEXT, alpha),
                false
        );

        if (canGoBack()) {
            boolean hovered = isInside(mouseX, mouseY, layout.backX, layout.backY, layout.backW, layout.backH);
            int background = hovered ? V2Renderer.withAlpha(accent, 0.36f) : 0x22FFFFFF;
            V2Renderer.roundedRect(
                    context,
                    layout.backX,
                    layout.backY,
                    layout.backW,
                    layout.backH,
                    10,
                    V2Renderer.withAlpha(background, alpha)
            );
            String back = "Back";
            int textWidth = FontUtil.font.width(back);
            context.text(
                    FontUtil.font,
                    back,
                    layout.backX + (layout.backW - textWidth) / 2,
                    V2Renderer.textY(layout.backY, layout.backH),
                    V2Renderer.withAlpha(COLOR_TEXT, alpha),
                    false
            );
        }
    }

    private void renderContent(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, float delta, int accent, float alpha) {
        context.enableScissor(
                layout.viewportX,
                layout.viewportY,
                layout.viewportX + layout.viewportW,
                layout.viewportY + layout.viewportH
        );

        switch (page) {
            case HOME -> renderHome(context, layout, mouseX, mouseY, accent, alpha);
            case CATEGORY -> renderCategory(context, layout, mouseX, mouseY, delta, accent, alpha);
            case MODULE -> renderModule(context, layout, mouseX, mouseY, delta, accent, alpha);
            case SEARCH -> renderSearch(context, layout, mouseX, mouseY, delta, accent, alpha);
        }

        context.disableScissor();
        contentScroll.drawScrollbar(
                context,
                layout.viewportX,
                layout.viewportY,
                layout.viewportW,
                layout.viewportH,
                V2Renderer.withAlpha(accent, alpha)
        );
    }

    private void renderHome(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, int accent, float alpha) {
        int rowWidth = layout.viewportW - 8;
        int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();
        int heroHeight = 62;
        int statsHeight = 52;
        int enabledCount = getEnabledModules().size();
        int enabledListHeight = enabledCount == 0 ? 18 : enabledCount * (MODULE_ROW_HEIGHT + 4) - 4;
        int totalHeight = heroHeight + 10 + statsHeight + 16 + 18 + enabledListHeight + 8;
        contentScroll.setMaxScroll(Math.max(0.0f, totalHeight - layout.viewportH));

        int heroY = contentTop;
        if (heroY + heroHeight >= layout.viewportY && heroY <= layout.viewportY + layout.viewportH) {
            V2Renderer.roundedRect(context, layout.viewportX, heroY, rowWidth, heroHeight, 10, V2Renderer.withAlpha(COLOR_CARD, alpha));
            context.text(
                    FontUtil.font,
                    "PigeonQwQ",
                    layout.viewportX + 14,
                    heroY + 11,
                    V2Renderer.withAlpha(accent, alpha),
                    false
            );
            context.text(
                    FontUtil.font,
                    "v" + Pigeon.MOD_VERSION + " | Developed by GuangZe233",
                    layout.viewportX + 14,
                    heroY + 26,
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
            context.text(
                    FontUtil.font,
                    "ClickGui v2 crafted with DeepSeek",
                    layout.viewportX + 14,
                    heroY + 41,
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
        }

        int statsY = heroY + heroHeight + 10;
        if (statsY + statsHeight >= layout.viewportY && statsY <= layout.viewportY + layout.viewportH) {
            int gap = 8;
            int cardWidth = (rowWidth - gap * 2) / 3;
            PigeonQwQ config = ModuleUtil.getModule(PigeonQwQ.class);
            String themeName = config != null ? formatEnumName(config.theme.getValue().name()) : "Normal";
            drawStatCard(context, layout.viewportX, statsY, cardWidth, statsHeight, "Theme", themeName, accent, alpha);
            drawStatCard(context, layout.viewportX + cardWidth + gap, statsY, cardWidth, statsHeight, "Enabled", String.valueOf(enabledCount), accent, alpha);
            drawStatCard(context, layout.viewportX + (cardWidth + gap) * 2, statsY, cardWidth, statsHeight, "Version", Pigeon.MOD_VERSION, accent, alpha);
        }

        int enabledTitleY = statsY + statsHeight + 16;
        if (enabledTitleY + 14 >= layout.viewportY && enabledTitleY <= layout.viewportY + layout.viewportH) {
            context.text(
                    FontUtil.font,
                    "Enabled Modules",
                    layout.viewportX + 2,
                    enabledTitleY,
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
        }

        int listY = enabledTitleY + 18;
        if (enabledCount == 0) {
            if (listY + 18 >= layout.viewportY && listY <= layout.viewportY + layout.viewportH) {
                context.text(
                        FontUtil.font,
                        "No modules enabled yet.",
                        layout.viewportX + 2,
                        listY + 2,
                        V2Renderer.withAlpha(COLOR_MUTED, alpha),
                        false
                );
            }
            return;
        }

        int index = 0;
        for (Module module : ModuleUtil.getAllModule()) {
            if (!module.isEnable()) continue;
            int rowY = listY + index * (MODULE_ROW_HEIGHT + 4);
            index++;
            if (rowY + MODULE_ROW_HEIGHT < layout.viewportY || rowY > layout.viewportY + layout.viewportH) continue;

            boolean hovered = isInside(mouseX, mouseY, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)
                    && isInside(mouseX, mouseY, layout.viewportX, rowY, rowWidth, MODULE_ROW_HEIGHT);
            int background = hovered ? 0x2AFFFFFF : COLOR_CARD;
            V2Renderer.roundedRect(context, layout.viewportX, rowY, rowWidth, MODULE_ROW_HEIGHT, 13, V2Renderer.withAlpha(background, alpha));
            context.text(
                    FontUtil.font,
                    module.name,
                    layout.viewportX + 14,
                    V2Renderer.textY(rowY, MODULE_ROW_HEIGHT),
                    V2Renderer.withAlpha(COLOR_TEXT, alpha),
                    false
            );
            String categoryName = formatCategory(module.category);
            int categoryWidth = FontUtil.font.width(categoryName);
            context.text(
                    FontUtil.font,
                    categoryName,
                    layout.viewportX + rowWidth - 14 - categoryWidth,
                    V2Renderer.textY(rowY, MODULE_ROW_HEIGHT),
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
        }
    }

    private void drawStatCard(GuiGraphicsExtractor context, int x, int y, int width, int height, String label, String value, int accent, float alpha) {
        V2Renderer.roundedRect(context, x, y, width, height, 10, V2Renderer.withAlpha(COLOR_CARD, alpha));
        context.text(FontUtil.font, label, x + 10, y + 10, V2Renderer.withAlpha(COLOR_MUTED, alpha), false);
        context.text(FontUtil.font, value, x + 10, y + 26, V2Renderer.withAlpha(accent, alpha), false);
    }

    private void renderCategory(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, float delta, int accent, float alpha) {
        renderModuleList(context, layout, mouseX, mouseY, delta, accent, alpha, getModules(selectedCategory), "No modules in this category.");
    }

    private void renderSearch(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, float delta, int accent, float alpha) {
        renderModuleList(context, layout, mouseX, mouseY, delta, accent, alpha, getSearchResults(), "No modules found.");
    }

    private void renderModuleList(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, float delta, int accent, float alpha, List<Module> modules, String emptyText) {
        int rowWidth = layout.viewportW - 8;
        int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();
        int stride = MODULE_ROW_HEIGHT + MODULE_ROW_GAP;
        int totalHeight = Math.max(24, modules.size() * stride - MODULE_ROW_GAP) + 8;
        contentScroll.setMaxScroll(Math.max(0.0f, totalHeight - layout.viewportH));

        if (modules.isEmpty()) {
            context.text(
                    FontUtil.font,
                    emptyText,
                    layout.viewportX + 2,
                    layout.viewportY + 10,
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
            return;
        }

        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int rowY = contentTop + i * stride;
            if (rowY + MODULE_ROW_HEIGHT < layout.viewportY || rowY > layout.viewportY + layout.viewportH) continue;

            boolean hovered = isInside(mouseX, mouseY, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)
                    && isInside(mouseX, mouseY, layout.viewportX, rowY, rowWidth, MODULE_ROW_HEIGHT);
            boolean enabled = module.isEnable();
            int background;
            if (enabled) {
                background = hovered ? V2Renderer.mix(0x33FFFFFF, accent, 0.32f) : V2Renderer.mix(0x16FFFFFF, accent, 0.22f);
            } else {
                background = hovered ? 0x2AFFFFFF : COLOR_CARD;
            }
            V2Renderer.roundedRect(context, layout.viewportX, rowY, rowWidth, MODULE_ROW_HEIGHT, 13, V2Renderer.withAlpha(background, alpha));

            context.text(
                    FontUtil.font,
                    module.name,
                    layout.viewportX + 14,
                    V2Renderer.textY(rowY, MODULE_ROW_HEIGHT),
                    V2Renderer.withAlpha(enabled ? COLOR_TEXT : 0xFFC8CEDB, alpha),
                    false
            );

            float switchTarget = enabled ? 1.0f : 0.0f;
            float switchAnim = switchAnims.getOrDefault(module, switchTarget);
            switchAnim += (switchTarget - switchAnim) * Math.min(1.0f, delta * 18.0f);
            switchAnims.put(module, switchAnim);

            int trackWidth = 24;
            int trackHeight = 12;
            int trackX = layout.viewportX + rowWidth - 12 - trackWidth;
            int trackY = rowY + (MODULE_ROW_HEIGHT - trackHeight) / 2;
            int trackColor = V2Renderer.mix(0x33FFFFFF, accent, switchAnim);
            V2Renderer.roundedRect(context, trackX, trackY, trackWidth, trackHeight, 6, V2Renderer.withAlpha(trackColor, alpha));
            int knobSize = 8;
            int knobX = (int) (trackX + 2 + switchAnim * (trackWidth - knobSize - 4));
            V2Renderer.roundedRect(context, knobX, trackY + 2, knobSize, knobSize, 4, V2Renderer.withAlpha(0xFFFFFFFF, alpha));
        }
    }

    private void renderModule(GuiGraphicsExtractor context, Layout layout, int mouseX, int mouseY, float delta, int accent, float alpha) {
        if (selectedModule == null) return;
        Module module = selectedModule;
        int rowWidth = layout.viewportW - 8;
        int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();

        int headerHeight = 26;
        int keybindY = contentTop + headerHeight + 6;
        int hideY = keybindY + 26 + 6;
        int settingsLabelY = hideY + 26 + 12;
        int widgetY = settingsLabelY + 14;

        List<V2SettingWidget> widgets = getWidgets(module);
        int widgetsHeight = 0;
        for (V2SettingWidget widget : widgets) {
            if (!widget.isPresent()) continue;
            int height = widget.getVisibleHeight();
            if (height <= 0) continue;
            widgetsHeight += height + SETTING_GAP;
        }
        int totalHeight = (widgetY - contentTop) + widgetsHeight + 8;
        contentScroll.setMaxScroll(Math.max(0.0f, totalHeight - layout.viewportH));

        boolean headerHovered = isInside(mouseX, mouseY, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)
                && isInside(mouseX, mouseY, layout.viewportX, contentTop, rowWidth, headerHeight);
        V2Renderer.roundedRect(
                context,
                layout.viewportX,
                contentTop,
                rowWidth,
                headerHeight,
                8,
                V2Renderer.withAlpha(headerHovered ? 0x28FFFFFF : 0x16FFFFFF, alpha)
        );
        context.text(
                FontUtil.font,
                module.name,
                layout.viewportX + 10,
                V2Renderer.textY(contentTop, headerHeight),
                V2Renderer.withAlpha(COLOR_TEXT, alpha),
                false
        );
        String suffix = module.getSuffix();
        if (suffix != null && !suffix.isEmpty()) {
            int nameWidth = FontUtil.font.width(module.name);
            context.text(
                    FontUtil.font,
                    suffix,
                    layout.viewportX + 10 + nameWidth + 6,
                    V2Renderer.textY(contentTop, headerHeight),
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
        }

        int trackWidth = 24;
        int trackHeight = 12;
        int trackX = layout.viewportX + rowWidth - 10 - trackWidth;
        int trackY = contentTop + (headerHeight - trackHeight) / 2;
        int trackColor = V2Renderer.mix(0x33FFFFFF, accent, moduleToggleAnim);
        V2Renderer.roundedRect(context, trackX, trackY, trackWidth, trackHeight, 6, V2Renderer.withAlpha(trackColor, alpha));
        int knobSize = 8;
        int knobX = (int) (trackX + 2 + moduleToggleAnim * (trackWidth - knobSize - 4));
        V2Renderer.roundedRect(context, knobX, trackY + 2, knobSize, knobSize, 4, V2Renderer.withAlpha(0xFFFFFFFF, alpha));

        boolean keybindHovered = isInside(mouseX, mouseY, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)
                && isInside(mouseX, mouseY, layout.viewportX, keybindY, rowWidth, 26);
        V2Renderer.roundedRect(
                context,
                layout.viewportX,
                keybindY,
                rowWidth,
                26,
                8,
                V2Renderer.withAlpha(keybindHovered ? 0x28FFFFFF : 0x16FFFFFF, alpha)
        );
        context.text(
                FontUtil.font,
                "Keybind",
                layout.viewportX + 10,
                V2Renderer.textY(keybindY, 26),
                V2Renderer.withAlpha(COLOR_TEXT, alpha),
                false
        );
        String keybindValue = waitingForModuleKey ? "Press a key..." : getKeyDisplayName(module.getKey());
        int keybindWidth = FontUtil.font.width(keybindValue);
        context.text(
                FontUtil.font,
                keybindValue,
                layout.viewportX + rowWidth - 10 - keybindWidth,
                V2Renderer.textY(keybindY, 26),
                V2Renderer.withAlpha(waitingForModuleKey ? accent : 0xFFB8C2D4, alpha),
                false
        );

        boolean hideHovered = isInside(mouseX, mouseY, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)
                && isInside(mouseX, mouseY, layout.viewportX, hideY, rowWidth, 26);
        V2Renderer.roundedRect(
                context,
                layout.viewportX,
                hideY,
                rowWidth,
                26,
                8,
                V2Renderer.withAlpha(hideHovered ? 0x28FFFFFF : 0x16FFFFFF, alpha)
        );
        context.text(
                FontUtil.font,
                "Hide in ArrayList",
                layout.viewportX + 10,
                V2Renderer.textY(hideY, 26),
                V2Renderer.withAlpha(COLOR_TEXT, alpha),
                false
        );
        int hideTrackX = layout.viewportX + rowWidth - 10 - 24;
        int hideTrackY = hideY + (26 - 12) / 2;
        int hideTrackColor = V2Renderer.mix(0x33FFFFFF, accent, hideToggleAnim);
        V2Renderer.roundedRect(context, hideTrackX, hideTrackY, 24, 12, 6, V2Renderer.withAlpha(hideTrackColor, alpha));
        int hideKnobX = (int) (hideTrackX + 2 + hideToggleAnim * 12);
        V2Renderer.roundedRect(context, hideKnobX, hideTrackY + 2, 8, 8, 4, V2Renderer.withAlpha(0xFFFFFFFF, alpha));

        context.text(
                FontUtil.font,
                "Settings",
                layout.viewportX + 2,
                settingsLabelY,
                V2Renderer.withAlpha(COLOR_MUTED, alpha),
                false
        );

        int currentY = widgetY;
        boolean anyVisible = false;
        for (V2SettingWidget widget : widgets) {
            if (!widget.isPresent()) continue;
            int height = widget.getVisibleHeight();
            if (height <= 0) continue;
            anyVisible = true;
            if (currentY + height >= layout.viewportY && currentY <= layout.viewportY + layout.viewportH) {
                widget.render(context, layout.viewportX, currentY, rowWidth, height, mouseX, mouseY, delta, accent, alpha * widget.getVisibilityProgress());
            }
            currentY += height + SETTING_GAP;
        }

        if (!anyVisible) {
            context.text(
                    FontUtil.font,
                    "No settings available.",
                    layout.viewportX + 2,
                    widgetY,
                    V2Renderer.withAlpha(COLOR_MUTED, alpha),
                    false
            );
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (editingListSetting != null) {
            handleEditorClick(click);
            return true;
        }
        if (activeInlineWidget != null) {
            if (activeInlineWidget.handleInlineClick(click.x(), click.y(), click.button())) {
                if (!activeInlineWidget.isInlineEditing()) {
                    activeInlineWidget = null;
                    mc.onTextInputFocusChange(this, false);
                }
                return true;
            }
            activeInlineWidget.commitInlineEdit();
            if (!activeInlineWidget.isInlineEditing()) {
                activeInlineWidget = null;
                mc.onTextInputFocusChange(this, false);
            }
        }
        Layout layout = computeLayout();
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        if (searchFocused && !isInside((int) mouseX, (int) mouseY, layout.searchX, layout.searchY, layout.searchW, layout.searchH)) {
            stopSearchFocus();
        }

        if (isInside((int) mouseX, (int) mouseY, layout.searchX, layout.searchY, layout.searchW, layout.searchH)) {
            searchFocused = true;
            clearWaitingForKeyInput();
            mc.onTextInputFocusChange(this, true);
            searchInput.setCursorFromMouse(click.x(), layout.searchX + 6, layout.searchW - 12);
            return true;
        }

        if (canGoBack() && isInside((int) mouseX, (int) mouseY, layout.backX, layout.backY, layout.backW, layout.backH)) {
            if (page == Page.SEARCH) {
                searchInput.setText("");
                stopSearchFocus();
            }
            goBack();
            return true;
        }

        if (isInside((int) mouseX, (int) mouseY, layout.sidebarViewportX, layout.sidebarViewportY, layout.sidebarViewportW, layout.sidebarViewportH)) {
            if (sidebarScroll.mouseClicked(mouseX, mouseY, button, layout.sidebarViewportX, layout.sidebarViewportY, layout.sidebarViewportW, layout.sidebarViewportH)) {
                return true;
            }
            int index = (int) ((mouseY - layout.sidebarViewportY + sidebarScroll.getScroll()) / (SIDEBAR_ITEM_HEIGHT + SIDEBAR_ITEM_GAP));
            if (index >= 0 && index < 1 + categories.size()) {
                if (index == 0) {
                    if (page == Page.SEARCH) {
                        searchInput.setText("");
                        stopSearchFocus();
                        applyPage(Page.HOME, null, null);
                    } else {
                        navigateTo(Page.HOME, null, null);
                    }
                } else {
                    Category category = categories.get(index - 1);
                    if (page == Page.SEARCH) {
                        searchInput.setText("");
                        stopSearchFocus();
                        applyPage(Page.CATEGORY, category, null);
                    } else {
                        navigateTo(Page.CATEGORY, category, null);
                    }
                }
            }
            return true;
        }

        if (isInside((int) mouseX, (int) mouseY, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)) {
            if (contentScroll.mouseClicked(mouseX, mouseY, button, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)) {
                return true;
            }

            if (page == Page.HOME) {
                handleHomeClick(layout, (int) mouseX, (int) mouseY);
            } else if (page == Page.CATEGORY) {
                handleCategoryClick(layout, (int) mouseX, (int) mouseY, button);
            } else if (page == Page.MODULE) {
                handleModuleClick(layout, (int) mouseX, (int) mouseY, button);
            } else if (page == Page.SEARCH) {
                handleSearchClick(layout, (int) mouseX, (int) mouseY, button);
            }
            return true;
        }

        return false;
    }

    private void handleHomeClick(Layout layout, int mouseX, int mouseY) {
        int rowWidth = layout.viewportW - 8;
        int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();
        int listY = contentTop + 62 + 10 + 52 + 16 + 18;
        int index = 0;
        for (Module module : ModuleUtil.getAllModule()) {
            if (!module.isEnable()) continue;
            int rowY = listY + index * (MODULE_ROW_HEIGHT + 4);
            index++;
            if (isInside(mouseX, mouseY, layout.viewportX, rowY, rowWidth, MODULE_ROW_HEIGHT)) {
                navigateTo(Page.MODULE, module.category, module);
                return;
            }
        }
    }

    private void handleCategoryClick(Layout layout, int mouseX, int mouseY, int button) {
        handleModuleListClick(layout, mouseX, mouseY, button, getModules(selectedCategory));
    }

    private void handleSearchClick(Layout layout, int mouseX, int mouseY, int button) {
        handleModuleListClick(layout, mouseX, mouseY, button, getSearchResults());
    }

    private void handleModuleListClick(Layout layout, int mouseX, int mouseY, int button, List<Module> modules) {
        int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();
        int index = (int) ((mouseY - contentTop) / (MODULE_ROW_HEIGHT + MODULE_ROW_GAP));
        if (index < 0 || index >= modules.size()) return;
        int rowY = contentTop + index * (MODULE_ROW_HEIGHT + MODULE_ROW_GAP);
        if (mouseY < rowY || mouseY > rowY + MODULE_ROW_HEIGHT) return;

        Module module = modules.get(index);
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            module.toggle();
        } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            navigateTo(Page.MODULE, module.category, module);
        }
    }

    private void handleModuleClick(Layout layout, int mouseX, int mouseY, int button) {
        if (selectedModule == null) return;
        Module module = selectedModule;
        int rowWidth = layout.viewportW - 8;
        int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();
        int headerHeight = 26;
        int keybindY = contentTop + headerHeight + 6;
        int hideY = keybindY + 26 + 6;
        int widgetY = hideY + 26 + 12 + 14;

        if (isInside(mouseX, mouseY, layout.viewportX, contentTop, rowWidth, headerHeight)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                module.toggle();
            }
            return;
        }
        if (isInside(mouseX, mouseY, layout.viewportX, keybindY, rowWidth, 26)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                waitingForModuleKey = !waitingForModuleKey;
            }
            return;
        }
        if (isInside(mouseX, mouseY, layout.viewportX, hideY, rowWidth, 26)) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                module.setHide(!module.isHide());
            }
            return;
        }

        int currentY = widgetY;
        for (V2SettingWidget widget : getWidgets(module)) {
            if (!widget.isPresent()) continue;
            int height = widget.getVisibleHeight();
            if (height <= 0) continue;
            if (isInside(mouseX, mouseY, layout.viewportX, currentY, rowWidth, height)) {
                widget.mouseClicked(mouseX, mouseY, button, layout.viewportX, currentY, rowWidth, height);
                if (widget.isInlineEditing()) {
                    activeInlineWidget = widget;
                    mc.onTextInputFocusChange(this, true);
                }
                return;
            }
            currentY += height + SETTING_GAP;
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        Layout layout = computeLayout();
        sidebarScroll.mouseReleased();
        contentScroll.mouseReleased();
        if (page == Page.MODULE && selectedModule != null) {
            int rowWidth = layout.viewportW - 8;
            int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();
            int currentY = contentTop + 26 + 6 + 26 + 6 + 26 + 12 + 14;
            for (V2SettingWidget widget : getWidgets(selectedModule)) {
                if (!widget.isPresent()) continue;
                int height = widget.getVisibleHeight();
                if (height <= 0) continue;
                widget.mouseReleased(click.x(), click.y(), click.button());
                currentY += height + SETTING_GAP;
            }
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        Layout layout = computeLayout();
        if (sidebarScroll.isDragging()) {
            sidebarScroll.mouseDragged(click.x(), click.y(), layout.sidebarViewportX, layout.sidebarViewportY, layout.sidebarViewportW, layout.sidebarViewportH);
        }
        if (contentScroll.isDragging()) {
            contentScroll.mouseDragged(click.x(), click.y(), layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH);
        }
        if (page == Page.MODULE && selectedModule != null) {
            int rowWidth = layout.viewportW - 8;
            int contentTop = layout.viewportY + 8 - (int) contentScroll.getScroll();
            int currentY = contentTop + 26 + 6 + 26 + 6 + 26 + 12 + 14;
            for (V2SettingWidget widget : getWidgets(selectedModule)) {
                if (!widget.isPresent()) continue;
                int height = widget.getVisibleHeight();
                if (height <= 0) continue;
                widget.mouseDragged(click.x(), click.y(), click.button(), layout.viewportX, currentY, rowWidth, height);
                currentY += height + SETTING_GAP;
            }
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount == 0.0) return false;
        if (editingListSetting != null) {
            editorScroll.scrollBy(verticalAmount, 14.0f);
            return true;
        }
        Layout layout = computeLayout();

        if (isInside((int) mouseX, (int) mouseY, layout.sidebarViewportX, layout.sidebarViewportY, layout.sidebarViewportW, layout.sidebarViewportH)) {
            sidebarScroll.scrollBy(verticalAmount, 22.0f);
            return true;
        }

        if (isInside((int) mouseX, (int) mouseY, layout.viewportX, layout.viewportY, layout.viewportW, layout.viewportH)) {
            contentScroll.scrollBy(verticalAmount, 28.0f);
            return true;
        }

        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (editingListSetting != null) {
            handleEditorKey(input);
            return true;
        }
        if (activeInlineWidget != null) {
            activeInlineWidget.handleInlineKey(input);
            if (!activeInlineWidget.isInlineEditing()) {
                activeInlineWidget = null;
                mc.onTextInputFocusChange(this, false);
            }
            return true;
        }
        if (searchFocused) {
            if (input.isEscape()) {
                if (!searchInput.getText().isEmpty()) {
                    searchInput.setText("");
                    onSearchChanged();
                }
                stopSearchFocus();
                return true;
            }
            if (input.isConfirmation()) {
                List<Module> results = getSearchResults();
                if (!results.isEmpty()) {
                    Module module = results.get(0);
                    stopSearchFocus();
                    navigateTo(Page.MODULE, module.category, module);
                }
                return true;
            }
            searchInput.handleKey(input, 64);
            onSearchChanged();
            return true;
        }

        if (waitingForModuleKey && page == Page.MODULE && selectedModule != null) {
            if (input.input() == InputConstants.KEY_ESCAPE) {
                selectedModule.setKey(-1);
            } else {
                selectedModule.setKey(input.input());
            }
            waitingForModuleKey = false;
            return true;
        }

        if (page == Page.MODULE && selectedModule != null) {
            for (V2SettingWidget widget : getWidgets(selectedModule)) {
                if (widget.isWaitingForKey()) {
                    widget.keyPressed(input);
                    return true;
                }
            }
        }

        if (input.hasControlDown() && input.input() == InputConstants.KEY_F) {
            searchFocused = true;
            clearWaitingForKeyInput();
            mc.onTextInputFocusChange(this, true);
            searchInput.selectAll();
            return true;
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (editingListSetting != null) {
            int codepoint = event.codepoint();
            if (codepoint >= 32 && codepoint != 127 && listInput != null) {
                listInput.insert(event.codepointAsString(), 256);
            }
            return true;
        }
        if (activeInlineWidget != null) {
            activeInlineWidget.handleInlineChar(event);
            return true;
        }
        if (searchFocused) {
            int codepoint = event.codepoint();
            if (codepoint >= 32 && codepoint != 127) {
                searchInput.insert(event.codepointAsString(), 64);
                onSearchChanged();
            }
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        if (activeInlineWidget != null) {
            activeInlineWidget.cancelInlineEdit();
            activeInlineWidget = null;
            mc.onTextInputFocusChange(this, false);
        }
        closeListEditor();
        stopSearchFocus();
        mc.gui.setScreen(parentScreen);
    }

    public void setParentScreen(Screen parent) {
        this.parentScreen = parent;
    }

    private PageState currentState() {
        return new PageState(page, selectedCategory, selectedModule);
    }

    private void navigateTo(Page page, Category category, Module module) {
        PageState current = currentState();
        PageState target = new PageState(page, category, module);
        if (!current.equals(target)) {
            history.push(current);
        }
        applyPage(page, category, module);
    }

    private void applyPage(Page page, Category category, Module module) {
        if (this.selectedModule != null) {
            for (V2SettingWidget widget : getWidgets(this.selectedModule)) {
                widget.clearWaiting();
            }
        }
        if (activeInlineWidget != null) {
            activeInlineWidget.cancelInlineEdit();
            activeInlineWidget = null;
            mc.onTextInputFocusChange(this, false);
        }
        closeListEditor();
        this.page = page;
        this.selectedCategory = category;
        this.selectedModule = module;
        this.pageProgress = 0.0f;
        this.contentScroll.scrollToTop();
        this.waitingForModuleKey = false;
        if (module != null) {
            this.moduleToggleAnim = module.isEnable() ? 1.0f : 0.0f;
            this.hideToggleAnim = module.isHide() ? 1.0f : 0.0f;
        }
    }

    private boolean canGoBack() {
        return page != Page.HOME || !history.isEmpty();
    }

    private void goBack() {
        if (!history.isEmpty()) {
            PageState previous = history.pop();
            applyPage(previous.page, previous.category, previous.module);
            return;
        }
        if (page == Page.MODULE) {
            Category category = selectedModule != null ? selectedModule.category : selectedCategory;
            applyPage(Page.CATEGORY, category, null);
        } else if (page == Page.CATEGORY) {
            applyPage(Page.HOME, null, null);
        }
    }

    private void clearWaitingForKeyInput() {
        waitingForModuleKey = false;
        if (selectedModule != null) {
            for (V2SettingWidget widget : getWidgets(selectedModule)) {
                widget.clearWaiting();
            }
        }
    }

    private void stopSearchFocus() {
        if (searchFocused) {
            searchFocused = false;
            mc.onTextInputFocusChange(this, false);
        }
    }

    private void onSearchChanged() {
        String query = searchInput.getText().trim();
        if (!query.isEmpty()) {
            if (page != Page.SEARCH) {
                history.push(currentState());
                applyPage(Page.SEARCH, null, null);
            } else {
                contentScroll.scrollToTop();
            }
        } else if (page == Page.SEARCH) {
            if (!history.isEmpty()) {
                PageState previous = history.pop();
                applyPage(previous.page, previous.category, previous.module);
            } else {
                applyPage(Page.HOME, null, null);
            }
        }
    }

    private List<Module> getSearchResults() {
        String query = searchInput.getText().trim().toLowerCase();
        if (query.isEmpty()) return List.of();
        List<Module> results = new ArrayList<>();
        for (Module module : ModuleUtil.getAllModule()) {
            String name = module.name.toLowerCase();
            String category = formatCategory(module.category).toLowerCase();
            String suffix = module.getSuffix() == null ? "" : module.getSuffix().toLowerCase();
            if (name.contains(query) || category.contains(query) || suffix.contains(query)) {
                results.add(module);
            }
        }
        return results;
    }

    private List<Module> getModules(Category category) {
        if (category == null) return List.of();
        return modulesByCategory.computeIfAbsent(category, ModuleUtil::getAllModule);
    }

    private List<Module> getEnabledModules() {
        List<Module> enabled = new ArrayList<>();
        for (Module module : ModuleUtil.getAllModule()) {
            if (module.isEnable()) enabled.add(module);
        }
        return enabled;
    }

    private List<V2SettingWidget> getWidgets(Module module) {
        return widgetsByModule.computeIfAbsent(module, m -> {
            List<V2SettingWidget> widgets = new ArrayList<>();
            for (AbstractSetting<?> setting : m.getSettings()) {
                widgets.add(V2SettingWidget.create(setting));
            }
            return widgets;
        });
    }

    private int getAccentColor() {
        PigeonQwQ config = ModuleUtil.getModule(PigeonQwQ.class);
        if (config == null) return COLOR_ACCENT_FALLBACK;
        ColorUtil.Theme theme = config.theme.getValue();
        if (theme.isGradient()) {
            return theme.getMidColor();
        }
        return COLOR_ACCENT_FALLBACK;
    }

    public void openListEditor(ListSetting setting) {
        this.editingListSetting = setting;
        this.listInput = new V2TextInput("");
        this.editorScroll.scrollToTop();
        mc.onTextInputFocusChange(this, true);
    }

    private void closeListEditor() {
        if (this.editingListSetting != null) {
            mc.onTextInputFocusChange(this, false);
        }
        this.editingListSetting = null;
        this.listInput = null;
        this.editorScroll.scrollToTop();
    }

    private void handleEditorClick(MouseButtonEvent click) {
        EditorLayout layout = computeEditorLayout();
        int mouseX = (int) click.x();
        int mouseY = (int) click.y();
        if (!isInside(mouseX, mouseY, layout.panelX, layout.panelY, layout.panelW, layout.panelH)) {
            closeListEditor();
            return;
        }
        if (listInput != null && isInside(mouseX, mouseY, layout.inputX, layout.inputY, layout.inputW, layout.inputH)) {
            listInput.setCursorFromMouse(click.x(), layout.inputX + 6, layout.inputW - 12);
            return;
        }
        if (editingListSetting == null) return;
        ListSetting listSetting = editingListSetting;

        if (isInside(mouseX, mouseY, layout.clearX, layout.clearY, layout.clearW, layout.clearH)) {
            listSetting.clear();
            editorScroll.scrollToTop();
            return;
        }
        if (isInside(mouseX, mouseY, layout.listX, layout.listY, layout.listW, layout.listH)) {
            int row = (int) ((mouseY - layout.listY + editorScroll.getScroll()) / 16);
            if (row >= 0 && row < listSetting.size()) {
                int removeX = layout.listX + layout.listW - 14;
                if (mouseX >= removeX) {
                    listSetting.remove(listSetting.get(row));
                }
            }
        }
    }

    private void handleEditorKey(KeyEvent input) {
        if (input.isEscape()) {
            closeListEditor();
            return;
        }
        if (input.isConfirmation()) {
            if (editingListSetting != null && listInput != null && !listInput.getText().isEmpty()) {
                editingListSetting.add(listInput.getText());
                listInput.setText("");
            }
            return;
        }
        if (listInput != null) {
            listInput.handleKey(input, 256);
        }
    }

    private EditorLayout computeEditorLayout() {
        int panelW = Math.min(300, width - 40);
        int panelH = Math.min(220, height - 40);
        int panelX = (width - panelW) / 2;
        int panelY = (height - panelH) / 2;
        int inputX = panelX + 14;
        int inputY = panelY + 34;
        int inputW = panelW - 28;
        int inputH = 22;
        int clearW = 54;
        int clearH = 16;
        int clearX = panelX + panelW - 14 - clearW;
        int clearY = panelY + panelH - 10 - clearH;
        int listX = inputX;
        int listY = panelY + 64;
        int listW = inputW;
        int listH = Math.max(20, clearY - 8 - listY);
        return new EditorLayout(panelX, panelY, panelW, panelH, inputX, inputY, inputW, inputH, listX, listY, listW, listH, clearX, clearY, clearW, clearH);
    }

    private void renderEditorOverlay(GuiGraphicsExtractor context, int mouseX, int mouseY, int accent) {
        if (editingListSetting == null) return;
        EditorLayout layout = computeEditorLayout();
        context.fill(0, 0, width, height, 0x77000000);
        V2Renderer.roundedBorder(
                context,
                layout.panelX,
                layout.panelY,
                layout.panelW,
                layout.panelH,
                12,
                V2Renderer.withAlpha(accent, 0.85f),
                0xF5121620
        );

        String title = "Edit list: " + editingListSetting.getName();
        context.text(FontUtil.font, title, layout.panelX + 14, layout.panelY + 11, COLOR_TEXT, false);

        V2Renderer.roundedBorder(context, layout.inputX, layout.inputY, layout.inputW, layout.inputH, 6, V2Renderer.withAlpha(accent, 0.55f), 0x66000000);
        if (listInput != null) {
            listInput.render(context, layout.inputX + 6, layout.inputY, layout.inputW - 12, layout.inputH, COLOR_TEXT, accent, 1.0f);
        }

        ListSetting listSetting = editingListSetting;
        editorScroll.setMaxScroll(Math.max(0.0f, listSetting.size() * 16.0f - layout.listH));
        V2Renderer.roundedBorder(context, layout.listX, layout.listY, layout.listW, layout.listH, 8, 0x26FFFFFF, 0x14FFFFFF);
        context.enableScissor(layout.listX, layout.listY, layout.listX + layout.listW, layout.listY + layout.listH);
        float scroll = editorScroll.getScroll();
        for (int i = 0; i < listSetting.size(); i++) {
            int rowY = (int) (layout.listY + i * 16 - scroll);
            if (rowY + 16 < layout.listY || rowY > layout.listY + layout.listH) continue;
            boolean hovered = isInside(mouseX, mouseY, layout.listX, layout.listY, layout.listW, layout.listH)
                    && isInside(mouseX, mouseY, layout.listX, rowY, layout.listW, 16);
            if (hovered) {
                V2Renderer.roundedRect(context, layout.listX + 4, rowY + 2, layout.listW - 8, 12, 4, 0x22FFFFFF);
            }
            String item = listSetting.get(i);
            int removeX = layout.listX + layout.listW - 14;
            String itemText = fitEditText(item, removeX - layout.listX - 14);
            context.text(FontUtil.font, itemText, layout.listX + 8, V2Renderer.textY(rowY, 16), COLOR_TEXT, false);
            boolean removeHovered = hovered && mouseX >= removeX;
            context.text(FontUtil.font, "x", removeX, V2Renderer.textY(rowY, 16), removeHovered ? 0xFFFFFFFF : 0xFFFF6B6B, false);
        }
        context.disableScissor();
        editorScroll.drawScrollbar(context, layout.listX, layout.listY, layout.listW, layout.listH, accent);

        boolean clearHovered = isInside(mouseX, mouseY, layout.clearX, layout.clearY, layout.clearW, layout.clearH);
        V2Renderer.roundedBorder(
                context,
                layout.clearX,
                layout.clearY,
                layout.clearW,
                layout.clearH,
                8,
                V2Renderer.withAlpha(clearHovered ? 0x66FFFFFF : 0x33FFFFFF, 1.0f),
                V2Renderer.withAlpha(clearHovered ? 0x22FFFFFF : 0x10FFFFFF, 1.0f)
        );
        String clearLabel = "Clear All";
        int clearWidth = FontUtil.font.width(clearLabel);
        context.text(
                FontUtil.font,
                clearLabel,
                layout.clearX + (layout.clearW - clearWidth) / 2,
                V2Renderer.textY(layout.clearY, layout.clearH),
                clearHovered ? COLOR_TEXT : COLOR_MUTED,
                false
        );
        int hintX = layout.panelX + 14;
        hintX = drawKeycapHint(context, hintX, layout.clearY, "Enter", "add", 1.0f);
        drawKeycapHint(context, hintX + 8, layout.clearY, "Esc", "close", 1.0f);
    }

    private int drawKeycapHint(GuiGraphicsExtractor context, int x, int y, String keyLabel, String actionLabel, float alpha) {
        int keyHeight = 14;
        int keyWidth = FontUtil.font.width(keyLabel) + 8;
        int keyY = y + (16 - keyHeight) / 2;
        V2Renderer.roundedBorder(
                context,
                x,
                keyY,
                keyWidth,
                keyHeight,
                4,
                V2Renderer.withAlpha(0x55FFFFFF, alpha),
                V2Renderer.withAlpha(0x2AFFFFFF, alpha)
        );
        context.text(FontUtil.font, keyLabel, x + 4, V2Renderer.textY(keyY, keyHeight), V2Renderer.withAlpha(COLOR_TEXT, alpha), false);
        int actionX = x + keyWidth + 5;
        context.text(FontUtil.font, actionLabel, actionX, V2Renderer.textY(y, 16), V2Renderer.withAlpha(COLOR_MUTED, alpha), false);
        return actionX + FontUtil.font.width(actionLabel);
    }

    private String fitTitle(String text, int maxWidth) {
        if (FontUtil.font.width(text) <= maxWidth) return text;
        String result = text;
        while (result.length() > 1 && FontUtil.font.width(result + "...") > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }
        return result + "...";
    }

    private String fitEditText(String text, int maxWidth) {
        if (FontUtil.font.width(text) <= maxWidth) return text;
        String result = text;
        while (result.length() > 1 && FontUtil.font.width(result) > maxWidth) {
            result = result.substring(1);
        }
        return result;
    }

    private static String formatEnumName(String name) {
        if (name == null || name.isEmpty()) return "";
        String lower = name.toLowerCase();
        String[] parts = lower.split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!builder.isEmpty()) builder.append(' ');
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.toString();
    }

    private Layout computeLayout() {
        int margin = Math.max(10, Math.min(24, Math.min(width, height) / 16));
        int panelW = Math.min(600, width - margin * 2);
        int panelH = Math.min(400, height - margin * 2);
        if (panelW < 200) panelW = Math.max(120, width - 8);
        if (panelH < 150) panelH = Math.max(100, height - 8);
        int panelX = (width - panelW) / 2;
        int panelY = (height - panelH) / 2;
        int padding = 10;
        int sidebarW = Math.max(96, Math.min(136, panelW / 4));
        int sidebarX = panelX + padding;
        int sidebarY = panelY + padding;
        int sidebarH = panelH - padding * 2;
        int contentX = sidebarX + sidebarW + 10;
        int contentY = panelY + padding;
        int contentW = panelX + panelW - padding - contentX;
        int contentH = panelH - padding * 2;

        int sidebarHeaderH = 56;
        int searchX = sidebarX + 4;
        int searchY = sidebarY + 28;
        int searchW = sidebarW - 14;
        int searchH = 22;
        int sidebarViewportX = sidebarX + 4;
        int sidebarViewportY = sidebarY + sidebarHeaderH;
        int sidebarViewportW = sidebarW - 8;
        int sidebarViewportH = sidebarH - sidebarHeaderH - 4;

        int titleW = contentW - 8;
        int backW = 48;
        int backH = 20;
        int backX = contentX + titleW - 8 - backW;
        int backY = contentY + (TITLE_HEIGHT - backH) / 2;

        int viewportX = contentX;
        int viewportY = contentY + TITLE_HEIGHT + CONTENT_GAP;
        int viewportW = contentW;
        int viewportH = contentH - TITLE_HEIGHT - CONTENT_GAP;

        return new Layout(
                panelX, panelY, panelW, panelH,
                sidebarX, sidebarY, sidebarW, sidebarH,
                searchX, searchY, searchW, searchH,
                sidebarViewportX, sidebarViewportY, sidebarViewportW, sidebarViewportH,
                contentX, contentY, contentW, contentH,
                contentX, contentY, titleW, TITLE_HEIGHT,
                backX, backY, backW, backH,
                viewportX, viewportY, viewportW, viewportH
        );
    }

    private float frameDelta() {
        long now = System.nanoTime();
        float delta = (now - lastFrameTime) / 1_000_000_000.0f;
        lastFrameTime = now;
        return Math.max(0.0f, Math.min(delta, 0.1f));
    }

    private static float ease(float t) {
        return t * t * (3.0f - 2.0f * t);
    }

    private static boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private static String formatCategory(Category category) {
        String name = category.name();
        return name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase();
    }

    private static String getKeyDisplayName(int key) {
        if (key <= 0) return "NONE";
        String keyName = InputConstants.Type.KEYBOARD
                .getOrCreate(key)
                .getName()
                .replace("key.keyboard.", "")
                .replace(".", " ")
                .toLowerCase();
        if (!keyName.isEmpty()) {
            keyName = keyName.substring(0, 1).toUpperCase() + keyName.substring(1);
        }
        return keyName;
    }

    private record Layout(
            int panelX, int panelY, int panelW, int panelH,
            int sidebarX, int sidebarY, int sidebarW, int sidebarH,
            int searchX, int searchY, int searchW, int searchH,
            int sidebarViewportX, int sidebarViewportY, int sidebarViewportW, int sidebarViewportH,
            int contentX, int contentY, int contentW, int contentH,
            int titleX, int titleY, int titleW, int titleH,
            int backX, int backY, int backW, int backH,
            int viewportX, int viewportY, int viewportW, int viewportH
    ) {
    }

    private record EditorLayout(
            int panelX, int panelY, int panelW, int panelH,
            int inputX, int inputY, int inputW, int inputH,
            int listX, int listY, int listW, int listH,
            int clearX, int clearY, int clearW, int clearH
    ) {
    }

    private record PageState(Page page, Category category, Module module) {
    }
}
