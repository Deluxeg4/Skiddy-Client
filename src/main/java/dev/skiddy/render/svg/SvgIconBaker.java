package dev.skiddy.render.svg;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat.DrawMode;
import dev.skiddy.asset.AssetLoader;
import dev.skiddy.render.MeshBuilder;
import dev.skiddy.render.MeshRenderer;
import dev.skiddy.render.RenderPipelines;
import dev.skiddy.render.Renderer2D;
import dev.skiddy.render.VertexFormats;
import dev.skiddy.render.WritableTexture;
import dev.skiddy.render.color.Color;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.MinecraftClient;

public class SvgIconBaker {
   private static final SvgTexture svgTexture = new SvgTexture(null);
   private static final Map<String, SvgTexture> textures = new ConcurrentHashMap<>();
   private static final Set<String> pending = ConcurrentHashMap.newKeySet();
   private static MeshBuilder meshBuilder;
   private static volatile boolean closed;
   private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(runnable -> newThread(runnable));

   private SvgIconBaker() {
   }

   public static void preload(String[] names) {
      for (String name : names) {
         request(name.trim());
      }
   }

   private static void request(String name) {
      if (!closed) {
         if (!name.isEmpty()) {
            if (!textures.containsKey(name)) {
               if (pending.add(name)) {
                  EXECUTOR.execute(() -> bake(name));
               }
            }
         }
      }
   }

   public static boolean isReady(String name) {
      SvgTexture entry = textures.get(name);
      if (entry == null) {
         request(name);
         return false;
      } else {
         return entry != svgTexture;
      }
   }

   public static void draw(String name, double x, double y, double size, Color color) {
      SvgTexture entry = textures.get(name);
      if (entry == null) {
         request(name);
      } else if (entry != svgTexture) {
         if (!(size <= 0.0)) {
            if (color.a > 0) {
               if (Double.isFinite(x + y + size)) {
                  Renderer2D.COLORED.flushIfOverlapping(x, y, x + size, y + size);
                  if (meshBuilder == null) {
                     meshBuilder = new MeshBuilder(VertexFormats.POS2_TEXTURE_COLOR, DrawMode.TRIANGLES, 4, 6);
                  }

                  meshBuilder.begin();
                  int topLeft = meshBuilder.vec2(x, y).vec2(0.0, 0.0).color(color).next();
                  int bottomLeft = meshBuilder.vec2(x, y + size).vec2(0.0, 1.0).color(color).next();
                  int bottomRight = meshBuilder.vec2(x + size, y + size).vec2(1.0, 1.0).color(color).next();
                  int topRight = meshBuilder.vec2(x + size, y).vec2(1.0, 0.0).color(color).next();
                  meshBuilder.quad(topLeft, bottomLeft, bottomRight, topRight);
                  meshBuilder.end();
                  MeshRenderer.begin()
                     .attachments(MinecraftClient.getInstance().getFramebuffer())
                     .pipeline(RenderPipelines.UI_SDF_ICON)
                     .mesh(meshBuilder)
                     .sampler("u_Texture", entry.writableTexture.getGlTextureView(), entry.writableTexture.getSampler())
                     .end();
               }
            }
         }
      }
   }

   public static void close() {
      closed = true;
      EXECUTOR.shutdownNow();

      for (SvgTexture entry : textures.values()) {
         if (entry.writableTexture != null) {
            entry.writableTexture.close();
         }
      }

      textures.clear();
      pending.clear();
   }

   private static void bake(String name) {
      byte[] svg = AssetLoader.load("i", name);

      try {
         if (svg == null) {
            textures.put(name, svgTexture);
            pending.remove(name);
            return;
         }

         SvgPath document = SvgParser.parse(new String(svg, StandardCharsets.UTF_8));
         byte[] pixels = SvgRasterizer.rasterize(document);
         MinecraftClient.getInstance().execute(() -> upload(name, pixels));
      } catch (Exception e) {
         textures.put(name, svgTexture);
         pending.remove(name);
      }
   }

   private static void upload(String name, byte[] pixels) {
      WritableTexture texture = null;

      try {
         if (!closed && !textures.containsKey(name)) {
            texture = new WritableTexture(128, 128, TextureFormat.RED8, FilterMode.LINEAR, FilterMode.LINEAR);
            texture.upload(pixels);
            textures.put(name, new SvgTexture(texture));
            texture = null;
            return;
         }
      } catch (RuntimeException e) {
         textures.put(name, svgTexture);
         return;
      } finally {
         if (texture != null) {
            texture.close();
         }

         pending.remove(name);
      }
   }

   private static Thread newThread(Runnable runnable) {
      Thread thread = new Thread(runnable, "Skiddy SVG baker");
      thread.setDaemon(true);
      return thread;
   }
}
