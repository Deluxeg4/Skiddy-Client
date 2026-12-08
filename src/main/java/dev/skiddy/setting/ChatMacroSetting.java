package dev.skiddy.setting;

import java.util.ArrayList;
import java.util.List;

public class ChatMacroSetting extends Setting {
   private final List<ChatMacroEntry> entries = new ArrayList<>();

   public ChatMacroSetting() {
      super(92);
   }

   public List<ChatMacroEntry> copyEntries() {
      return new ArrayList<>(this.entries);
   }

   public void setEntries(List<ChatMacroEntry> entries) {
      this.entries.clear();
      this.entries.addAll(entries);
      this.fireChanged();
   }

   public List<ChatMacroEntry> getEntries() {
      return this.entries;
   }

   public void remove(int index) {
      if (index >= 0 && index < this.entries.size()) {
         this.entries.remove(index);
         this.fireChanged();
      }
   }

   public int size() {
      return this.entries.size();
   }

   public void clear() {
      this.entries.clear();
      this.fireChanged();
   }

   public ChatMacroEntry get(int index) {
      return index >= 0 && index < this.entries.size() ? this.entries.get(index) : null;
   }

   @Override
   public void reset() {
      this.clear();
   }

   public ChatMacroSetting excludeFromSharing() {
      super.excludeFromSharing();
      return this;
   }
}
