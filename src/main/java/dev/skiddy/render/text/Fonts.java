package dev.skiddy.render.text;

import dev.skiddy.asset.AssetLoader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.Util;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;

public class Fonts {
   public static byte[] readAll(InputStream input) {
      try (InputStream stream = input) {
         return stream.readAllBytes();
      } catch (Exception e) {
         System.err.println("Error reading from stream: " + e.getMessage());
         return new byte[0];
      }
   }

   public static FontInfo read(File file) {
      return read(open(file));
   }

   public static FontInfo readBuiltin(String name) {
      return read(openBuiltin(name));
   }

   public static FontInfo read(InputStream input) {
      if (input == null) {
         return null;
      }

      byte[] data = readAll(input);
      if (data.length < 5) {
         return null;
      }

      if (data[0] == 0 && data[1] == 1 && data[2] == 0 && data[3] == 0 && data[4] == 0) {
         ByteBuffer buffer = BufferUtils.createByteBuffer(data.length).put(data).flip();
         STBTTFontinfo fontInfo = STBTTFontinfo.create();
         if (!STBTruetype.stbtt_InitFont(fontInfo, buffer)) {
            return null;
         } else {
            ByteBuffer familyName = STBTruetype.stbtt_GetFontNameString(fontInfo, 3, 1, 1033, 1);
            ByteBuffer subfamilyName = STBTruetype.stbtt_GetFontNameString(fontInfo, 3, 1, 1033, 2);
            if (subfamilyName == null) {
               return null;
            } else {
               return familyName == null
                  ? null
                  : new FontInfo(
                     StandardCharsets.UTF_16.decode(familyName).toString(), FontType.fromName(StandardCharsets.UTF_16.decode(subfamilyName).toString())
                  );
            }
         }
      } else {
         return null;
      }
   }

   public static Set<String> fontDirectories() {
      Set<String> directories = new HashSet<>();
      directories.add(System.getProperty("java.home") + "/lib/fonts");

      for (File directory : userFontDirectories()) {
         if (directory.exists()) {
            directories.add(directory.getAbsolutePath());
         }
      }

      for (File directory : systemFontDirectories()) {
         if (directory.exists()) {
            directories.add(directory.getAbsolutePath());
         }
      }

      return directories;
   }

   public static List<File> userFontDirectories() {
      return switch (Util.getOperatingSystem()) {
         case WINDOWS -> List.of(new File(System.getProperty("user.home") + "\\AppData\\Local\\Microsoft\\Windows\\Fonts"));
         case OSX -> List.of(new File(System.getProperty("user.home") + "/Library/Fonts/"));
         default -> List.of(new File(System.getProperty("user.home") + "/.local/share/fonts"), new File(System.getProperty("user.home") + "/.fonts"));
      };
   }

   public static List<File> systemFontDirectories() {
      return switch (Util.getOperatingSystem()) {
         case WINDOWS -> List.of(new File(System.getenv("SystemRoot") + "\\Fonts"));
         case OSX -> List.of(new File("/System/Library/Fonts/"));
         default -> List.of(new File("/usr/share/fonts/"));
      };
   }

   public static void addBuiltin(List<FontFamily> families, String name) {
      FontInfo info = readBuiltin(name);
      if (info != null) {
         BuiltinFontSource source = new BuiltinFontSource(info, name);
         if (!addSource(families, source)) {
            System.err.println("Failed to load builtin font " + source);
         }
      }
   }

   public static void scan(List<FontFamily> families, File directory, String[] skipFamilies) {
      if (directory.exists() && directory.isDirectory()) {
         File[] files = directory.listFiles(filex -> isFontFile(filex));
         if (files != null) {
            for (File file : files) {
               if (file.isDirectory()) {
                  scan(families, file, skipFamilies);
               } else {
                  FontInfo info = read(file);
                  if (info != null) {
                     boolean matched = false;

                     for (String skipName : skipFamilies) {
                        if (skipName.equals(info.getFamily())) {
                           matched = true;
                           break;
                        }
                     }

                     if (!matched) {
                        SystemFontSource source = new SystemFontSource(info, file.toPath());
                        if (!addSource(families, source)) {
                           System.err.println("Failed to load system font " + source);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean addSource(List<FontFamily> families, FontSource source) {
      if (source == null) {
         return false;
      }

      FontInfo info = source.info;
      FontFamily family = find(families, info.getFamily());
      if (family == null) {
         family = new FontFamily(info.getFamily());
         families.add(family);
      }

      return family.has(info.type()) ? false : family.addSource(source);
   }

   public static FontFamily find(List<FontFamily> families, String name) {
      for (FontFamily family : families) {
         if (family.getName().equalsIgnoreCase(name)) {
            return family;
         }
      }

      return null;
   }

   public static InputStream openBuiltin(String name) {
      InputStream bundled = Fonts.class.getResourceAsStream("/dev/skiddy/fonts/" + name + ".ttf");
      if (bundled != null) {
         return bundled;
      }

      byte[] data = AssetLoader.load("f", name);
      return data == null ? null : new ByteArrayInputStream(data);
   }

   public static InputStream open(File file) {
      try {
         return new FileInputStream(file);
      } catch (FileNotFoundException e) {
         e.printStackTrace();
         return null;
      }
   }

   private static boolean isFontFile(File file) {
      return file.isFile() && file.getName().endsWith(".ttf") || file.isDirectory();
   }
}
