package dev.skiddy.module.impl.support;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.spawner.MobSpawnerEntry;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class NameTag {
   public float screenX;
   public float screenY;
   public float scale;
   public int width;
   public int height;
   public int panelX;
   public int panelY;
   public int panelWidth;
   public int panelHeight;
   public int armorX;
   public int armorY;
   public int armorWidth;
   public int armorHeight;
   public int rowHeight;
   public int textHeight;
   public int pillHeight;
   public int iconX;
   public int iconY;
   public int nameX;
   public int textY;
   public int pillY;
   public int healthX;
   public int healthWidth;
   public int pingX;
   public int pingWidth;
   public int distanceX;
   public int distanceWidth;
   public int countX;
   public int countWidth;
   public int barX;
   public int barY;
   public int barWidth;
   public String name = "";
   public int nameColor;
   public String healthText = "";
   public int healthColor;
   public float healthFraction;
   public boolean showHealthBar;
   public String pingText = "";
   public int pingColor;
   public String distanceText = "";
   public String countText = "";
   public int countColor;
   public Entity entity;
   public BlockPos blockPos;
   public List<ItemStack> equipment;
   public final List<ItemStack> equipmentBuffer = new ArrayList<>(6);
   public double distanceSq;
   public int cachedHealth = Integer.MIN_VALUE;
   public String cachedHealthText = "";
   public int cachedLatency = Integer.MIN_VALUE;
   public String cachedPingText = "";
   public long cachedDistance = Long.MIN_VALUE;
   public String cachedDistanceText = "";
   public int cachedCount = Integer.MIN_VALUE;
   public String cachedCountText = "";
   public ItemStack itemStack;
   public MobSpawnerEntry mobSpawnerEntry;
   public String spawnerName = "";
   public long fontGeneration = -1L;
   public String measuredName;
   public String measuredHealth;
   public String measuredPing;
   public String measuredDistance;
   public String measuredCount;
   public int nameWidth;

   public double squaredDistanceTo(Vec3d pos) {
      if (this.entity != null) {
         return this.entity.squaredDistanceTo(pos);
      } else {
         return this.blockPos == null ? 0.0 : this.blockPos.getSquaredDistance(pos);
      }
   }
}
