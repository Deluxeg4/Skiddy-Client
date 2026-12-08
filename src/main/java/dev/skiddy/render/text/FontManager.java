package dev.skiddy.render.text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.MinecraftClient;

public class FontManager {
   public static final String[] builtinNames = new String[]{"font", "inter", "opensans", "ubuntu", "lato"};
   public static final List<FontFamily> families = new ArrayList<>();
   private static final Map<String, FontSource> sources = new HashMap<>();
   public static String defaultFamily;
   public static FontSource defaultSource;
   public static CustomFontTextRenderer customFontTextRenderer;
   private static boolean loaded;
   private static String name;
   private static long generation;

   private FontManager() {
   }

   public static void init() {
      if (!loaded) {
         loaded = true;
         reload();
      }
   }

   public static void reload() {
      families.clear();
      sources.clear();

      for (String name : builtinNames) {
         FontInfo info = Fonts.readBuiltin(name);
         if (info != null) {
            sources.put(name, new BuiltinFontSource(info, name));
            Fonts.addBuiltin(families, name);
         }
      }

      defaultSource = sources.get("font");
      defaultFamily = defaultSource == null ? "" : defaultSource.info.getFamily();
      if (FontManager.name != null) {
         load(sources.get(FontManager.name));
      }
   }

   public static void setFont(String name) {
      if (!Objects.equals(FontManager.name, name)) {
         FontManager.name = name;
         generation++;
         if (loaded) {
            if (name == null) {
               if (customFontTextRenderer != null) {
                  MinecraftClient client = MinecraftClient.getInstance();
                  client.execute(customFontTextRenderer::close);
               }

               customFontTextRenderer = null;
            } else {
               load(sources.get(name));
            }
         }
      }
   }

   public static long getGeneration() {
      return generation;
   }

   public static boolean isDefault(TextRenderer renderer) {
      if (renderer instanceof VanillaTextRenderer) {
         return true;
      }

      FontSource source = sources.get("font");
      return source != null && renderer instanceof CustomFontTextRenderer && source.equals(((CustomFontTextRenderer)renderer).fontSource);
   }

   public static TextRenderer getRenderer() {
      return customFontTextRenderer == null ? VanillaTextRenderer.INSTANCE : customFontTextRenderer;
   }

   public static void load(FontSource source) {
      if (source != null) {
         if (customFontTextRenderer == null || !customFontTextRenderer.fontSource.equals(source)) {
            try {
               CustomFontTextRenderer renderer = new CustomFontTextRenderer(source);
               CustomFontTextRenderer previous = customFontTextRenderer;
               customFontTextRenderer = renderer;
               generation++;
               MinecraftClient client = MinecraftClient.getInstance();
               client.execute(() -> upload(renderer));
               if (previous != null) {
                  client.execute(previous::close);
               }
            } catch (RuntimeException e) {
               System.err.println("[Skiddy] Unable to load bundled font; retaining current renderer: " + e.getMessage());
            }
         }
      }
   }

   public static FontFamily family(String name) {
      for (FontFamily family : families) {
         if (family.getName().equalsIgnoreCase(name)) {
            return family;
         }
      }

      return null;
   }

   public static void unload() {
      if (customFontTextRenderer != null) {
         customFontTextRenderer.close();
      }

      customFontTextRenderer = null;
   }

   private static void upload(CustomFontTextRenderer renderer) {
      if (customFontTextRenderer == renderer) {
         renderer.preload();
      }
   }
}
