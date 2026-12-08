package dev.skiddy.setting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class StringListSetting extends Setting {
   private final List<String> defaults;
   private List<String> values;
   private List<String> view;
   private long revision;
   private static final String SEPARATOR = ", ";

   public StringListSetting(int id, String[] defaults) {
      super(id);
      this.defaults = Collections.unmodifiableList(new ArrayList<>(Arrays.asList(defaults)));
      this.values = new ArrayList<>(Arrays.asList(defaults));
      this.view = Collections.unmodifiableList(this.values);
   }

   public StringListSetting(int id, List<String> defaults) {
      super(id);
      this.defaults = Collections.unmodifiableList(new ArrayList<>(defaults));
      this.values = new ArrayList<>(defaults);
      this.view = Collections.unmodifiableList(this.values);
   }

   public List<String> getDefaults() {
      return this.defaults;
   }

   public List<String> copy() {
      return new ArrayList<>(this.values);
   }

   public List<String> getValues() {
      return this.view;
   }

   public long getRevision() {
      return this.revision;
   }

   public void setValues(List<String> values) {
      this.values = new ArrayList<>(values);
      this.view = Collections.unmodifiableList(this.values);
      this.revision++;
      this.fireChanged();
   }

   public void add(String entry) {
      if (!this.values.contains(entry)) {
         this.values.add(entry);
         this.revision++;
         this.fireChanged();
      }
   }

   public void remove(String entry) {
      if (this.values.remove(entry)) {
         this.revision++;
         this.fireChanged();
      }
   }

   public void removeAt(int index) {
      if (index >= 0 && index < this.values.size()) {
         this.values.remove(index);
         this.revision++;
         this.fireChanged();
      }
   }

   public boolean contains(Object entry) {
      return this.values.contains(entry);
   }

   public int size() {
      return this.values.size();
   }

   public void clear() {
      this.values.clear();
      this.revision++;
      this.fireChanged();
   }

   public String get(int index) {
      return index >= 0 && index < this.values.size() ? this.values.get(index) : null;
   }

   public void set(int index, String entry) {
      if (index >= 0 && index < this.values.size()) {
         this.values.set(index, entry);
         this.revision++;
         this.fireChanged();
      }
   }

   @Override
   public void reset() {
      this.setValues(new ArrayList<>(this.defaults));
   }

   public StringListSetting notShared() {
      super.excludeFromSharing();
      return this;
   }

   @Override
   public String toString() {
      return String.join(", ", this.values);
   }

   @Override
   public Setting excludeFromSharing() {
      return this.notShared();
   }
}
