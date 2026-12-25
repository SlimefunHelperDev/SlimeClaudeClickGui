package me.matl114.slimecustomclickgui.gui;

import me.matl114.gui.basic.TextAlign;
import me.matl114.renderer.text.TextDrawer;
import me.matl114.versioned.api.VDrawContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;

/** Colour arithmetic and the drawing primitives of this GUI. Coordinates are GUI pixels, edges are exclusive. */
final class Shapes {
    static final int TOP_LEFT = 1;
    static final int TOP_RIGHT = 2;
    static final int BOTTOM_LEFT = 4;
    static final int BOTTOM_RIGHT = 8;
    static final int ALL = 15;

    private Shapes() {}

    // ---- colour ---------------------------------------------------------------------------------------------

    static int withAlpha(int color, int alpha) {
        return Math.max(0, Math.min(255, alpha)) << 24 | color & 0xFFFFFF;
    }

    static int fade(int color, float factor) {
        return withAlpha(color, Math.round((color >>> 24) * factor));
    }

    static int mix(int from, int to, float amount) {
        float t = Math.max(0.0f, Math.min(1.0f, amount));
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 0xFF;
            int b = to >>> shift & 0xFF;
            result |= Math.round(a + (b - a) * t) << shift;
        }
        return result;
    }

    // ---- shapes ---------------------------------------------------------------------------------------------

    /** Framebuffer pixels per GUI pixel; corners are stepped in framebuffer pixels to look smooth. */
    private static int pixelScale() {
        var window = MinecraftClient.getInstance().getWindow();
        int scaled = window.getScaledWidth();
        return scaled <= 0 ? 1 : Math.max(1, Math.round((float) window.getFramebufferWidth() / scaled));
    }

    static void round(VDrawContext context, int x1, int y1, int x2, int y2, float radius, int color) {
        round(context, x1, y1, x2, y2, radius, color, ALL);
    }

    /** A filled rectangle whose corners given in {@code corners} are rounded. */
    static void round(VDrawContext context, int x1, int y1, int x2, int y2, float radius, int color, int corners) {
        if (x2 <= x1 || y2 <= y1 || color >>> 24 == 0) return;
        if (radius <= 0.0f || corners == 0) {
            context.fill(x1, y1, x2, y2, color);
            return;
        }
        int k = pixelScale();
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(1.0f / k, 1.0f / k);
        roundPixels(context, x1 * k, y1 * k, x2 * k, y2 * k, radius * k, color, corners);
        context.getMatrices().popMatrix();
    }

    /** An opaque rounded box with a hairline border. */
    static void box(VDrawContext context, int x1, int y1, int x2, int y2, float radius, int fill, int border) {
        if (x2 <= x1 || y2 <= y1) return;
        int k = pixelScale();
        int line = Math.max(1, k / 2);
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(1.0f / k, 1.0f / k);
        roundPixels(context, x1 * k, y1 * k, x2 * k, y2 * k, radius * k, border, ALL);
        // The same radius inside makes the border 1.4 times as wide on the diagonal. With concentric corners its arc is
        // spread over two half covered pixels and looks fainter than the straight sides, as if the corner were missing.
        roundPixels(context, x1 * k + line, y1 * k + line, x2 * k - line, y2 * k - line, radius * k, fill, ALL);
        context.getMatrices().popMatrix();
    }

    /** A soft drop shadow around a rounded box; draw it before the box. */
    static void shadow(VDrawContext context, int x1, int y1, int x2, int y2, float radius) {
        for (int spread = 5; spread >= 1; spread--) {
            round(context, x1 - spread, y1 - spread + 1, x2 + spread, y2 + spread + 1, radius + spread, 0x14000000);
        }
    }

    private static void roundPixels(
            VDrawContext context, int x1, int y1, int x2, int y2, float radius, int color, int corners) {
        if (x2 <= x1 || y2 <= y1 || color >>> 24 == 0) return;
        int r = Math.min(Math.round(radius), Math.min(x2 - x1, y2 - y1) / 2);
        if (r <= 0) {
            context.fill(x1, y1, x2, y2, color);
            return;
        }
        boolean topLeft = (corners & TOP_LEFT) != 0;
        boolean topRight = (corners & TOP_RIGHT) != 0;
        boolean bottomLeft = (corners & BOTTOM_LEFT) != 0;
        boolean bottomRight = (corners & BOTTOM_RIGHT) != 0;
        // No two parts overlap, so translucent colours stay even.
        fillPixels(context, topLeft ? x1 + r : x1, y1, topRight ? x2 - r : x2, y1 + r, color);
        fillPixels(context, x1, y1 + r, x2, y2 - r, color);
        fillPixels(context, bottomLeft ? x1 + r : x1, y2 - r, bottomRight ? x2 - r : x2, y2, color);
        context.setShaderColor(color);
        if (topLeft) corner(context, x1, y1, r, false, false);
        if (topRight) corner(context, x2 - r, y1, r, true, false);
        if (bottomLeft) corner(context, x1, y2 - r, r, false, true);
        if (bottomRight) corner(context, x2 - r, y2 - r, r, true, true);
        context.setShaderColor(0xFFFFFFFF);
    }

    private static void fillPixels(VDrawContext context, int x1, int y1, int x2, int y2, int color) {
        if (x2 > x1 && y2 > y1) context.fill(x1, y1, x2, y2, color);
    }

    // ---- prepared corners -----------------------------------------------------------------------------------

    /**
     * Anti-aliased top left quarter circles, one for every radius in framebuffer pixels, so that a corner is drawn
     * pixel by pixel and never scaled. Made by tools/make_corners.py, which packs them the way CORNER_X/Y do.
     */
    private static final Identifier CORNERS = Identifier.of("slime-custom-clickgui", "textures/gui/corners.png");
    private static final int CORNERS_SIZE = 512;
    private static final int MAX_CORNER = 64;
    private static final int[] CORNER_X = new int[MAX_CORNER + 1];
    private static final int[] CORNER_Y = new int[MAX_CORNER + 1];

    static {
        int x = 0;
        int y = 0;
        for (int r = 1; r <= MAX_CORNER; r++) {
            if (x + r > CORNERS_SIZE) {
                x = 0;
                y += r;
            }
            CORNER_X[r] = x;
            CORNER_Y[r] = y;
            x += r + 1;
        }
    }

    private static void corner(VDrawContext context, int x, int y, int r, boolean right, boolean bottom) {
        int prepared = Math.min(r, MAX_CORNER);
        float u1 = CORNER_X[prepared] / (float) CORNERS_SIZE;
        float u2 = (CORNER_X[prepared] + prepared) / (float) CORNERS_SIZE;
        float v1 = CORNER_Y[prepared] / (float) CORNERS_SIZE;
        float v2 = (CORNER_Y[prepared] + prepared) / (float) CORNERS_SIZE;
        context.drawTexturedQuad(CORNERS, x, x + r, y, y + r, 0,
                right ? u2 : u1, right ? u1 : u2, bottom ? v2 : v1, bottom ? v1 : v2);
    }

    // ---- controls -------------------------------------------------------------------------------------------

    static final int SWITCH_WIDTH = 18;
    static final int SWITCH_HEIGHT = 10;

    /** An on/off switch; {@code on} runs from 0 (off) to 1 (on). */
    static void toggle(VDrawContext context, int x, int y, float on, Palette p) {
        float radius = p.radius() == 0 ? 0 : SWITCH_HEIGHT / 2.0f;
        round(context, x, y, x + SWITCH_WIDTH, y + SWITCH_HEIGHT, radius, mix(p.border(), p.accent(), on));
        int k = pixelScale();
        int size = (SWITCH_HEIGHT - 4) * k;
        int left = Math.round((x + 2 + (SWITCH_WIDTH - SWITCH_HEIGHT) * on) * k);
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(1.0f / k, 1.0f / k);
        roundPixels(context, left, (y + 2) * k, left + size, (y + 2) * k + size,
                p.radius() == 0 ? 0 : size / 2.0f, mix(p.muted(), p.onAccent(), on), ALL);
        context.getMatrices().popMatrix();
    }

    /** A small triangle, pointing down when open and right when closed, centred on the given point. */
    static void chevron(VDrawContext context, int centerX, int centerY, boolean open, int color) {
        for (int i = 0; i < 3; i++) {
            if (open) context.fill(centerX - 2 + i, centerY - 1 + i, centerX + 3 - i, centerY + i, color);
            else context.fill(centerX - 1 + i, centerY - 2 + i, centerX + i, centerY + 3 - i, color);
        }
    }

    /** A 5x5 diagonal cross. */
    static void cross(VDrawContext context, int x, int y, int color) {
        for (int i = 0; i < 5; i++) {
            context.fill(x + i, y + i, x + i + 1, y + i + 1, color);
            if (i != 2) context.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, color);
        }
    }

    private static final String[] STAR = {"...#...", "..###..", "#######", ".#####.", "..###..", ".#####.", "##...##"};

    /** A 7x7 star, drawn by hand so that it does not depend on the font. */
    static void star(VDrawContext context, int x, int y, int color) {
        for (int row = 0; row < STAR.length; row++) {
            String line = STAR[row];
            for (int from = line.indexOf('#'); from >= 0; ) {
                int to = from;
                while (to < line.length() && line.charAt(to) == '#') to++;
                context.fill(x + from, y + row, x + to, y + row + 1, color);
                from = line.indexOf('#', to);
            }
        }
    }

    /** The slime next to the window title. */
    static void slime(VDrawContext context, int x, int y, Palette p) {
        round(context, x, y, x + 10, y + 10, Math.min(2, p.radius()), p.accent());
        context.fill(x + 2, y + 3, x + 4, y + 5, p.onAccent());
        context.fill(x + 6, y + 3, x + 8, y + 5, p.onAccent());
        context.fill(x + 5, y + 7, x + 6, y + 8, p.onAccent());
    }

    // ---- text -----------------------------------------------------------------------------------------------

    static int textWidth(VDrawContext context, Text text) {
        return context.getTextDrawer().getWidth(text.asOrderedText());
    }

    static void text(VDrawContext context, Text text, int x1, int y1, int x2, int y2, int color) {
        text(context, text, x1, y1, x2, y2, color, TextAlign.LEFT);
    }

    /** Text vertically centred in the box, cut off with ".." when it is too wide. */
    static void text(
            VDrawContext context, Text text, int x1, int y1, int x2, int y2, int color, TextAlign align) {
        if (text == null || x2 <= x1) return;
        TextDrawer drawer = context.getTextDrawer();
        OrderedText ordered = text.asOrderedText();
        int width = drawer.getWidth(ordered);
        int available = x2 - x1;
        if (width > available) {
            StringVisitable cut = drawer.trimToWidth(text, Math.max(0, available - drawer.getWidth("..")));
            ordered = Language.getInstance().reorder(StringVisitable.concat(cut, StringVisitable.plain("..")));
            width = drawer.getWidth(ordered);
            align = TextAlign.LEFT;
        }
        int x = switch (align) {
            case RIGHT -> x2 - width;
            case MIDDLE -> (x1 + x2 - width) / 2;
            default -> x1;
        };
        context.drawText(drawer, ordered, x, Math.round((y1 + y2 - drawer.getTextHeight()) / 2.0f + 0.5f), color, false);
    }
}
