package org.shee33.act0.battlefield.core;

public final class TicketPool {
   private double alpha;
   private double bravo;

   public TicketPool(double startingTickets) {
      this.alpha = startingTickets;
      this.bravo = startingTickets;
   }

   public double tickets(Faction faction) {
      return faction == Faction.ALPHA ? this.alpha : this.bravo;
   }

   public int displayTickets(Faction faction) {
      return (int)Math.ceil(Math.max(0.0, this.tickets(faction)));
   }

   public void bleed(int alphaPoints, int bravoPoints, ConquestRules rules, double deltaSeconds) {
      if (!(deltaSeconds <= 0.0)) {
         int diff = alphaPoints - bravoPoints;
         if (diff != 0) {
            double amount = Math.abs(diff) * rules.bleedPerPointPerSecond() * deltaSeconds;
            if (diff > 0) {
               this.bravo = Math.max(0.0, this.bravo - amount);
            } else {
               this.alpha = Math.max(0.0, this.alpha - amount);
            }
         }
      }
   }

   public void onDeath(Faction faction, ConquestRules rules) {
      double cost = rules.ticketPerDeath();
      if (!(cost <= 0.0)) {
         if (faction == Faction.ALPHA) {
            this.alpha = Math.max(0.0, this.alpha - cost);
         } else {
            this.bravo = Math.max(0.0, this.bravo - cost);
         }
      }
   }

   public void refund(Faction faction) {
      switch (faction) {
         case ALPHA:
            this.alpha++;
            break;
         case BRAVO:
            this.bravo++;
      }
   }

   public void setTickets(Faction faction, int amount) {
      double clamped = Math.max(0, amount);
      if (faction == Faction.ALPHA) {
         this.alpha = clamped;
      } else {
         this.bravo = clamped;
      }
   }

   public void addTickets(Faction faction, int amount) {
      if (amount > 0) {
         if (faction == Faction.ALPHA) {
            this.alpha += amount;
         } else {
            this.bravo += amount;
         }
      }
   }

   public void subTickets(Faction faction, int amount) {
      if (amount > 0) {
         if (faction == Faction.ALPHA) {
            this.alpha = Math.max(0.0, this.alpha - amount);
         } else {
            this.bravo = Math.max(0.0, this.bravo - amount);
         }
      }
   }

   public boolean hasLoser() {
      return this.alpha <= 0.0 || this.bravo <= 0.0;
   }

   public Faction winner() {
      boolean aDead = this.alpha <= 0.0;
      boolean bDead = this.bravo <= 0.0;
      if (!aDead && !bDead) {
         return null;
      } else if (aDead && bDead) {
         return this.alpha >= this.bravo ? Faction.ALPHA : Faction.BRAVO;
      } else {
         return aDead ? Faction.BRAVO : Faction.ALPHA;
      }
   }
}
