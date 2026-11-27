package top.diaoyugan.enchanted_ui.client.gui.widget.scroll;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public class ScrollBarWidget extends AbstractWidget {
    public static final int DEFAULT_WIDTH = 6;

    private final IntSupplier viewportSize;
    private final IntSupplier scrollSupplier;
    private final IntSupplier maxScrollSupplier;
    private final IntConsumer scrollConsumer;
    private final int minimumContentSize;
    private final int minimumThumbHeight;
    private int trackColor = 0x66333333;
    private int thumbColor = 0xFF888888;
    private int highlightedThumbColor = 0xFFAAAAAA;
    private boolean dragging;
    private double dragOffset;

    public ScrollBarWidget(
            int x,
            int y,
            int width,
            int height,
            int viewportHeight,
            int contentHeight,
            IntSupplier scrollSupplier,
            IntSupplier maxScrollSupplier,
            IntConsumer scrollConsumer
    ) {
        this(() -> viewportHeight, scrollSupplier, maxScrollSupplier, scrollConsumer, contentHeight, 24);
        setRectangle(width, height, x, y);
    }

    public ScrollBarWidget(
            IntSupplier viewportSize,
            IntSupplier scrollSupplier,
            IntSupplier maxScrollSupplier,
            IntConsumer scrollConsumer,
            int minimumThumbHeight
    ) {
        this(viewportSize, scrollSupplier, maxScrollSupplier, scrollConsumer, 0, minimumThumbHeight);
    }

    private ScrollBarWidget(
            IntSupplier viewportSize,
            IntSupplier scrollSupplier,
            IntSupplier maxScrollSupplier,
            IntConsumer scrollConsumer,
            int minimumContentSize,
            int minimumThumbHeight
    ) {
        super(0, 0, 0, 0, Component.empty());
        this.viewportSize = viewportSize;
        this.scrollSupplier = scrollSupplier;
        this.maxScrollSupplier = maxScrollSupplier;
        this.scrollConsumer = scrollConsumer;
        this.minimumContentSize = minimumContentSize;
        this.minimumThumbHeight = Math.max(1, minimumThumbHeight);
    }

    public void setColors(int trackColor, int thumbColor, int highlightedThumbColor) {
        this.trackColor = trackColor;
        this.thumbColor = thumbColor;
        this.highlightedThumbColor = highlightedThumbColor;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        int maxScroll = maxScrollSupplier.getAsInt();
        if (maxScroll <= 0 || getHeight() <= 1 || getWidth() <= 0) {
            return;
        }
        int x = getX();
        int y = getY();
        int width = getWidth();
        int height = getHeight();
        int thumbHeight = getThumbHeight(maxScroll);
        int thumbY = getThumbY(thumbHeight, maxScroll);

        if (trackColor != 0) {
            guiGraphics.fill(x, y, x + width, y + height, trackColor);
        }
        guiGraphics.fill(x, thumbY, x + width, thumbY + thumbHeight,
                dragging || isHighlighted() ? highlightedThumbColor : thumbColor);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isActive() && getHeight() > 1 && areCoordinatesInRectangle(mouseX, mouseY)
                && maxScrollSupplier.getAsInt() > 0;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!event.isLeftMouse() || !isMouseOver(event.x(), event.y())) {
            return false;
        }
        onClick(event, doubleClick);
        return true;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        int maxScroll = maxScrollSupplier.getAsInt();
        int thumbHeight = getThumbHeight(maxScroll);
        int thumbY = getThumbY(thumbHeight, maxScroll);
        double mouseY = event.y();
        dragging = true;
        if (mouseY >= thumbY && mouseY < thumbY + thumbHeight) {
            dragOffset = mouseY - thumbY;
        } else {
            dragOffset = thumbHeight / 2.0;
            updateScrollFromMouse(mouseY);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!dragging || !event.isLeftMouse()) {
            return false;
        }
        if (!isActive() || getHeight() <= 1 || maxScrollSupplier.getAsInt() <= 0) {
            cancelDrag();
            return false;
        }
        onDrag(event, dragX, dragY);
        return true;
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        updateScrollFromMouse(event.y());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (!dragging || !event.isLeftMouse()) {
            return false;
        }
        cancelDrag();
        return true;
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (!visible) {
            cancelDrag();
        }
    }

    public boolean isDragging() {
        return dragging;
    }

    public void cancelDrag() {
        dragging = false;
    }

    private void updateScrollFromMouse(double mouseY) {
        int maxScroll = maxScrollSupplier.getAsInt();
        int travel = getHeight() - getThumbHeight(maxScroll);
        double relative = (mouseY - getY() - dragOffset) / travel;
        scrollConsumer.accept((int) Math.round(clamp(relative, 0.0, 1.0) * maxScroll));
    }

    private int getThumbHeight(int maxScroll) {
        int viewport = viewportSize.getAsInt();
        double content = Math.max(minimumContentSize, (double) viewport + maxScroll);
        int computedHeight = (int) Math.round(viewport / content * getHeight());
        return Math.min(getHeight() - 1, Math.max(minimumThumbHeight, computedHeight));
    }

    private int getThumbY(int thumbHeight, int maxScroll) {
        double ratio = clamp(scrollSupplier.getAsInt() / (double) maxScroll, 0.0, 1.0);
        return getY() + (int) Math.round((getHeight() - thumbHeight) * ratio);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
    }
}
