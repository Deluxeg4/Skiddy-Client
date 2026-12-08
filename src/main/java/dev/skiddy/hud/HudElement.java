package dev.skiddy.hud;

import dev.skiddy.module.impl.HUD;
import net.minecraft.client.gui.DrawContext;

public interface HudElement {
   void render(HUD var1, DrawContext var2, int var3, int var4);
}
