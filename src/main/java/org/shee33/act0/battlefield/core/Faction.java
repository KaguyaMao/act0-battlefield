package org.shee33.act0.battlefield.core;

public enum Faction {
   ALPHA("§9"),
   BRAVO("§c");

   private final String colorCode;

   Faction(String colorCode) {
      this.colorCode = colorCode;
   }

   public String colorCode() {
      return this.colorCode;
   }

   public Faction opponent() {
      return this == ALPHA ? BRAVO : ALPHA;
   }
}
