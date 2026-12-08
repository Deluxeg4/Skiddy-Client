package dev.skiddy.hud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ElementAnchoring {
   private ElementAnchoring() {
   }

   public static List<ElementPlacement> reanchor(List<ElementPlacement> previous, List<ElementPlacement> current, float oldScreenWidth, float newScreenWidth) {
      HashMap<String, ElementPlacement> previousById = new HashMap<>();
      HashMap<String, ElementPlacement> currentById = new HashMap<>();
      HashMap<String, ElementPlacement> resolved = new HashMap<>();

      for (ElementPlacement element : previous) {
         previousById.put(element.id, element);
      }

      for (ElementPlacement element : current) {
         currentById.put(element.id, element);
      }

      ArrayList<ElementPlacement> result = new ArrayList<>(current.size());

      for (ElementPlacement element : current) {
         result.add(resolve(element, previousById, currentById, resolved, oldScreenWidth, newScreenWidth));
      }

      return result;
   }

   private static ElementPlacement resolve(
      ElementPlacement element,
      Map<String, ElementPlacement> previousById,
      Map<String, ElementPlacement> currentById,
      Map<String, ElementPlacement> resolved,
      float oldScreenWidth,
      float newScreenWidth
   ) {
      ElementPlacement cached = resolved.get(element.id);
      if (cached != null) {
         return cached;
      }

      ElementPlacement previous = previousById.get(element.id);
      float x = element.x;
      if (element.custom && previous != null && previous.custom && Math.abs(element.x - previous.x) < 0.5F && Math.abs(element.y - previous.y) < 0.5F) {
         float gap = oldScreenWidth - previous.x - previous.width;
         if (gap >= 0.0F && gap <= 16.0F) {
            x = newScreenWidth - element.width - gap;
         } else {
            ElementPlacement anchor = null;

            for (ElementPlacement other : previousById.values()) {
               if (currentById.containsKey(other.id) && !(other.x >= previous.x) && !(Math.abs(other.y - previous.y) > 4.0F)) {
                  float right = other.x + other.width;
                  if (!(right > previous.x + 4.0F) && (anchor == null || right > anchor.x + anchor.width)) {
                     anchor = other;
                  }
               }
            }

            if (anchor != null) {
               ElementPlacement movedAnchor = resolve(currentById.get(anchor.id), previousById, currentById, resolved, oldScreenWidth, newScreenWidth);
               x += movedAnchor.x + movedAnchor.width - anchor.x - anchor.width;
            }
         }

         x = Math.max(0.0F, Math.min(x, newScreenWidth - element.width));
      }

      ElementPlacement moved = new ElementPlacement(element.id, x, element.y, element.width, element.custom);
      resolved.put(element.id, moved);
      return moved;
   }
}
