package top.diaoyugan.enchanted_ui.api.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import top.diaoyugan.enchanted_ui.api.client.gui.theme.UITheme;
import top.diaoyugan.enchanted_ui.api.client.gui.theme.UIThemes;
import top.diaoyugan.enchanted_ui.client.gui.widget.scroll.ScrollBarWidget;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Clipped widget container with independent vertical scrolling. */
public final class UIScrollPane extends AbstractWidget {
    private final List<AbstractWidget> children = new ArrayList<>();
    private final Map<AbstractWidget, Integer> originalY = new IdentityHashMap<>();
    private final ScrollBarWidget scrollBar;
    private AbstractWidget pressedChild;
    private int contentHeight;
    private int scroll;

    public UIScrollPane(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        scrollBar = new ScrollBarWidget(this::getHeight, () -> scroll, this::maxScroll, this::scrollTo, 12);
    }

    public UIScrollPane add(AbstractWidget child) {
        children.add(child);
        originalY.put(child, child.getY());
        contentHeight = Math.max(contentHeight, child.getY() + child.getHeight() - getY());
        applyScroll();
        return this;
    }

    public List<AbstractWidget> children() { return List.copyOf(children); }
    public int scrollOffset() { return scroll; }
    public UIScrollPane scrollTo(int offset) { scroll = clamp(offset); applyScroll(); return this; }
    public UIScrollPane scrollTo(AbstractWidget child) {
        Integer y = originalY.get(child);
        if (y == null) return this;
        if (y < getY() + scroll) scrollTo(y - getY());
        else if (y + child.getHeight() > getY() + scroll + height) scrollTo(y + child.getHeight() - getY() - height);
        return this;
    }

    @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
        g.enableScissor(getX(), getY(), getX() + width, getY() + height);
        for (AbstractWidget child : children) child.extractRenderState(g);
        g.disableScissor();
        updateScrollBarBounds();
        UITheme.Colors colors = UIThemes.current().colors();
        scrollBar.setColors(colors.border(), colors.textMuted(), colors.text());
        scrollBar.extractRenderState(g);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!isActive() || !areCoordinatesInRectangle(event.x(), event.y())) return false;
        if (event.isLeftMouse()) {
            pressedChild = null;
            scrollBar.cancelDrag();
            updateScrollBarBounds();
            if (scrollBar.mouseClicked(event, doubleClick)) return true;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            AbstractWidget child = children.get(i);
            if (child.mouseClicked(event, doubleClick)) {
                if (event.isLeftMouse()) pressedChild = child;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (scrollBar.mouseReleased(event)) return true;
        if (!event.isLeftMouse() || pressedChild == null) return false;
        AbstractWidget child = pressedChild;
        pressedChild = null;
        return child.mouseReleased(event);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!isActive()) {
            scrollBar.cancelDrag();
            return false;
        }
        if (scrollBar.isDragging()) {
            updateScrollBarBounds();
            return scrollBar.mouseDragged(event, dragX, dragY);
        }
        return event.isLeftMouse() && pressedChild != null && pressedChild.mouseDragged(event, dragX, dragY);
    }
    @Override public boolean mouseScrolled(double mouseX,double mouseY,double horizontal,double vertical) {
        if (!isMouseOver(mouseX, mouseY)) return false;
        for (AbstractWidget child : children) if (child.mouseScrolled(mouseX,mouseY,horizontal,vertical)) return true;
        scrollTo(scroll - (int)Math.round(vertical * 24));
        return true;
    }
    @Override public boolean keyPressed(KeyEvent event) {
        for (AbstractWidget child : children) if (child.isFocused() && child.keyPressed(event)) return true;
        return false;
    }
    private void updateScrollBarBounds() {
        int barWidth = Math.min(width, ScrollBarWidget.DEFAULT_WIDTH);
        scrollBar.setRectangle(barWidth, height, getRight() - barWidth, getY());
        scrollBar.setVisible(maxScroll() > 0 && barWidth > 0 && height > 1);
    }

    private int maxScroll() { return Math.max(0, contentHeight - height); }
    private int clamp(int value) { return Math.max(0, Math.min(value, maxScroll())); }
    private void applyScroll() { for (AbstractWidget child : children) child.setY(originalY.get(child) - scroll); }
    @Override protected void updateWidgetNarration(NarrationElementOutput output) {}
}
