package dev.skiddy.hud.element;

import dev.skiddy.render.text.TextRenderer;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Identifier;

public class EffectEntry {
   public final StatusEffectInstance effect;
   public final String name;
   public final Identifier icon;
   public final float nameWidth;
   private int lastSeconds = Integer.MIN_VALUE;
   public String durationText = "";
   public float durationWidth;

   public EffectEntry(StatusEffectInstance effect, String name, Identifier icon) {
      this.effect = effect;
      this.name = name;
      this.icon = icon;
      this.nameWidth = (float)TextRenderer.get().getWidth(name);
      this.update();
   }

   public void update() {
      int seconds = this.effect.isInfinite() ? -1 : this.effect.getDuration() / 20;
      if (seconds != this.lastSeconds) {
         this.lastSeconds = seconds;
         this.durationText = PotionsElement.effectName(this.effect);
         this.durationWidth = (float)TextRenderer.get().getWidth(this.durationText);
      }
   }
}
