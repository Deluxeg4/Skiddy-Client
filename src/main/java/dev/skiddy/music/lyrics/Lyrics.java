package dev.skiddy.music.lyrics;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Lyrics(List<LyricLine> lines) {
   public static final Lyrics EMPTY = new Lyrics(List.of());
   private static final Pattern TIME_STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
   private static final Pattern OFFSET_TAG = Pattern.compile("\\[offset:([+-]?\\d+)\\]", 2);

   public Lyrics {
      lines = List.copyOf(lines);
   }

   public static Lyrics parse(String lyrics) {
      if (lyrics != null && lyrics.length() <= 262144) {
         long offset = 0L;
         Matcher offsetMatcher = OFFSET_TAG.matcher(lyrics);
         if (offsetMatcher.find()) {
            try {
               offset = Math.max(-600000L, Math.min(600000L, Long.parseLong(offsetMatcher.group(1))));
            } catch (NumberFormatException var16) {
            }
         }

         TreeMap<Long, String> lines = new TreeMap<>();

         for (String line : lyrics.split("\\R")) {
            Matcher stampMatcher = TIME_STAMP.matcher(line);
            List<Long> times = new ArrayList<>();
            int textStart = 0;

            while (times.size() < 3000 && stampMatcher.find()) {
               int seconds = Integer.parseInt(stampMatcher.group(2));
               if (seconds < 60) {
                  String fraction = stampMatcher.group(3);
                  long millis = fraction == null ? 0L : Integer.parseInt((fraction + "000").substring(0, 3));
                  times.add(Math.max(0L, Long.parseLong(stampMatcher.group(1)) * 60000L + seconds * 1000L + millis + offset));
                  textStart = stampMatcher.end();
               }
            }

            String text = line.substring(textStart).strip();
            if (text.length() > 500) {
               int end = Character.isHighSurrogate(text.charAt(499)) ? 499 : 500;
               text = text.substring(0, end);
            }

            for (long time : times) {
               if (lines.size() >= 3000 && !lines.containsKey(time)) {
                  break;
               }

               lines.put(time, text);
            }

            if (lines.size() >= 3000) {
               break;
            }
         }

         return new Lyrics(lines.entrySet().stream().map(Lyrics::toLine).toList());
      } else {
         return EMPTY;
      }
   }

   public int lineAt(long time) {
      int low = 0;
      int high = this.lines.size();

      while (low < high) {
         int mid = low + high >>> 1;
         if (this.lines.get(mid).time <= time) {
            low = mid + 1;
         } else {
            high = mid;
         }
      }

      return low - 1;
   }

   private static LyricLine toLine(Entry<Long, String> entry) {
      return new LyricLine(entry.getKey(), entry.getValue());
   }
}
