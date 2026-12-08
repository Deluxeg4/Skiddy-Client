package dev.skiddy.module.impl;

import dev.skiddy.module.Module;
import dev.skiddy.module.ModuleCategory;
import dev.skiddy.module.impl.mode.ServerType;
import dev.skiddy.module.impl.support.StyledChar;
import dev.skiddy.setting.EnumSetting;
import dev.skiddy.setting.Setting;
import dev.skiddy.setting.StringListSetting;
import dev.skiddy.setting.StringSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public class FakeStats extends Module {
   private static FakeStats fakeStats;
   private EnumSetting<ServerType> server;
   private StringSetting money;
   private StringSetting shards;
   private StringSetting kills;
   private StringSetting deaths;
   private StringSetting playtime;
   private final StringListSetting rules = new StringListSetting(
      106, new String[]{"Money (.+)=999M", "Shards (.+)=999", "Kills (.+)=999", "Deaths (.+)=999", "Playtime (.+)=999d"}
   );

   public static FakeStats getFakeStats() {
      return fakeStats;
   }

   @Override
   public void init() {
      fakeStats = this;
      this.setModuleInfo(173, -1, ModuleCategory.DONUT);
      this.server = new EnumSetting<>(151, ServerType.Donut, ServerType.class);
      this.money = new StringSetting(25, "999M");
      this.shards = new StringSetting(188, "999M");
      this.kills = new StringSetting(208, "999");
      this.deaths = new StringSetting(150, "999");
      this.playtime = new StringSetting(178, "999d");
      StringSetting[] donutSettings = new StringSetting[]{this.money, this.shards, this.kills, this.deaths, this.playtime};

      for (StringSetting setting : donutSettings) {
         setting.setVisibility(this::isDonutServer);
      }

      this.rules.setVisibility(this::isOtherServer);
      Setting[] settings = new Setting[]{this.server, this.money, this.shards, this.kills, this.deaths, this.playtime, this.rules};
      this.addSettings(settings);
   }

   public Text replaceStats(Text original) {
      String plain = original.getString();
      if (this.server.is(ServerType.Donut)) {
         String[][] replacements = new String[][]{
            {this.getDataString(""), this.money.getValue()},
            {"★ (.+)", this.shards.getValue()},
            {"\ud83d\udde1 (.+)", this.kills.getValue()},
            {"☠ (.+)", this.deaths.getValue()},
            {"⌚ (.+)", this.playtime.getValue()}
         };

         for (String[] replacement : replacements) {
            Matcher matcher = Pattern.compile(replacement[0]).matcher(plain);
            if (matcher.find() && matcher.groupCount() >= 1) {
               return this.replaceRange(original, matcher.start(1), matcher.end(1), replacement[1]);
            }
         }

         return original;
      } else {
         for (String entry : this.rules.copy()) {
            int separator = entry.indexOf(61);
            if (separator > 0 && separator < entry.length() - 1) {
               String regex = entry.substring(0, separator);
               String value = entry.substring(separator + 1);

               try {
                  Matcher matcher = Pattern.compile(regex).matcher(plain);
                  if (matcher.find() && matcher.groupCount() >= 1) {
                     return this.replaceRange(original, matcher.start(1), matcher.end(1), value);
                  }
               } catch (PatternSyntaxException var9) {
               }
            }
         }

         return original;
      }
   }

   public String getMoney() {
      if (this.server.is(ServerType.Donut)) {
         return this.money.getValue();
      }

      for (String entry : this.rules.copy()) {
         int separator = entry.indexOf(61);
         if (separator > 0 && entry.substring(0, separator).contains("$")) {
            return entry.substring(separator + 1);
         }
      }

      return "0";
   }

   public void setMoney(String value) {
      if (this.server.is(ServerType.Donut)) {
         this.money.setValue(value);
      } else {
         List<String> entries = this.rules.copy();

         for (int i = 0; i < entries.size(); i++) {
            int separator = entries.get(i).indexOf(61);
            if (separator > 0 && entries.get(i).substring(0, separator).contains("$")) {
               this.rules.set(i, entries.get(i).substring(0, separator + 1) + value);
               return;
            }
         }
      }
   }

   private MutableText replaceRange(Text original, int start, int end, String replacement) {
      List<StyledChar> chars = new ArrayList<>();
      original.visit((style, text) -> collectChars(chars, style, text), Style.EMPTY);
      MutableText result = Text.empty().setStyle(original.getStyle());
      this.appendRun(result, chars, 0, Math.min(start, chars.size()));
      Style replacementStyle = start < chars.size() ? chars.get(start).getStyle() : Style.EMPTY;
      result.append(Text.literal(replacement).setStyle(replacementStyle));
      this.appendRun(result, chars, Math.min(end, chars.size()), chars.size());
      return result;
   }

   private void appendRun(MutableText target, List<StyledChar> chars, int from, int to) {
      if (from < to) {
         StringBuilder run = new StringBuilder();
         Style runStyle = chars.get(from).getStyle();

         for (int i = from; i < to; i++) {
            StyledChar styledChar = chars.get(i);
            if (!styledChar.getStyle().equals(runStyle)) {
               target.append(Text.literal(run.toString()).setStyle(runStyle));
               run = new StringBuilder();
               runStyle = styledChar.getStyle();
            }

            run.append(styledChar.character());
         }

         target.append(Text.literal(run.toString()).setStyle(runStyle));
      }
   }

   public static void onGetText(CallbackInfoReturnable<MutableText> cir) {
      FakeStats module = getFakeStats();
      if (module != null && module.isEnabled()) {
         MutableText original = cir.getReturnValue();
         Text replaced = module.replaceStats(original);
         if (replaced != original) {
            cir.setReturnValue((MutableText)replaced);
         }
      }
   }

   private static Optional<Object> collectChars(List<StyledChar> chars, Style style, String text) {
      char[] characters = text.toCharArray();

      for (char character : characters) {
         chars.add(new StyledChar(character, style));
      }

      return Optional.empty();
   }

   private boolean isOtherServer() {
      return this.server.is(ServerType.Other);
   }

   private boolean isDonutServer() {
      return this.server.is(ServerType.Donut);
   }
}
