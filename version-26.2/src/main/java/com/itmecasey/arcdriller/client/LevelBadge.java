package com.itmecasey.arcdriller.client;

import com.itmecasey.barelycore.api.client.Canvas;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A chip's level, white on a dark box in the icon's corner; the plain stack count is lost against the pins. */
final class LevelBadge {
    private LevelBadge() {
    }

    static void draw(Canvas canvas, int x, int y, int level) {
        Component text = Component.literal(Integer.toString(level));
        int left = x + 17 - Minecraft.getInstance().font.width(text) - 2;
        canvas.nextLayer();
        canvas.fill(left, y + 8, x + 18, y + 18, 0xFF15171E);
        canvas.text(text, left + 2, y + 9, 0xFFFFFFFF);
    }
}
