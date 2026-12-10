package org.shee33.act0.battlefield.core;

import java.util.Objects;

public final class ConquestRules {
   private final double startingTickets;
   private final double captureSeconds;
   private final int maxCaptureBoost;
   private final double bleedPerPointPerSecond;
   private final double ticketPerDeath;

   private ConquestRules(ConquestRules.Builder b) {
      if (b.startingTickets <= 0.0) {
         throw new IllegalArgumentException("startingTickets must be > 0");
      }

      if (b.captureSeconds <= 0.0) {
         throw new IllegalArgumentException("captureSeconds must be > 0");
      }

      this.startingTickets = b.startingTickets;
      this.captureSeconds = b.captureSeconds;
      this.maxCaptureBoost = Math.max(1, b.maxCaptureBoost);
      this.bleedPerPointPerSecond = Math.max(0.0, b.bleedPerPointPerSecond);
      this.ticketPerDeath = Math.max(0.0, b.ticketPerDeath);
   }

   public static ConquestRules standard() {
      return builder().build();
   }

   public static ConquestRules.Builder builder() {
      return new ConquestRules.Builder();
   }

   public double startingTickets() {
      return this.startingTickets;
   }

   public double captureSeconds() {
      return this.captureSeconds;
   }

   public int maxCaptureBoost() {
      return this.maxCaptureBoost;
   }

   public double bleedPerPointPerSecond() {
      return this.bleedPerPointPerSecond;
   }

   public double ticketPerDeath() {
      return this.ticketPerDeath;
   }

   public double captureStep(int playersInZone, double deltaSeconds) {
      int effective = Math.min(Math.max(0, playersInZone), this.maxCaptureBoost);
      return effective > 0 && !(deltaSeconds <= 0.0) ? deltaSeconds / this.captureSeconds * effective : 0.0;
   }

   @Override
   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else {
         return !(o instanceof ConquestRules that)
            ? false
            : Double.compare(that.startingTickets, this.startingTickets) == 0
               && Double.compare(that.captureSeconds, this.captureSeconds) == 0
               && this.maxCaptureBoost == that.maxCaptureBoost
               && Double.compare(that.bleedPerPointPerSecond, this.bleedPerPointPerSecond) == 0
               && Double.compare(that.ticketPerDeath, this.ticketPerDeath) == 0;
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.startingTickets, this.captureSeconds, this.maxCaptureBoost, this.bleedPerPointPerSecond, this.ticketPerDeath);
   }

   public static final class Builder {
      private double startingTickets = 300.0;
      private double captureSeconds = 15.0;
      private int maxCaptureBoost = 4;
      private double bleedPerPointPerSecond = 1.0;
      private double ticketPerDeath = 1.0;

      public ConquestRules.Builder startingTickets(double v) {
         this.startingTickets = v;
         return this;
      }

      public ConquestRules.Builder captureSeconds(double v) {
         this.captureSeconds = v;
         return this;
      }

      public ConquestRules.Builder maxCaptureBoost(int v) {
         this.maxCaptureBoost = v;
         return this;
      }

      public ConquestRules.Builder bleedPerPointPerSecond(double v) {
         this.bleedPerPointPerSecond = v;
         return this;
      }

      public ConquestRules.Builder ticketPerDeath(double v) {
         this.ticketPerDeath = v;
         return this;
      }

      public ConquestRules build() {
         return new ConquestRules(this);
      }
   }
}
