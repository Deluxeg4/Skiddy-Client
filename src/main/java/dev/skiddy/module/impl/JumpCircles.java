package dev.skiddy.module.impl;

import dev.skiddy.event.Render3DEvent;
import dev.skiddy.event.Subscribe;
import dev.skiddy.event.WorldTickEvent;
import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.render.MeshBuilder;
import dev.skiddy.render.MeshRenderer;
import dev.skiddy.render.RenderPipelines;
import dev.skiddy.render.color.Color;
import dev.skiddy.setting.BooleanSetting;
import dev.skiddy.setting.NumberSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.util.ColorUtil;
import dev.skiddy.util.JumpMark;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public class JumpCircles extends Module {
   private static final Identifier RING_TEXTURE = Identifier.of("skiddy", "jump_circle_ring");
   private static boolean textureReady = false;
   private NumberSetting liveTime;
   private NumberSetting scale;
   private NumberSetting alpha;
   private NumberSetting spinSpeed;
   private BooleanSetting fadeOut;
   private BooleanSetting shrink;
   private final List<JumpMark> marks = new ArrayList<>();
   private final Color color = new Color();
   private final double[] cornerX = new double[4];
   private final double[] cornerZ = new double[4];
   private final MeshBuilder meshBuilder = new MeshBuilder(RenderPipelines.WORLD_TEXTURED);
   private boolean wasOnGround = true;

   @Override
   public void init() {
      this.setModuleInfo(6, -1, ModuleCategory.RENDER);
      this.liveTime = new NumberSetting(98, 0.5, 1.5, 1.0, 0.1);
      this.scale = new NumberSetting(49, 10.0, 150.0, 55.0, 5.0);
      this.alpha = new NumberSetting(66, 0.0, 255.0, 150.0, 1.0);
      this.spinSpeed = new NumberSetting(27, 0.0, 200.0, 60.0, 5.0);
      this.fadeOut = new BooleanSetting(18, true);
      this.shrink = new BooleanSetting(221, true);
      Setting[] settings = new Setting[]{this.liveTime, this.scale, this.alpha, this.spinSpeed, this.fadeOut, this.shrink};
      this.addSettings(settings);
   }

   private static BufferedImage renderGlyph(String text, int size) {
      BufferedImage image = new BufferedImage(size, size, 2);
      Graphics2D graphics = image.createGraphics();
      graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      float center = size / 2.0F;
      float outerRadius = size / 2.0F - 8.0F;
      float innerRadius = outerRadius * 0.62F;
      float textRadius = (outerRadius + innerRadius) / 2.0F;
      graphics.setComposite(AlphaComposite.SrcOver.derive(0.2F));
      graphics.setColor(java.awt.Color.WHITE);
      graphics.fillOval((int)(center - outerRadius), (int)(center - outerRadius), (int)(outerRadius * 2.0F), (int)(outerRadius * 2.0F));
      graphics.setComposite(AlphaComposite.Clear);
      graphics.fillOval((int)(center - innerRadius), (int)(center - innerRadius), (int)(innerRadius * 2.0F), (int)(innerRadius * 2.0F));
      graphics.setComposite(AlphaComposite.SrcOver.derive(0.6F));
      graphics.setColor(java.awt.Color.WHITE);
      graphics.setStroke(new BasicStroke(2.5F));
      graphics.drawOval((int)(center - outerRadius), (int)(center - outerRadius), (int)(outerRadius * 2.0F), (int)(outerRadius * 2.0F));
      graphics.drawOval((int)(center - innerRadius), (int)(center - innerRadius), (int)(innerRadius * 2.0F), (int)(innerRadius * 2.0F));
      graphics.setComposite(AlphaComposite.SrcOver);
      graphics.setColor(java.awt.Color.WHITE);
      float fontSize = size * 0.09F;
      Font font = new Font("Arial", 1, (int)fontSize);
      graphics.setFont(font);
      FontMetrics metrics = graphics.getFontMetrics();
      String ring = (text + "  •  ").repeat(3);
      float ringWidth = metrics.stringWidth(ring);

      for (int i = 0; i < ring.length(); i++) {
         char ch = ring.charAt(i);
         if (ch != ' ') {
            float charCenter = metrics.stringWidth(ring.substring(0, i)) + metrics.charWidth(ch) / 2.0F;
            float angle = charCenter / ringWidth * (float) (Math.PI * 2) - (float) (Math.PI / 2);
            float x = center + (float)Math.cos(angle) * textRadius;
            float y = center + (float)Math.sin(angle) * textRadius;
            AffineTransform savedTransform = graphics.getTransform();
            graphics.translate(x, y);
            graphics.rotate(angle + (Math.PI / 2));
            float charWidth = metrics.charWidth(ch);
            graphics.drawString(String.valueOf(ch), -charWidth / 2.0F, fontSize * 0.35F);
            graphics.setTransform(savedTransform);
         }
      }

      graphics.dispose();
      return image;
   }

   private static NativeImage toNativeImage(BufferedImage image) {
      int width = image.getWidth();
      int height = image.getHeight();
      NativeImage nativeImage = new NativeImage(width, height, true);

      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            nativeImage.setColorArgb(width - 1 - x, y, image.getRGB(x, y));
         }
      }

      return nativeImage;
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.marks.clear();
      this.wasOnGround = true;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.marks.clear();
   }

   private void prepareTexture() {
      if (!textureReady) {
         try {
            BufferedImage image = renderGlyph("SKIDDY CLIENT", 512);
            NativeImage nativeImage = toNativeImage(image);
            this.client.getTextureManager().registerTexture(RING_TEXTURE, new NativeImageBackedTexture(() -> textureName(), nativeImage));
            textureReady = true;
         } catch (Exception e) {
            e.printStackTrace();
         }
      }
   }

   @Subscribe
   public void onWorldTick(WorldTickEvent event) {
      if (this.client.player != null) {
         boolean onGround = this.client.player.isOnGround();
         if (!onGround && this.wasOnGround && this.client.options.jumpKey.isPressed()) {
            this.marks.add(new JumpMark(this.client.player.getEntityPos(), this.client.player.getVelocity().getY(), System.currentTimeMillis()));
         }

         this.wasOnGround = onGround;
      }
   }

   @Subscribe
   public void onRender3D(Render3DEvent event) {
      if (this.client.player != null && this.client.world != null) {
         this.prepareTexture();
         if (textureReady) {
            float lifetime = (float)this.liveTime.getValue();
            long now = System.currentTimeMillis();

            for (int i = this.marks.size() - 1; i >= 0; i--) {
               if ((float)(now - this.marks.get(i).time()) / 1000.0F > lifetime) {
                  this.marks.remove(i);
               }
            }

            float baseSize = (float)(this.scale.getValue() / 100.0);
            AbstractTexture texture = this.client.getTextureManager().getTexture(RING_TEXTURE);
            if (texture != null && texture.getGlTexture() != null) {
               for (JumpMark mark : this.marks) {
                  float age = (float)(now - mark.time()) / 1000.0F;
                  float progress = age / lifetime;
                  float size = Math.min(progress * 3.0F, 1.0F) * baseSize;
                  if (this.shrink.isValue() && progress > 0.7F) {
                     size *= (1.0F - progress) / 0.3F;
                  }

                  if (!(size <= 0.01F)) {
                     int baseAlpha = this.alpha.getInt();
                     int alphaValue = baseAlpha;
                     if (this.fadeOut.isValue()) {
                        alphaValue = (int)(baseAlpha * (1.0F - progress));
                     }

                     alphaValue = MathHelper.clamp(alphaValue, 0, 255);
                     if (alphaValue > 0) {
                        Color color = this.color.set(ColorUtil.accent(alphaValue, 1));
                        double x = mark.position().x;
                        double y = mark.position().y - mark.verticalVelocity();
                        double z = mark.position().z;
                        float rotation = (float)Math.toRadians(this.spinSpeed.getValue()) * age;
                        this.drawCircle(texture, x, y, z, size, rotation, color);
                     }
                  }
               }
            }
         }
      }
   }

   private void drawCircle(AbstractTexture texture, double x, double y, double z, float size, float rotation, Color color) {
      float cos = (float)Math.cos(rotation);
      float sin = (float)Math.sin(rotation);
      this.setCorner(0, x, z, -size, -size, cos, sin);
      this.setCorner(1, x, z, size, -size, cos, sin);
      this.setCorner(2, x, z, size, size, cos, sin);
      this.setCorner(3, x, z, -size, size, cos, sin);
      MeshBuilder mesh = this.meshBuilder;
      mesh.begin();
      mesh.reserve(4, 6);
      int vertex0 = mesh.vec3(this.cornerX[0], y, this.cornerZ[0]).float2(0.0F, 1.0F).color(color).next();
      int vertex1 = mesh.vec3(this.cornerX[1], y, this.cornerZ[1]).float2(1.0F, 1.0F).color(color).next();
      int vertex2 = mesh.vec3(this.cornerX[2], y, this.cornerZ[2]).float2(1.0F, 0.0F).color(color).next();
      int vertex3 = mesh.vec3(this.cornerX[3], y, this.cornerZ[3]).float2(0.0F, 0.0F).color(color).next();
      mesh.quad(vertex0, vertex1, vertex2, vertex3);
      MeshRenderer.begin()
         .attachments(this.client.getFramebuffer())
         .pipeline(RenderPipelines.WORLD_TEXTURED)
         .mesh(mesh)
         .sampler("u_Texture", texture.getGlTextureView(), texture.getSampler())
         .end();
   }

   private void setCorner(int corner, double x, double z, float offsetX, float offsetZ, float cos, float sin) {
      this.cornerX[corner] = x + offsetX * cos - offsetZ * sin;
      this.cornerZ[corner] = z + offsetX * sin + offsetZ * cos;
   }

   private static String textureName() {
      return "skiddy_jump_circle";
   }
}
