package dev.skiddy.gui;

import dev.skiddy.SkiddyClient;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.color.Color;
import dev.skiddy.util.ColorUtil;
import java.util.ArrayList;

public class CategoryPanel extends Panel {
   private final ModuleCategory category;

   public CategoryPanel(int index, ModuleCategory category, ClickGuiScreen screen) {
      super(index, screen);
      this.category = category;
      this.buildContent();
   }

   @Override
   public void init() {
      int offset = GuiScale.LAYOUT[0];
      ArrayList<Module> modules = new ArrayList<>(SkiddyClient.skiddyClient.getModuleManager().getModulesInCategory(this.category));
      if (this.category == ModuleCategory.MISC) {
         modules.addAll(SkiddyClient.skiddyClient.getModuleManager().getModulesInCategory(ModuleCategory.DONUT));
      }

      for (Module element : modules) {
         ModuleWidget widget = new ModuleWidget(this, element, offset);
         widget.setVisible(true);
         this.children.add(widget);
         offset += GuiScale.LAYOUT[0];
      }
   }

   @Override
   public void renderHeader(GuiRenderer renderer, float delta) {
      String icon = this.category.iconName;
      String name = this.category.displayName;
      Color color = ColorUtil.accent(255, this.category.ordinal());
      this.drawHeaderIcon(renderer, icon, name, color);
   }

   @Override
   public Color getAccent(int index) {
      return ColorUtil.accent(255, index);
   }

   @Override
   public int getRowHeight() {
      return GuiScale.LAYOUT[0];
   }

   @Override
   public int getContentOffset() {
      return GuiScale.LAYOUT[0];
   }

   public ModuleCategory getCategory() {
      return this.category;
   }
}
