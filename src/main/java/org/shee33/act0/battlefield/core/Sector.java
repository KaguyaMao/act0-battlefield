package org.shee33.act0.battlefield.core;

import java.util.List;
import java.util.Objects;

public record Sector(int id, List<Integer> pointIds, String displayName) {
   public Sector {
      if (id < 0) {
         throw new IllegalArgumentException("id must be >= 0: " + id);
      }

      Objects.requireNonNull(pointIds, "pointIds must not be null");
      if (pointIds.isEmpty()) {
         throw new IllegalArgumentException("pointIds must not be empty");
      }

      Objects.requireNonNull(displayName, "displayName must not be null");
      if (displayName.isBlank()) {
         throw new IllegalArgumentException("displayName must not be blank");
      }
   }

   public boolean containsPoint(int pointId) {
      return this.pointIds.contains(pointId);
   }
}
