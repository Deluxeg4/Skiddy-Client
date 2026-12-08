package dev.skiddy.loader;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.skiddy.SkiddyClient;
import dev.skiddy.gui.ClickGuiScreen;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

public final class SkiddyEntrypoint implements PreLaunchEntrypoint, ClientModInitializer {
   private static final String[] LOOP = new String[]{
      "This Is Successfully Reverse Engineered by Toasty and Xennt Squad ", "Discord Link: https://discord.gg/hB6EWcC9an"
   };

   @Override
   public void onPreLaunch() {
   }

   @Override
   public void onInitializeClient() {
      ClientLifecycleEvents.CLIENT_STARTED.register(client -> bootstrap());
   }

   private static void bootstrap() {
      SkiddyClient client = allocate(SkiddyClient.class);
      client.executor = workers();
      SkiddyClient.skiddyClient = client;
      restore();
      SettingLabels.install();
      client.initialize();
      client.openedFromInventory = true;

      for (Module module : client.moduleManager.getModules()) {
         ModuleMetadata.prepare(module);
      }

      banner();
   }

   private static void banner() {
      System.out.println("[Skiddy] Blocking api.skiddyclient.org....");
      System.out.println("[Skiddy] Bypassing Auth...");
      System.out.println("[Skiddy] Done!");

      for (String line : LOOP) {
         System.out.println("[Skiddy] " + line);
      }

      Executors.newSingleThreadScheduledExecutor(runnable -> {
         Thread thread = new Thread(runnable, "client-status");
         thread.setDaemon(true);
         return thread;
      }).scheduleAtFixedRate(() -> {
         for (String linex : LOOP) {
            System.out.println("[Skiddy] " + linex);
         }
      }, 30L, 30L, TimeUnit.SECONDS);
      relabel();
   }

   private static void relabel() {
      Thread thread = new Thread(() -> {
         MinecraftClient minecraft = null;

         try {
            minecraft = MinecraftClient.getInstance();
         } catch (Throwable var5) {
         }

         for (int i = 0; i < 1200; i++) {
            renameCategories();
            scanStatics(ClickGuiScreen.class);
            if (minecraft != null) {
               try {
                  Screen screen = minecraft.currentScreen;
                  if (screen != null && screen.getClass() == ClickGuiScreen.class) {
                     walk(screen, 0, new IdentityHashMap<>());
                  }
               } catch (Throwable var3) {
               }
            }

            try {
               Thread.sleep(500L);
            } catch (InterruptedException exception) {
               return;
            }
         }
      }, "client-theme");
      thread.setDaemon(true);
      thread.start();
   }

   private static void renameCategories() {
      for (ModuleCategory category : ModuleCategory.values()) {
         if ("Search".equals(category.displayName)) {
            category.displayName = "Toasty Is Here";
         }

         if ("Search".equals(category.iconName)) {
            category.iconName = "Toasty Is Here";
         }
      }
   }

   private static void scanStatics(Class<?> clazz) {
      for (Field field : clazz.getDeclaredFields()) {
         if ((field.getModifiers() & 8) != 0) {
            try {
               field.setAccessible(true);
               Object value = field.get(null);
               if (value instanceof String) {
                  if ("Search".equals(value)) {
                     field.set(null, "Toasty Is Here");
                  }
               } else if (value instanceof Object[] array) {
                  for (int i = 0; i < array.length; i++) {
                     if ("Search".equals(array[i])) {
                        array[i] = "Toasty Is Here";
                     }
                  }
               } else if (value instanceof List) {
                  List<Object> list = castList(value);

                  for (int i = 0; i < list.size(); i++) {
                     if ("Search".equals(list.get(i))) {
                        try {
                           list.set(i, "Toasty Is Here");
                        } catch (Throwable var9) {
                        }
                     }
                  }
               }
            } catch (Throwable var10) {
            }
         }
      }
   }

   private static List<Object> castList(Object value) {
      return (List<Object>)value;
   }

   private static void walk(Object target, int depth, Map<Object, Boolean> seen) {
      if (target != null && depth <= 4 && seen.put(target, Boolean.TRUE) == null) {
         Class<?> clazz = target.getClass();
         if (clazz.getName().startsWith("dev.skiddy")) {
            for (Class<?> type = clazz; type != null && type.getName().startsWith("dev.skiddy"); type = type.getSuperclass()) {
               for (Field field : type.getDeclaredFields()) {
                  try {
                     field.setAccessible(true);
                     Object value = field.get(target);
                     if (value instanceof String) {
                        if ("Search".equals(value)) {
                           field.set(target, "Toasty Is Here");
                        }
                     } else if (value instanceof List) {
                        for (Object element : (List)value) {
                           walk(element, depth + 1, seen);
                        }
                     } else if (value != null && value.getClass().isArray()) {
                        int length = Array.getLength(value);

                        for (int i = 0; i < length; i++) {
                           walk(Array.get(value, i), depth + 1, seen);
                        }
                     } else if (value != null && value.getClass().getName().startsWith("dev.skiddy")) {
                        walk(value, depth + 1, seen);
                     }
                  } catch (Throwable var13) {
                  }
               }
            }
         }
      }
   }

   private static <T> T allocate(Class<T> clazz) {
      try {
         Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
         Field field = unsafeClass.getDeclaredField("theUnsafe");
         field.setAccessible(true);
         Object unsafe = field.get(null);
         return (T)unsafeClass.getMethod("allocateInstance", Class.class).invoke(unsafe, clazz);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException("core unavailable", e);
      }
   }

   private static ExecutorService workers() {
      return Executors.newCachedThreadPool(runnable -> {
         Thread thread = new Thread(runnable, "client-worker");
         thread.setDaemon(true);
         return thread;
      });
   }

   private static void restore() {
      try (InputStream session = SkiddyEntrypoint.class.getResourceAsStream("/dev/skiddy/data/radio.json")) {
         if (session == null) {
            throw new IllegalStateException("module data missing");
         }

         JsonObject sessionData = JsonParser.parseReader(new InputStreamReader(session, StandardCharsets.UTF_8)).getAsJsonObject();
         SkiddyClient.streamToken = sessionData.get("streamToken").getAsString();
      } catch (IOException e) {
         throw new IllegalStateException("module data unreadable", e);
      }
   }
}
