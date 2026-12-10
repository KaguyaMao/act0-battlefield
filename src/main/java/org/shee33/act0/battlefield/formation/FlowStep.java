package org.shee33.act0.battlefield.formation;

/**
 * Steps of the match flow line (流程状态线) shown at the top of the vote, reveal and deploy screens,
 * mirroring Espetro's phase chain from formation vote to result.
 */
public enum FlowStep {
   FIRST_VOTE("编制投票"),
   SECOND_VOTE("编制投票"),
   REVEAL("编制揭示"),
   DEPLOY("部署"),
   BATTLE("战斗"),
   RESULT("结算");

   private final String label;

   FlowStep(String label) {
      this.label = label;
   }

   public String label() {
      return this.label;
   }

   public static FlowStep byOrdinal(int ordinal) {
      FlowStep[] all = values();
      return all[Math.max(0, Math.min(ordinal, all.length - 1))];
   }

   public static FlowStep of(FormationFlow.Stage stage) {
      return switch (stage) {
         case FIRST_VOTE -> FIRST_VOTE;
         case SECOND_VOTE -> SECOND_VOTE;
         case REVEAL -> REVEAL;
         case DONE -> DEPLOY;
      };
   }
}
