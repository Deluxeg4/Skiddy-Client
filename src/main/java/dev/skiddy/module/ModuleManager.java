package dev.skiddy.module;

import dev.skiddy.SkiddyClient;
import dev.skiddy.event.KeyInputEvent;
import dev.skiddy.event.MouseButtonEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.gui.CustomGuiRenderer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.screen.ChatScreen;

public class ModuleManager {
   private final List<Module> modules = new ArrayList<>();
   private final Map<Class<?>, Module> modulesByClass = new HashMap<>();

   public List<Module> getEnabledModules() {
      List<Module> enabledModules = new ArrayList<>();

      for (Module module : this.modules) {
         if (module.isEnabled()) {
            enabledModules.add(module);
         }
      }

      return enabledModules;
   }

   public List<Module> getModules() {
      return this.modules;
   }

   public List<Module> getModulesInCategory(ModuleCategory category) {
      List<Module> modules = new ArrayList<>();

      for (Module module : this.modules) {
         if (module.getModuleCategory() == category && !module.isHidden()) {
            modules.add(module);
         }
      }

      return modules;
   }

   public Module getModule(Class<?> type) {
      return this.modulesByClass.get(type);
   }

   public void register(Module module) {
      module.init();
      this.modules.add(module);
      this.modulesByClass.put(module.getClass(), module);
   }

   @Subscribe
   public void onKeyInput(KeyInputEvent event) {
      if (SkiddyClient.minecraftClient.player == null || !(SkiddyClient.minecraftClient.currentScreen instanceof ChatScreen)) {
         if (!(SkiddyClient.minecraftClient.currentScreen instanceof SkiddyScreen)) {
            if (!(SkiddyClient.minecraftClient.currentScreen instanceof CustomGuiRenderer)) {
               Consumer<Module> handler = module -> handleKeyBind(event, module);
               this.modules.forEach(handler);
            }
         }
      }
   }

   @Subscribe
   public void onMouseButton(MouseButtonEvent event) {
      if (SkiddyClient.minecraftClient.player == null || !(SkiddyClient.minecraftClient.currentScreen instanceof ChatScreen)) {
         if (!(SkiddyClient.minecraftClient.currentScreen instanceof SkiddyScreen)) {
            if (!(SkiddyClient.minecraftClient.currentScreen instanceof CustomGuiRenderer)) {
               Consumer<Module> handler = module -> handleMouseBind(event, module);
               this.modules.forEach(handler);
            }
         }
      }
   }

   private static void handleMouseBind(MouseButtonEvent event, Module module) {
      int boundButton = module.getKeybind();
      if (boundButton == event.click.button()) {
         boolean holdMode = module.isHoldMode();
         if (!holdMode) {
            if (event.action == 1) {
               module.toggle();
            }
         } else if (event.action == 1) {
            module.setEnabled(true);
         } else if (event.action == 0) {
            module.setEnabled(false);
         }
      }
   }

   private static void handleKeyBind(KeyInputEvent event, Module module) {
      int boundKey = module.getKeybind();
      if (boundKey == event.input.key()) {
         boolean holdMode = module.isHoldMode();
         if (holdMode) {
            if (event.action == 1) {
               module.setEnabled(true);
            } else if (event.action == 0) {
               module.setEnabled(false);
            }
         } else if (event.action == 1) {
            module.toggle();
         }
      }
   }
}
