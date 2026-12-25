package antan.itemlock.client;

import antan.itemlock.ItemLock;
import antan.itemlock.message.GuiMessages;
import antan.itemlock.message.Messages;
import antan.itemlock.network.ActionPayload;
import antan.itemlock.network.RequestViewPayload;
import antan.itemlock.network.ViewIds;
import antan.itemlock.network.ViewPayload;
import antan.itemlock.network.ViewRow;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class ItemLockScreen extends Screen {
    private static final ResourceLocation PANEL = ItemLock.id("textures/gui/panel.png");
    private static final ResourceLocation TABS = ItemLock.id("textures/gui/tabs.png");
    private static final ResourceLocation ROW = ItemLock.id("textures/gui/row.png");
    private static final ResourceLocation SLOT = ItemLock.id("textures/gui/slot.png");
    private static final ResourceLocation BUTTONS = ItemLock.id("textures/gui/buttons.png");
    private static final ResourceLocation ARROWS = ItemLock.id("textures/gui/arrows.png");

    private static final int WIDTH = 256;
    private static final int HEIGHT = 200;
    private static final int ROWS = 6;
    private static final int ROW_HEIGHT = 20;
    private static final int ROW_WIDTH = 224;
    private static final int LIST_Y = 54;
    private static final int TAB_Y = 32;
    private static final int FOOTER_Y = 176;
    private static final int GRID_COLUMNS = 12;
    private static final int GRID_ROWS = 5;
    private static final int GRID_PAGE = GRID_COLUMNS * GRID_ROWS;
    private static final int BUTTON_WIDTH = 80;
    private static final int SECOND_X = 144;
    private static final int TAB_WIDTH = 60;
    private static final int TEXT = 0xFFE0E6F0;
    private static final int MUTED = 0xFF98A2B8;

    private enum PickMode {
        LOCK,
        EXCEPT,
        PREVIEW
    }

    private boolean manage;
    private int view;
    private String arg;
    private String name;
    private String filter;
    private boolean picker;
    private String query;
    private String options = "";
    private PickMode pickMode = PickMode.LOCK;
    private String confirming = "";
    private boolean requested;
    private int page;
    private int pages = 1;
    private int pickerPage;
    private List<ViewRow> rows = List.of();
    private List<ItemStack> rowIcons = List.of();
    private List<ItemStack> pickerItems = List.of();
    private EditBox search;

    public ItemLockScreen(boolean manage, int view, String arg, String name, String filter, boolean picker, String query) {
        super(Component.literal("Item Lock"));
        this.manage = manage;
        this.view = view;
        this.arg = arg;
        this.name = name;
        this.filter = filter;
        this.picker = picker;
        this.query = query;
    }

    @Override
    protected void init() {
        search = null;
        if (picker) {
            search = box(16, TAB_Y + 2, ROW_WIDTH, GuiMessages.SEARCH_HINT.get(), query, text -> {
                query = text;
                pickerPage = 0;
                refilter();
            });
            box(16, 150, ROW_WIDTH, GuiMessages.OPTIONS_HINT.get(), options, text -> options = text);
            setInitialFocus(search);
            refilter();
        } else if (view == ViewIds.CONFISCATED) {
            filterBox(192);
        } else if (view == ViewIds.HISTORY) {
            filterBox(108);
        } else if (view == ViewIds.GROUPS && manage) {
            box(32, FOOTER_Y + 2, 108, GuiMessages.GROUP_HINT.get(), query, text -> query = text);
        }
        if (!requested) {
            requested = true;
            request();
        }
    }

    private void filterBox(int width) {
        box(32, FOOTER_Y + 2, width, GuiMessages.FILTER_HINT.get(), filter, text -> {
            filter = text;
            page = 0;
            request();
        });
    }

    private EditBox box(int x, int y, int width, Component hint, String value, Consumer<String> responder) {
        EditBox box = new EditBox(font, left() + x, top() + y, width, 16, hint);
        box.setMaxLength(200);
        box.setHint(hint);
        box.setValue(value);
        box.setResponder(responder);
        addRenderableWidget(box);
        return box;
    }

    private RequestViewPayload current() {
        return new RequestViewPayload(view, arg, filter, page);
    }

    private void request() {
        ClientNetwork.requestView(current());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void setView(ViewPayload payload) {
        RequestViewPayload shown = payload.request();
        if (shown.view() != view || !Objects.equals(shown.arg(), arg) || !Objects.equals(shown.filter(), filter)) {
            return;
        }
        manage = payload.manage();
        rows = payload.rows();
        rowIcons = rows.stream().map(row -> stack(row.item())).toList();
        page = shown.page();
        pages = payload.pages();
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private static int pageCount(int total, int perPage) {
        return Math.max(1, (total + perPage - 1) / perPage);
    }

    private static ItemStack stack(String id) {
        ResourceLocation location = id.isEmpty() ? null : ResourceLocation.tryParse(id);
        if (location == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(location);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    private void refilter() {
        String needle = query.toLowerCase(Locale.ROOT);
        pickerItems = BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> !id.equals(BuiltInRegistries.ITEM.getDefaultKey()))
                .sorted()
                .map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id)))
                .filter(stack -> needle.isEmpty()
                        || BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(needle)
                        || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(needle))
                .collect(Collectors.toList());
    }

    private void act(int action, String first, String second) {
        ClientNetwork.sendAction(new ActionPayload(action, first, second, current()));
    }

    private void goTo(int newView, String newArg, String newName) {
        view = newView;
        arg = newArg;
        name = newName;
        filter = "";
        query = "";
        confirming = "";
        page = 0;
        pages = 1;
        rows = List.of();
        rowIcons = List.of();
        picker = false;
        requested = true;
        rebuildWidgets();
        request();
    }

    private void setPicker(boolean enabled) {
        picker = enabled;
        pickerPage = 0;
        query = "";
        rebuildWidgets();
        if (!enabled) {
            request();
        }
    }

    private String scope() {
        return switch (view) {
            case ViewIds.PLAYER -> "player:" + arg;
            case ViewIds.GROUP -> "group:" + arg;
            default -> "global";
        };
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private Component firstButton() {
        if (!manage) {
            return null;
        }
        if (picker) {
            return switch (pickMode) {
                case LOCK -> GuiMessages.BTN_MODE_LOCK.get();
                case EXCEPT -> GuiMessages.BTN_MODE_EXCEPT.get();
                case PREVIEW -> GuiMessages.BTN_MODE_PREVIEW.get();
            };
        }
        return view == ViewIds.GLOBAL || view == ViewIds.PLAYER || view == ViewIds.GROUP ? GuiMessages.BTN_ADD.get() : null;
    }

    private Component secondButton() {
        if (picker || view == ViewIds.HISTORY || view == ViewIds.ASSIGN) {
            return GuiMessages.BTN_BACK.get();
        }
        return switch (view) {
            case ViewIds.PLAYER -> GuiMessages.BTN_HISTORY_SHORT.get();
            case ViewIds.GROUP -> manage ? GuiMessages.BTN_ASSIGN.get() : null;
            case ViewIds.GROUPS -> manage ? GuiMessages.BTN_CREATE.get() : null;
            default -> null;
        };
    }

    private void pressFirst() {
        if (picker) {
            pickMode = PickMode.values()[(pickMode.ordinal() + 1) % PickMode.values().length];
        } else {
            setPicker(true);
        }
    }

    private void pressSecond() {
        if (picker) {
            setPicker(false);
            return;
        }
        switch (view) {
            case ViewIds.HISTORY -> {
                if (arg.isEmpty()) {
                    goTo(ViewIds.GLOBAL, "", "");
                } else {
                    goTo(ViewIds.PLAYER, arg, name);
                }
            }
            case ViewIds.ASSIGN -> goTo(ViewIds.GROUP, arg, name);
            case ViewIds.PLAYER -> goTo(ViewIds.HISTORY, arg, name);
            case ViewIds.GROUP -> goTo(ViewIds.ASSIGN, arg, name);
            case ViewIds.GROUPS -> {
                if (!query.isBlank()) {
                    act(ViewIds.GROUP_CREATE, query.trim(), "");
                }
            }
            default -> {
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        int left = left();
        int top = top();
        if (!picker && inside(mx, my, left + 8, top + TAB_Y, TAB_WIDTH * 4, 20)) {
            int tab = (int) ((mx - left - 8) / TAB_WIDTH);
            goTo(new int[]{ViewIds.GLOBAL, ViewIds.PLAYERS, ViewIds.GROUPS, ViewIds.CONFISCATED}[Math.clamp(tab, 0, 3)], "", "");
            return true;
        }
        if (inside(mx, my, left + 8, top + FOOTER_Y, 20, 20)) {
            changePage(-1);
            return true;
        }
        if (inside(mx, my, left + 228, top + FOOTER_Y, 20, 20)) {
            changePage(1);
            return true;
        }
        if (firstButton() != null && inside(mx, my, left + 32, top + FOOTER_Y, BUTTON_WIDTH, 20)) {
            pressFirst();
            return true;
        }
        if (secondButton() != null && inside(mx, my, left + SECOND_X, top + FOOTER_Y, BUTTON_WIDTH, 20)) {
            pressSecond();
            return true;
        }
        if (picker) {
            int index = gridIndex(mx, my);
            if (index >= 0) {
                apply(BuiltInRegistries.ITEM.getKey(pickerItems.get(index).getItem()).toString());
                return true;
            }
        } else {
            int index = rowIndex(mx, my);
            if (index >= 0) {
                clickRow(rows.get(index), button);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        if (enter && picker && search != null && search.isFocused() && !query.isBlank() && !query.trim().contains(" ")) {
            apply(query.trim());
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        changePage(vertical > 0 ? -1 : 1);
        return true;
    }

    private void changePage(int delta) {
        if (picker) {
            pickerPage = Math.clamp(pickerPage + delta, 0, pageCount(pickerItems.size(), GRID_PAGE) - 1);
            return;
        }
        int next = Math.clamp(page + delta, 0, pages - 1);
        if (next != page) {
            page = next;
            request();
        }
    }

    private int rowIndex(double mx, double my) {
        int x = left() + 16;
        int y = top() + LIST_Y;
        if (!inside(mx, my, x, y, ROW_WIDTH, ROWS * ROW_HEIGHT)) {
            return -1;
        }
        int index = (int) ((my - y) / ROW_HEIGHT);
        return index < rows.size() ? index : -1;
    }

    private int gridIndex(double mx, double my) {
        int x = left() + 20;
        int y = top() + LIST_Y;
        if (!inside(mx, my, x, y, GRID_COLUMNS * 18, GRID_ROWS * 18)) {
            return -1;
        }
        int index = pickerPage * GRID_PAGE + (int) ((my - y) / 18) * GRID_COLUMNS + (int) ((mx - x) / 18);
        return index < pickerItems.size() ? index : -1;
    }

    private void apply(String target) {
        String spec = pickMode == PickMode.EXCEPT && !target.startsWith("!") ? "!" + target : target;
        if (pickMode != PickMode.EXCEPT && !options.isBlank()) {
            spec = spec + " " + options.trim();
        }
        if (pickMode == PickMode.PREVIEW) {
            act(ViewIds.PREVIEW, scope(), spec);
            onClose();
            return;
        }
        act(ViewIds.ADD, scope(), spec);
        setPicker(false);
    }

    private boolean confirm(String id) {
        if (confirming.equals(id)) {
            confirming = "";
            return true;
        }
        confirming = id;
        return false;
    }

    private void clickRow(ViewRow row, int button) {
        switch (view) {
            case ViewIds.PLAYERS -> goTo(ViewIds.PLAYER, row.id(), row.title());
            case ViewIds.GROUPS -> {
                if (manage && hasShiftDown() && button == 1) {
                    if (confirm(row.id())) {
                        act(ViewIds.GROUP_DELETE, row.id(), "");
                    }
                } else {
                    goTo(ViewIds.GROUP, row.id(), row.title());
                }
            }
            case ViewIds.GLOBAL, ViewIds.PLAYER, ViewIds.GROUP -> {
                if (!manage || row.id().isEmpty()) {
                    return;
                }
                if (row.id().startsWith("member:")) {
                    act(ViewIds.UNASSIGN_MEMBER, arg, row.id().substring(7));
                } else {
                    act(ViewIds.REMOVE, scope(), row.id());
                }
            }
            case ViewIds.ASSIGN -> {
                if (manage) {
                    act(line(row, 0).equals("member") ? ViewIds.UNASSIGN_MEMBER : ViewIds.ASSIGN_MEMBER, arg, row.id());
                }
            }
            case ViewIds.CONFISCATED -> {
                if (!manage) {
                    return;
                }
                if (hasShiftDown() && button == 1) {
                    if (confirm(row.id())) {
                        act(ViewIds.DESTROY, row.id(), "");
                    }
                } else if (hasShiftDown()) {
                    act(ViewIds.TAKE, row.id(), "");
                } else if (button == 0) {
                    act(ViewIds.RESTORE, row.id(), "");
                }
            }
            default -> {
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(PANEL, left(), top(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = left();
        int top = top();
        graphics.drawString(font, title(), left + 10, top + 12, TEXT, true);
        int total = picker ? pageCount(pickerItems.size(), GRID_PAGE) : pages;
        int current = picker ? pickerPage : page;
        Component pageText = GuiMessages.PAGE.get(current + 1, total);
        graphics.drawString(font, pageText, left + WIDTH - 10 - font.width(pageText), top + 12, MUTED, false);
        if (picker) {
            renderPicker(graphics, mouseX, mouseY);
        } else {
            renderTabs(graphics, mouseX, mouseY);
            renderRows(graphics, mouseX, mouseY);
        }
        renderFooter(graphics, mouseX, mouseY);
    }

    private Component title() {
        if (picker) {
            return GuiMessages.TITLE_PICKER.get();
        }
        return switch (view) {
            case ViewIds.PLAYERS -> GuiMessages.TITLE_PLAYERS.get();
            case ViewIds.PLAYER -> GuiMessages.TITLE_PLAYER.get(name);
            case ViewIds.CONFISCATED -> GuiMessages.TITLE_CONFISCATED.get();
            case ViewIds.HISTORY -> GuiMessages.TITLE_HISTORY.get(name);
            case ViewIds.GROUPS -> GuiMessages.TITLE_GROUPS.get();
            case ViewIds.GROUP -> GuiMessages.TITLE_GROUP.get(name);
            case ViewIds.ASSIGN -> GuiMessages.TITLE_ASSIGN.get(name);
            default -> GuiMessages.TITLE_GLOBAL.get();
        };
    }

    private void renderTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        Component[] labels = {GuiMessages.TAB_GLOBAL.get(), GuiMessages.TAB_PLAYERS.get(), GuiMessages.TAB_GROUPS.get(),
                GuiMessages.TAB_CONFISCATED.get()};
        int active = switch (view) {
            case ViewIds.GLOBAL -> 0;
            case ViewIds.GROUPS, ViewIds.GROUP, ViewIds.ASSIGN -> 2;
            case ViewIds.CONFISCATED -> 3;
            default -> 1;
        };
        for (int tab = 0; tab < labels.length; tab++) {
            int x = left() + 8 + tab * TAB_WIDTH;
            int y = top() + TAB_Y;
            graphics.blit(TABS, x, y, 0, tab == active ? 20 : 0, TAB_WIDTH, 20, TAB_WIDTH, 40);
            graphics.drawCenteredString(font, labels[tab], x + TAB_WIDTH / 2, y + 6, TEXT);
        }
    }

    private void renderRows(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left() + 16;
        int y = top() + LIST_Y;
        if (rows.isEmpty()) {
            graphics.drawCenteredString(font, GuiMessages.EMPTY.get(), left() + WIDTH / 2, y + 50, MUTED);
            return;
        }
        int hovered = rowIndex(mouseX, mouseY);
        for (int slot = 0; slot < ROWS; slot++) {
            int index = slot;
            if (index >= rows.size()) {
                break;
            }
            ViewRow row = rows.get(index);
            int rowY = y + slot * ROW_HEIGHT;
            graphics.blit(ROW, x, rowY, 0, index == hovered ? 20 : 0, ROW_WIDTH, 20, ROW_WIDTH, 40);
            ItemStack icon = rowIcons.get(index);
            if (!icon.isEmpty()) {
                graphics.renderItem(icon, x + 2, rowY + 2);
            }
            graphics.drawString(font, font.plainSubstrByWidth(titleOf(row), ROW_WIDTH - 28), x + 24, rowY + 1, TEXT, false);
            graphics.drawString(font, font.plainSubstrByWidth(subtitleOf(row), ROW_WIDTH - 28), x + 24, rowY + 10, MUTED, false);
        }
        if (hovered >= 0) {
            List<Component> hints = hintsFor(rows.get(hovered));
            if (!hints.isEmpty()) {
                graphics.renderComponentTooltip(font, hints, mouseX, mouseY);
            }
        }
    }

    private List<Component> hintsFor(ViewRow row) {
        List<Component> hints = new ArrayList<>();
        switch (view) {
            case ViewIds.GLOBAL, ViewIds.PLAYER, ViewIds.GROUP -> {
                if (manage && !row.id().isEmpty()) {
                    hints.add(row.id().startsWith("member:") ? GuiMessages.LORE_MEMBER_REMOVE.get() : GuiMessages.LORE_UNLOCK.get());
                }
                if (!line(row, 4).isEmpty()) {
                    hints.add(Component.literal(line(row, 4)));
                }
            }
            case ViewIds.PLAYERS -> hints.add(GuiMessages.LORE_OPEN.get());
            case ViewIds.GROUPS -> {
                hints.add(GuiMessages.LORE_OPEN.get());
                if (manage) {
                    hints.add(confirming.equals(row.id()) ? GuiMessages.LORE_CONFIRM.get() : GuiMessages.LORE_GROUP_DELETE.get());
                }
            }
            case ViewIds.ASSIGN -> {
                if (manage) {
                    hints.add(line(row, 0).equals("member") ? GuiMessages.LORE_MEMBER_REMOVE.get() : GuiMessages.LORE_MEMBER_ADD.get());
                }
            }
            case ViewIds.CONFISCATED -> {
                if (manage) {
                    hints.add(GuiMessages.LORE_RESTORE.get());
                    hints.add(GuiMessages.LORE_TAKE.get());
                    hints.add(confirming.equals(row.id()) ? GuiMessages.LORE_CONFIRM.get() : GuiMessages.LORE_DESTROY.get());
                }
            }
            default -> {
            }
        }
        return hints;
    }

    private String titleOf(ViewRow row) {
        return switch (view) {
            case ViewIds.CONFISCATED -> row.title() + " x" + line(row, 3);
            case ViewIds.HISTORY -> row.item().isEmpty() ? row.title() : row.title() + "  " + row.item();
            default -> row.title();
        };
    }

    private String subtitleOf(ViewRow row) {
        List<String> parts = new ArrayList<>();
        switch (view) {
            case ViewIds.GLOBAL, ViewIds.PLAYER, ViewIds.GROUP -> {
                if (row.id().startsWith("member:")) {
                    parts.add(GuiMessages.LORE_MEMBER.get().getString());
                } else {
                    parts.add(scopeName(line(row, 0)));
                    parts.add(GuiMessages.LORE_BY.get(line(row, 1)).getString());
                    parts.add(line(row, 3).isEmpty() ? GuiMessages.LORE_PERMANENT.get().getString()
                            : GuiMessages.LORE_EXPIRES.get(line(row, 3)).getString());
                    parts.add(line(row, 4));
                }
            }
            case ViewIds.PLAYERS -> {
                parts.add((line(row, 0).equals("online") ? GuiMessages.LORE_ONLINE : GuiMessages.LORE_OFFLINE).get().getString());
                parts.add(GuiMessages.LORE_LOCKS.get(line(row, 1)).getString());
            }
            case ViewIds.GROUPS -> parts.add(GuiMessages.LORE_GROUP.get(line(row, 0), line(row, 1)).getString());
            case ViewIds.ASSIGN -> parts.add(line(row, 0).equals("member") ? GuiMessages.LORE_MEMBER.get().getString() : "");
            case ViewIds.CONFISCATED -> {
                parts.add(GuiMessages.LORE_OWNER.get(line(row, 0)).getString());
                parts.add(line(row, 1));
                parts.add(line(row, 2));
            }
            default -> {
                parts.add(line(row, 0));
                parts.add(line(row, 2));
                parts.add(line(row, 3));
            }
        }
        return parts.stream().filter(part -> !part.isEmpty()).collect(Collectors.joining("  |  "));
    }

    private static String scopeName(String scope) {
        if (scope.startsWith("group ")) {
            return Messages.SCOPE_GROUP.get(scope.substring(6)).getString();
        }
        return (scope.equals("global") ? Messages.SCOPE_GLOBAL : Messages.SCOPE_PLAYER).get().getString();
    }

    private static String line(ViewRow row, int index) {
        return index < row.lines().size() ? row.lines().get(index) : "";
    }

    private void renderPicker(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left() + 20;
        int y = top() + LIST_Y;
        int hovered = gridIndex(mouseX, mouseY);
        int start = pickerPage * GRID_PAGE;
        for (int offset = 0; offset < GRID_PAGE && start + offset < pickerItems.size(); offset++) {
            int cellX = x + (offset % GRID_COLUMNS) * 18;
            int cellY = y + (offset / GRID_COLUMNS) * 18;
            graphics.blit(SLOT, cellX, cellY, start + offset == hovered ? 18 : 0, 0, 18, 18, 36, 18);
            graphics.renderItem(pickerItems.get(start + offset), cellX + 1, cellY + 1);
        }
        graphics.drawCenteredString(font, GuiMessages.ENTER_HINT.get(), left() + WIDTH / 2, top() + 167, MUTED);
        if (hovered >= 0) {
            graphics.renderTooltip(font, pickerItems.get(hovered), mouseX, mouseY);
        }
    }

    private void renderFooter(GuiGraphics graphics, int mouseX, int mouseY) {
        int left = left();
        int y = top() + FOOTER_Y;
        graphics.blit(ARROWS, left + 8, y, 0, inside(mouseX, mouseY, left + 8, y, 20, 20) ? 20 : 0, 20, 20, 40, 40);
        graphics.blit(ARROWS, left + 228, y, 20, inside(mouseX, mouseY, left + 228, y, 20, 20) ? 20 : 0, 20, 20, 40, 40);
        Component first = firstButton();
        if (first != null) {
            drawButton(graphics, left + 32, y, first, mouseX, mouseY);
        }
        Component second = secondButton();
        if (second != null) {
            drawButton(graphics, left + SECOND_X, y, second, mouseX, mouseY);
        }
    }

    private void drawButton(GuiGraphics graphics, int x, int y, Component label, int mouseX, int mouseY) {
        int v = inside(mouseX, mouseY, x, y, BUTTON_WIDTH, 20) ? 20 : 0;
        graphics.blit(BUTTONS, x, y, 0, v, BUTTON_WIDTH, 20, 80, 60);
        graphics.drawCenteredString(font, label, x + BUTTON_WIDTH / 2, y + 6, TEXT);
    }
}
