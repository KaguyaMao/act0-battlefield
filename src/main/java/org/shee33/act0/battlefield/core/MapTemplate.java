package org.shee33.act0.battlefield.core;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Objects;

public record MapTemplate(String name, Path regionPath, Instant createdAt) {
   public MapTemplate {
      Objects.requireNonNull(name, "name must not be null");
      Objects.requireNonNull(regionPath, "regionPath must not be null");
      Objects.requireNonNull(createdAt, "createdAt must not be null");
      if (name.isBlank()) {
         throw new IllegalArgumentException("name must not be blank");
      }

      if (!name.matches("[a-zA-Z0-9_]+")) {
         throw new IllegalArgumentException("name must be alphanumeric+underscore: " + name);
      }
   }

   @Override
   public String toString() {
      return this.name + " (" + this.createdAt + ")";
   }
}
