package dev.skiddy.gui;

import dev.skiddy.render.text.TextRenderer;
import java.util.ArrayList;
import java.util.List;

public class TextWrapper {
   private TextWrapper() {
   }

   public static List<String> wrap(String text, double maxWidth) {
      ArrayList<String> lines = new ArrayList<>();
      if (text != null && !text.isBlank() && !(maxWidth <= 0.0)) {
         int start = 0;

         while (start <= text.length()) {
            int end = text.indexOf(10, start);
            if (end < 0) {
               end = text.length();
            }

            String line = text.substring(start, end);
            if (line.endsWith("\r")) {
               line = line.substring(0, line.length() - 1);
            }

            wrapParagraph(line.strip(), maxWidth, lines);
            if (end == text.length()) {
               break;
            }

            start = end + 1;
         }

         return lines;
      } else {
         return lines;
      }
   }

   private static void wrapParagraph(String text, double maxWidth, List<String> lines) {
      if (text.isEmpty()) {
         lines.add("");
      } else {
         String remaining = text;
         TextRenderer renderer = TextRenderer.get();

         while (!remaining.isEmpty()) {
            if (renderer.getWidth(remaining) <= maxWidth) {
               lines.add(remaining);
               return;
            }

            int cut = 0;
            int lastSpace = -1;

            while (cut < remaining.length()) {
               int next = remaining.offsetByCodePoints(cut, 1);
               if (renderer.getWidth(remaining.substring(0, next)) > maxWidth && cut > 0) {
                  break;
               }

               if (Character.isWhitespace(remaining.codePointAt(cut))) {
                  lastSpace = cut;
               }

               cut = next;
            }

            if (lastSpace > 0) {
               cut = lastSpace;
            }

            if (cut == 0) {
               cut = remaining.offsetByCodePoints(0, 1);
            }

            lines.add(remaining.substring(0, cut).stripTrailing());
            remaining = remaining.substring(cut).stripLeading();
         }
      }
   }
}
