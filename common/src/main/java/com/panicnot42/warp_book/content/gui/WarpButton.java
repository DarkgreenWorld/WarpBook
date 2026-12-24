/**
 * @author Panicnot42, FerreusVeritas, MelonVRneu, ArcAnc, DarkgreenWorld
 * Copyright (c) 2014-2026
 * <p>
 * This code is licensed under "GPL-v3.0-only"
 * Details can be found in the license file in the root folder of this project
 */
package com.panicnot42.warp_book.content.gui;

import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class WarpButton extends Button
{
    private final int index;

    public WarpButton(int index, int x, int y, int widthIn, int heightIn, Button.OnPress onPress)
    {
        super(x, y, widthIn, heightIn, Component.empty(), onPress, Button.DEFAULT_NARRATION);
        this.index = index;
    }

    public int getIndex() {
        return index;
    }

    /**
     * Draws this button to the screen.
     */
    @Override
    protected void extractContents(@NotNull GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick)
    {
        if (this.visible)
        {
            this.isHovered = mouseX >= this.getX() && mouseY >= this.getY() && mouseX < this.getX() + this.width && mouseY < this.getY() + this.height;

            int textColor = 0xFF646451;

            if (!this.active)
                textColor = 0xFF58584D;
            else if (this.isHovered)
                textColor = 0xFF79793C;

            if(this.getMessage().getString().equals("...") )
                textColor = 0xFF4E4E0E;

            Font font = Minecraft.getInstance().font;
            Component message = this.getMessage();
            int textWidth = font.width(message);
            int textY = this.getY() + (this.height - font.lineHeight) / 2 + 1;
            int minX = this.getX() + 2;
            int maxX = this.getX() + this.width - 2;
            int availWidth = maxX - minX;
            if (textWidth > availWidth)
            {
                int overflow = textWidth - availWidth;
                double time = Util.getMillis() / 1000.0;
                double duration = Math.max(overflow * 0.5, 3.0);
                double phase = Math.sin((Math.PI / 2) * Math.cos((Math.PI * 2) * time / duration)) / 2.0 + 0.5;
                double offset = Mth.lerp(phase, 0.0, overflow);
                guiGraphics.enableScissor(minX, this.getY(), maxX, this.getY() + this.height);
                guiGraphics.text(font, message, minX - (int) offset, textY, textColor, false);
                guiGraphics.disableScissor();
            }
            else
            {
                guiGraphics.text(font, message, this.getX() + (this.width - textWidth) / 2, textY, textColor, false);
            }
        }
    }
}