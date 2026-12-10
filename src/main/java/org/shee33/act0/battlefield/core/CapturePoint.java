package org.shee33.act0.battlefield.core;

public final class CapturePoint {
   private static final double EPS = 1.0E-6;
   private final int id;
   private final String displayName;
   private Faction owner;
   private double level;
   private CapturePoint.CaptureStatus lastStatus = CapturePoint.CaptureStatus.IDLE;

   public CapturePoint(int id, String displayName) {
      this.id = id;
      this.displayName = displayName != null ? displayName : "据点 " + id;
      this.owner = null;
      this.level = 0.0;
   }

   public int id() {
      return this.id;
   }

   public String displayName() {
      return this.displayName;
   }

   public Faction owner() {
      return this.owner;
   }

   public double level() {
      return this.level;
   }

   public double progressFor(Faction faction) {
      double signed = faction == Faction.ALPHA ? this.level : -this.level;
      return Math.max(0.0, Math.min(1.0, signed));
   }

   public CapturePoint.CaptureStatus tick(int alphaInZone, int bravoInZone, ConquestRules rules, double deltaSeconds) {
      this.lastStatus = this.advance(alphaInZone, bravoInZone, rules, deltaSeconds);
      return this.lastStatus;
   }

   public CapturePoint.CaptureStatus lastStatus() {
      return this.lastStatus;
   }

   public boolean deployBlocked() {
      return this.lastStatus == CapturePoint.CaptureStatus.CAPTURING
         || this.lastStatus == CapturePoint.CaptureStatus.CONTESTED
         || this.lastStatus == CapturePoint.CaptureStatus.NEUTRALIZED;
   }

   private CapturePoint.CaptureStatus advance(int alphaInZone, int bravoInZone, ConquestRules rules, double deltaSeconds) {
      boolean a = alphaInZone > 0;
      boolean b = bravoInZone > 0;
      if (a && b) {
         return CapturePoint.CaptureStatus.CONTESTED;
      }

      if (!a && !b) {
         return CapturePoint.CaptureStatus.IDLE;
      }

      Faction present = a ? Faction.ALPHA : Faction.BRAVO;
      int count = a ? alphaInZone : bravoInZone;
      double step = rules.captureStep(count, deltaSeconds);
      double signedStep = present == Faction.ALPHA ? step : -step;
      Faction before = this.owner;
      double prev = this.level;
      this.level = clamp(this.level + signedStep);
      this.updateOwner();
      if (this.owner != before) {
         if (this.owner == present) {
            return CapturePoint.CaptureStatus.CAPTURED;
         }

         if (this.owner == null) {
            return CapturePoint.CaptureStatus.NEUTRALIZED;
         }
      }

      if (this.owner == present) {
         return this.level != prev ? CapturePoint.CaptureStatus.DEFENDING : CapturePoint.CaptureStatus.SECURE;
      } else {
         return CapturePoint.CaptureStatus.CAPTURING;
      }
   }

   private void updateOwner() {
      if (this.level >= 0.999999) {
         this.level = 1.0;
         this.owner = Faction.ALPHA;
      } else if (this.level <= -0.999999) {
         this.level = -1.0;
         this.owner = Faction.BRAVO;
      } else if (this.owner == Faction.ALPHA && this.level <= 1.0E-6) {
         this.owner = null;
      } else if (this.owner == Faction.BRAVO && this.level >= -1.0E-6) {
         this.owner = null;
      }
   }

   private static double clamp(double v) {
      return v < -1.0 ? -1.0 : (v > 1.0 ? 1.0 : v);
   }

   public enum CaptureStatus {
      IDLE,
      CONTESTED,
      CAPTURING,
      NEUTRALIZED,
      CAPTURED,
      DEFENDING,
      SECURE;
   }
}
