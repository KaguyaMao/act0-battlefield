package org.shee33.act0.battlefield.core;

public final class BreakthroughRules {
   private final int startingTickets;
   private final int ticketsPerSector;
   private final double captureSeconds;
   private final int maxCaptureBoost;

   private BreakthroughRules(BreakthroughRules.Builder builder) {
      this.startingTickets = builder.startingTickets;
      this.ticketsPerSector = builder.ticketsPerSector;
      this.captureSeconds = builder.captureSeconds;
      this.maxCaptureBoost = builder.maxCaptureBoost;
   }

   public int startingTickets() {
      return this.startingTickets;
   }

   public int ticketsPerSector() {
      return this.ticketsPerSector;
   }

   public double captureSeconds() {
      return this.captureSeconds;
   }

   public int maxCaptureBoost() {
      return this.maxCaptureBoost;
   }

   public double captureStep(int playersInZone, double deltaSeconds) {
      if (playersInZone <= 0) {
         return 0.0;
      }

      int capped = Math.min(playersInZone, this.maxCaptureBoost);
      return capped * deltaSeconds / this.captureSeconds;
   }

   public static BreakthroughRules standard() {
      return new BreakthroughRules.Builder().build();
   }

   public static final class Builder {
      private int startingTickets = 300;
      private int ticketsPerSector = 50;
      private double captureSeconds = 15.0;
      private int maxCaptureBoost = 4;

      public BreakthroughRules.Builder startingTickets(int v) {
         this.startingTickets = v;
         return this;
      }

      public BreakthroughRules.Builder ticketsPerSector(int v) {
         this.ticketsPerSector = v;
         return this;
      }

      public BreakthroughRules.Builder captureSeconds(double v) {
         this.captureSeconds = v;
         return this;
      }

      public BreakthroughRules.Builder maxCaptureBoost(int v) {
         this.maxCaptureBoost = v;
         return this;
      }

      public BreakthroughRules build() {
         if (this.startingTickets <= 0) {
            throw new IllegalArgumentException("startingTickets must be > 0");
         } else if (this.ticketsPerSector < 0) {
            throw new IllegalArgumentException("ticketsPerSector must be >= 0");
         } else if (this.captureSeconds <= 0.0) {
            throw new IllegalArgumentException("captureSeconds must be > 0");
         } else if (this.maxCaptureBoost <= 0) {
            throw new IllegalArgumentException("maxCaptureBoost must be > 0");
         } else {
            return new BreakthroughRules(this);
         }
      }
   }
}
