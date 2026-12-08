package dev.skiddy.util.world;

public class LightScanTask {
   public final int version;
   public final int[] lights;
   public boolean dirty;

   public LightScanTask(int version, int[] lights) {
      this.version = version;
      this.lights = lights;
   }
}
