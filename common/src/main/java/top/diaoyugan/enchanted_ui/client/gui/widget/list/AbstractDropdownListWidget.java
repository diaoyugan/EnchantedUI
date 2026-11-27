package top.diaoyugan.enchanted_ui.client.gui.widget.list;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import top.diaoyugan.enchanted_ui.api.client.gui.UILocalization;
import top.diaoyugan.enchanted_ui.client.gui.widget.overlay.OverlayRenderableWidget;
import top.diaoyugan.enchanted_ui.client.gui.widget.scroll.ScrollBarWidget;

import java.util.List;

abstract class AbstractDropdownListWidget extends AbstractWidget implements OverlayRenderableWidget {
    protected static final int HEADER_HEIGHT = 20;
    protected static final int ROW_HEIGHT = 20;
    protected static final int PANEL_PADDING = 4;
    protected static final int SCROLLBAR_WIDTH = ScrollBarWidget.DEFAULT_WIDTH;
    protected static final int DEFAULT_VISIBLE_ROWS = 5;

    private final Component label;
    private final Component emptyText;
    private final int visibleRows;
    private final ScrollBarWidget scrollBar;

    private boolean expanded;
    private int scrollIndex;
    private int maxScrollIndex;

    protected AbstractDropdownListWidget(int x, int y, int width, Component label, int visibleRows) {
        this(x, y, width, label, visibleRows, UILocalization.frameworkText("dropdown.empty", "No entries"));
    }

    protected AbstractDropdownListWidget(int x, int y, int width, Component label, int visibleRows, Component emptyText) {
        super(x, y, width, HEADER_HEIGHT, label);
        this.label = label;
        this.emptyText = emptyText;
        this.visibleRows = Math.max(1, visibleRows);
        this.scrollBar = new ScrollBarWidget(() -> this.visibleRows, () -> scrollIndex,
                () -> maxScrollIndex, index -> scrollIndex = index, 16);
    }

    protected abstract List<Component> entries();

    protected Component headerText() {
        return label.copy().append(Component.literal(" (" + entries().size() + ")"));
    }

    protected abstract int footerHeight();

    protected abstract void extractFooter(GuiGraphicsExtractor guiGraphics, int left, int top, int mouseX, int mouseY, float partialTick);

    protected abstract boolean mouseClickedInFooter(MouseButtonEvent event, boolean doubleClick, int left, int top);

    protected abstract boolean mouseReleasedInFooter(MouseButtonEvent event, int left, int top);

    protected abstract boolean mouseDraggedInFooter(MouseButtonEvent event, double dragX, double dragY, int left, int top);

    protected abstract boolean keyPressedInFooter(KeyEvent event);

    protected abstract boolean charTypedInFooter(net.minecraft.client.input.CharacterEvent event);

    protected abstract boolean preeditUpdatedInFooter(net.minecraft.client.input.PreeditEvent event);

    protected abstract int entryActionWidth();

    protected abstract void onEntryAction(int index);

    protected void onEntryClicked(int index) {
    }

    protected boolean entrySelectable() {
        return false;
    }

    protected abstract void setInnerFocus(boolean focused);

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        int x = getX();
        int y = getY();
        int width = getWidth();
        int height = getHeight();

        int backgroundColor = !active ? 0xFF252525 : isHighlighted() ? 0xFF555555 : 0xFF333333;
        int textColor = active ? 0xFFFFFFFF : 0xFF777777;
        guiGraphics.fill(x, y, x + width, y + height, backgroundColor);
        drawScrollingHeader(guiGraphics, x + 6, x + width - 16, y + 6, textColor);
        guiGraphics.text(
                Minecraft.getInstance().font,
                Component.literal(expanded ? "^" : "v"),
                x + width - 10,
                y + 6,
                textColor,
                false
        );
    }

    private void drawScrollingHeader(
            GuiGraphicsExtractor guiGraphics,
            int left,
            int right,
            int y,
            int color
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        Component text = headerText();
        int availableWidth = right - left;
        int textWidth = minecraft.font.width(text);
        int offset = 0;
        if (textWidth > availableWidth) {
            int overflow = textWidth - availableWidth;
            double phase = (System.currentTimeMillis() % 6000L) / 6000.0D;
            double pingPong = 0.5D - 0.5D * Math.cos(phase * Math.PI * 2.0D);
            offset = (int) Math.round(overflow * pingPong);
        }

        guiGraphics.enableScissor(left, getY(), right, getY() + getHeight());
        guiGraphics.text(minecraft.font, text, left - offset, y, color, false);
        guiGraphics.disableScissor();
    }

    @Override
    public void extractOverlayRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (!active || !expanded || !visible) {
            return;
        }

        int left = getX();
        int top = getY() + getHeight();
        int right = left + getWidth();
        int bottom = top + overlayHeight();

        guiGraphics.fill(left, top, right, bottom, 0xEE222222);
        guiGraphics.outline(left, top, getWidth(), overlayHeight(), 0xFF666666);

        int listTop = listTop();
        int listHeight = listHeight();
        List<Component> entryComponents = entries();
        updateScrollBar(entryComponents.size());
        int listRight = listRight();

        guiGraphics.enableScissor(left + PANEL_PADDING, listTop, listRight, listTop + listHeight);
        if (entryComponents.isEmpty()) {
            guiGraphics.text(
                    Minecraft.getInstance().font,
                    emptyText,
                    left + PANEL_PADDING,
                    listTop + 6,
                    0xFFAAAAAA,
                    false
            );
        } else {
            int visibleCount = visibleEntryCount();
            for (int row = 0; row < visibleCount; row++) {
                int index = scrollIndex + row;
                if (index >= entryComponents.size()) {
                    break;
                }
                int rowTop = listTop + row * ROW_HEIGHT;
                boolean hovered = mouseX >= left + PANEL_PADDING && mouseX < listRight
                        && mouseY >= rowTop && mouseY < rowTop + ROW_HEIGHT;
                guiGraphics.fill(left + PANEL_PADDING, rowTop, listRight, rowTop + ROW_HEIGHT, hovered ? 0xAA444444 : 0xAA2A2A2A);
                guiGraphics.text(
                        Minecraft.getInstance().font,
                        entryComponents.get(index),
                        left + PANEL_PADDING + 4,
                        rowTop + 6,
                        0xFFFFFFFF,
                        false
                );
                renderEntryAction(guiGraphics, index, rowTop, listRight);
            }
        }
        guiGraphics.disableScissor();

        scrollBar.extractRenderState(guiGraphics);

        if (footerHeight() > 0) {
            extractFooter(guiGraphics, left, footerTop(), mouseX, mouseY, partialTick);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!isActive()) {
            collapse();
            return false;
        }
        if (event.isLeftMouse()) {
            scrollBar.cancelDrag();
        }
        double mouseX = event.x();
        double mouseY = event.y();
        if (isHeaderHovered(mouseX, mouseY)) {
            if (expanded) {
                collapse();
            } else {
                expanded = true;
            }
            playClickSound();
            return true;
        }

        if (!expanded) {
            return false;
        }

        if (!overlayContains(mouseX, mouseY)) {
            collapse();
            return false;
        }

        int entryCount = entries().size();
        updateScrollBar(entryCount);
        if (scrollBar.mouseClicked(event, doubleClick)) {
            return true;
        }

        int clickedIndex = entryIndexAt(mouseX, mouseY);
        if (clickedIndex >= 0 && clickedIndex < entryCount) {
            if (entryActionWidth() > 0 && mouseX >= actionLeft()) {
                onEntryAction(clickedIndex);
                playClickSound();
            } else if (entrySelectable()) {
                onEntryClicked(clickedIndex);
                playClickSound();
            }
            return true;
        }

        if (mouseClickedInFooter(event, doubleClick, getX(), footerTop())) {
            return true;
        }

        // The overlay is visually above the page's widgets, so every click in
        // its bounds must be consumed even when it lands on padding or a track.
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (scrollBar.mouseReleased(event)) {
            return true;
        }
        return isActive() && expanded && mouseReleasedInFooter(event, getX(), footerTop());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!isActive() || !expanded) {
            scrollBar.cancelDrag();
            return false;
        }
        if (scrollBar.isDragging()) {
            updateScrollBar(entries().size());
            return scrollBar.mouseDragged(event, dragX, dragY);
        }
        return mouseDraggedInFooter(event, dragX, dragY, getX(), footerTop());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!active || !expanded || !overlayContains(mouseX, mouseY)) {
            return false;
        }
        updateScrollBar(entries().size());
        if (maxScrollIndex == 0) {
            return false;
        }
        if (verticalAmount > 0) {
            scrollIndex = Math.max(0, scrollIndex - 1);
        } else if (verticalAmount < 0) {
            scrollIndex = Math.min(maxScrollIndex, scrollIndex + 1);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!active || !expanded) {
            return false;
        }
        return keyPressedInFooter(event);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        if (!active || !expanded) {
            return false;
        }
        return charTypedInFooter(event);
    }

    @Override
    public boolean preeditUpdated(net.minecraft.client.input.PreeditEvent event) {
        if (!active || !expanded) {
            return false;
        }
        return preeditUpdatedInFooter(event);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isHeaderHovered(mouseX, mouseY) || (expanded && overlayContains(mouseX, mouseY));
    }

    @Override
    public boolean isOverlayExpanded() {
        return active && expanded;
    }

    @Override
    public boolean overlayContains(double mouseX, double mouseY) {
        return containsOverlayArea(mouseX, mouseY);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused && !expanded) {
            setInnerFocus(false);
        }
    }

    protected int listTop() {
        return getY() + getHeight() + PANEL_PADDING;
    }

    protected int listHeight() {
        return Math.max(ROW_HEIGHT, visibleEntryCount() * ROW_HEIGHT);
    }

    protected int footerTop() {
        return listTop() + listHeight() + PANEL_PADDING;
    }

    protected int overlayHeight() {
        return PANEL_PADDING + listHeight() + (footerHeight() > 0 ? PANEL_PADDING + footerHeight() : 0) + PANEL_PADDING;
    }

    @Override
    public int overlayBottom() {
        return getY() + getHeight() + overlayHeight();
    }

    protected int visibleEntryCount() {
        return Math.min(visibleRows, Math.max(1, entries().size()));
    }

    protected Component label() {
        return label;
    }

    protected boolean expanded() {
        return expanded;
    }

    protected void collapse() {
        expanded = false;
        scrollBar.cancelDrag();
        setInnerFocus(false);
    }

    protected void playClickSound() {
        playDownSound(Minecraft.getInstance().getSoundManager());
    }

    protected int actionLeft() {
        return listRight() - entryActionWidth();
    }

    private int listRight() {
        return getRight() - PANEL_PADDING - (scrollBar.isVisible() ? SCROLLBAR_WIDTH + 2 : 0);
    }

    private boolean isHeaderHovered(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX < getRight() && mouseY >= getY() && mouseY < getBottom();
    }

    private boolean containsOverlayArea(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX < getRight() && mouseY >= getBottom() && mouseY < overlayBottom();
    }

    private int entryIndexAt(double mouseX, double mouseY) {
        int listTop = listTop();
        int listBottom = listTop + listHeight();
        if (mouseX < getX() + PANEL_PADDING || mouseX >= listRight() || mouseY < listTop || mouseY >= listBottom) {
            return -1;
        }
        int row = (int) ((mouseY - listTop) / ROW_HEIGHT);
        return scrollIndex + row;
    }

    private void renderEntryAction(GuiGraphicsExtractor guiGraphics, int index, int rowTop, int listRight) {
        if (entryActionWidth() <= 0) {
            return;
        }
        int actionLeft = listRight - entryActionWidth();
        guiGraphics.fill(actionLeft, rowTop, listRight, rowTop + ROW_HEIGHT, 0xAA7A2E2E);
        guiGraphics.centeredText(
                Minecraft.getInstance().font,
                Component.literal("-"),
                actionLeft + (entryActionWidth() / 2),
                rowTop + 6,
                0xFFFFFFFF
        );
    }

    private void updateScrollBar(int entryCount) {
        maxScrollIndex = Math.max(0, entryCount - visibleRows);
        scrollIndex = Math.min(scrollIndex, maxScrollIndex);
        scrollBar.setRectangle(SCROLLBAR_WIDTH, visibleRows * ROW_HEIGHT,
                getRight() - PANEL_PADDING - SCROLLBAR_WIDTH, listTop());
        scrollBar.setVisible(maxScrollIndex > 0);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        defaultButtonNarrationText(narrationElementOutput);
    }
}
