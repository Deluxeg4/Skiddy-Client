package dev.skiddy.render.svg;

public class SvgPathReader {
   private final String path;
   private int position;
   private static final String NUMBER_EXPECTED = "Expected number at SVG path offset ";

   public SvgPathReader(String path) {
      this.path = path;
      this.skipWhitespace();
   }

   public boolean hasMore() {
      this.skipSeparators();
      return this.position < this.path.length();
   }

   public boolean nextIsNumber() {
      if (this.position >= this.path.length()) {
         return false;
      }

      char c = this.path.charAt(this.position);
      return c >= 'A' && c <= 'Z' ? true : c >= 'a' && c <= 'z';
   }

   public char nextCommand() {
      char c = this.path.charAt(this.position++);
      this.skipSeparators();
      return c;
   }

   public double nextNumber() {
      this.skipSeparators();
      int start = this.position;
      int length = this.path.length();
      if (this.position < length && (this.path.charAt(this.position) == '+' || this.path.charAt(this.position) == '-')) {
         this.position++;
      }

      boolean seenDot = false;

      while (this.position < length) {
         char c = this.path.charAt(this.position);
         if (Character.isDigit(c)) {
            this.position++;
         } else {
            if (c != '.' || seenDot) {
               break;
            }

            seenDot = true;
            this.position++;
         }
      }

      if (this.position < length && (this.path.charAt(this.position) == 'e' || this.path.charAt(this.position) == 'E')) {
         this.position++;
         if (this.position < length && (this.path.charAt(this.position) == '+' || this.path.charAt(this.position) == '-')) {
            this.position++;
         }

         while (this.position < length && Character.isDigit(this.path.charAt(this.position))) {
            this.position++;
         }
      }

      if (start == this.position) {
         throw new IllegalStateException("Expected number at SVG path offset " + this.position);
      }

      double value = Double.parseDouble(this.path.substring(start, this.position));
      this.skipSeparators();
      return value;
   }

   private void skipSeparators() {
      for (int length = this.path.length(); this.position < length; this.position++) {
         char c = this.path.charAt(this.position);
         if (c != ' ' && c != ',' && c != '\t' && c != '\n' && c != '\r') {
            break;
         }
      }
   }

   private void skipWhitespace() {
      int length = this.path.length();

      while (this.position < length && Character.isWhitespace(this.path.charAt(this.position))) {
         this.position++;
      }
   }
}
