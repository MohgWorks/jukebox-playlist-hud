package dev.mohgworks.jukeboxhud.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Draws the now playing / up next panel. */
public final class HudRenderer {
    private static final int PAD = 4;
    private static final int ICON = 16;
    private static final int LINE = 10;
    private static final int MAX_TEXT = 170;

    private static final int BG = 0xA0101018;
    private static final int ACCENT = 0xFFE8A33D;
    private static final int BAR_BG = 0xFF3A3A44;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int LABEL = 0xFFA8A8B8;
    private static final int DIM = 0xFF7A7A88;

    private HudRenderer() {
    }

    public static void extract(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!HudConfig.enabled || mc.player == null || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        NowPlaying now = ClientState.current();
        if (now == null) {
            return;
        }
        try {
            draw(g, mc, mc.font, now);
        } catch (RuntimeException e) {
            // Never take the whole HUD down because of us.
        }
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Font font, NowPlaying now) {
        Component title = fit(font, now.title(), MAX_TEXT);
        Component label = Component.translatable("jukeboxhud.hud.now_playing");
        String time = now.lengthTicks() > 0
                ? clock(now.elapsedTicks()) + " / " + clock(now.lengthTicks())
                : clock(now.elapsedTicks());

        List<Component> nextLines = new ArrayList<>();
        int shown = Math.min(HudConfig.upNextLines, now.upcoming().size());
        for (int i = 0; i < shown; i++) {
            MutableComponent line = Component.literal((i + 1) + ". ").append(now.upcoming().get(i).title());
            nextLines.add(fit(font, line, MAX_TEXT));
        }
        int more = now.totalUpcoming() - shown;
        if (shown > 0 && more > 0) {
            nextLines.add(Component.translatable("jukeboxhud.hud.more", more));
        }
        if (now.playlist() && now.totalUpcoming() == 0 && HudConfig.upNextLines > 0) {
            nextLines.add(Component.translatable("jukeboxhud.hud.repeat"));
        }

        Component hint = null;
        if (HudConfig.showKeyHints && now.controllable() && (!Keys.SKIP.isUnbound() || !Keys.SHUFFLE.isUnbound())) {
            List<Component> parts = new ArrayList<>();
            if (!Keys.SKIP.isUnbound()) {
                parts.add(Component.translatable("jukeboxhud.hud.hint_skip", Keys.SKIP.getTranslatedKeyMessage().copy().withColor(ACCENT & 0xFFFFFF)));
            }
            if (!Keys.SHUFFLE.isUnbound()) {
                parts.add(Component.translatable("jukeboxhud.hud.hint_shuffle", Keys.SHUFFLE.getTranslatedKeyMessage().copy().withColor(ACCENT & 0xFFFFFF)));
            }
            MutableComponent joined = Component.empty();
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) {
                    joined.append("   ");
                }
                joined.append(parts.get(i));
            }
            hint = joined;
        }

        // Measure.
        int textX = ICON + PAD;
        int headerW = font.width(label) + 8 + font.width(time);
        int contentW = Math.max(textX + Math.max(headerW, font.width(title)), 120);
        Component upNext = Component.translatable("jukeboxhud.hud.up_next");
        if (!nextLines.isEmpty()) {
            contentW = Math.max(contentW, font.width(upNext));
            for (Component c : nextLines) {
                contentW = Math.max(contentW, 4 + font.width(c));
            }
        }
        if (hint != null) {
            contentW = Math.max(contentW, font.width(hint));
        }
        int height = PAD + Math.max(ICON, 2 * LINE) + 2 + 3 + PAD;
        if (!nextLines.isEmpty()) {
            height += 2 + LINE * (1 + nextLines.size());
        }
        if (hint != null) {
            height += 2 + LINE;
        }
        int width = contentW + 2 * PAD;

        int sw = g.guiWidth();
        int sh = g.guiHeight();
        int x = switch (HudConfig.corner) {
            case TOP_LEFT, BOTTOM_LEFT -> HudConfig.offsetX;
            case TOP_RIGHT, BOTTOM_RIGHT -> sw - width - HudConfig.offsetX;
        };
        int y = switch (HudConfig.corner) {
            case TOP_LEFT, TOP_RIGHT -> HudConfig.offsetY;
            case BOTTOM_LEFT, BOTTOM_RIGHT -> sh - height - HudConfig.offsetY;
        };

        // Panel.
        g.fill(x, y, x + width, y + height, BG);
        g.fill(x, y, x + 1, y + height, ACCENT);

        int cx = x + PAD;
        int cy = y + PAD;
        g.item(now.icon(), cx, cy + (2 * LINE - ICON) / 2);
        g.text(font, label, cx + textX, cy, LABEL, true);
        g.text(font, time, x + width - PAD - font.width(time), cy, LABEL, true);
        g.text(font, title, cx + textX, cy + LINE, WHITE, true);
        cy += Math.max(ICON, 2 * LINE) + 2;

        // Progress bar.
        int barW = contentW;
        g.fill(cx, cy, cx + barW, cy + 2, BAR_BG);
        if (now.lengthTicks() > 0) {
            int filled = (int) Math.min(barW, barW * now.elapsedTicks() / now.lengthTicks());
            g.fill(cx, cy, cx + filled, cy + 2, ACCENT);
        }
        cy += 3;

        if (!nextLines.isEmpty()) {
            cy += 2;
            g.text(font, upNext, cx, cy, LABEL, true);
            cy += LINE;
            for (Component c : nextLines) {
                g.text(font, c, cx + 4, cy, WHITE, true);
                cy += LINE;
            }
        }
        if (hint != null) {
            cy += 2;
            g.text(font, hint, cx, cy, DIM, true);
        }
    }

    static String clock(long ticks) {
        long seconds = Math.max(0, ticks / 20);
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60);
    }

    private static Component fit(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String cut = font.plainSubstrByWidth(text.getString(), maxWidth - font.width("..."));
        return Component.literal(cut + "...").withStyle(text.getStyle());
    }
}
