package dev.skiddy.loader;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.mixin.transformer.Config;

public final class SkiddyMixinPlugin implements IMixinConfigPlugin {
   @Override
   public void onLoad(String mixinPackage) {
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      return true;
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      try {
         Field configsField = Config.class.getDeclaredField("allConfigs");
         configsField.setAccessible(true);
         Map<?, ?> configs = (Map<?, ?>)configsField.get(null);
         Config config = (Config)configs.get("client.mixins.json");
         if (config == null) {
            throw new IllegalStateException("mixin configuration not found");
         }

         IMixinConfig mixinConfig = config.getConfig();
         Field packageField = mixinConfig.getClass().getDeclaredField("mixinPackage");
         packageField.setAccessible(true);
         packageField.set(mixinConfig, "");
         return null;
      } catch (ReflectiveOperationException exception) {
         throw new IllegalStateException("mixin package setup failed", exception);
      }
   }

   @Override
   public void preApply(String targetClassName, ClassNode classNode, String mixinClassName, IMixinInfo mixinInfo) {
   }

   @Override
   public void postApply(String targetClassName, ClassNode classNode, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
