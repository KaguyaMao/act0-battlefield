package org.shee33.act0.battlefield.bot;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class BotDifficultyRegistry {
   private final Map<AimModel.Difficulty, AimModel> models = new EnumMap<>(AimModel.Difficulty.class);

   public BotDifficultyRegistry() {
      this.resetToDefaults();
   }

   public AimModel get(AimModel.Difficulty difficulty) {
      Objects.requireNonNull(difficulty, "difficulty");
      return this.models.getOrDefault(difficulty, difficulty.defaults());
   }

   public void put(AimModel.Difficulty difficulty, AimModel model) {
      Objects.requireNonNull(difficulty, "difficulty");
      Objects.requireNonNull(model, "model");
      this.models.put(difficulty, model);
   }

   public void resetToDefault(AimModel.Difficulty difficulty) {
      Objects.requireNonNull(difficulty, "difficulty");
      this.models.put(difficulty, difficulty.defaults());
   }

   public void resetToDefaults() {
      for (AimModel.Difficulty difficulty : AimModel.Difficulty.values()) {
         this.models.put(difficulty, difficulty.defaults());
      }
   }

   public boolean isOverridden(AimModel.Difficulty difficulty) {
      return !this.get(difficulty).equals(difficulty.defaults());
   }

   public List<String> monotonicityViolations() {
      List<AimModel.Difficulty> ladder = new ArrayList<>();

      for (AimModel.Difficulty tier : AimModel.Difficulty.values()) {
         if (tier.onEscalationLadder()) {
            ladder.add(tier);
         }
      }

      List<String> violations = new ArrayList<>();

      for (int i = 1; i < ladder.size(); i++) {
         AimModel lo = this.get(ladder.get(i - 1));
         AimModel hi = this.get(ladder.get(i));
         String pair = ladder.get(i - 1) + "→" + ladder.get(i);
         check(violations, pair, "反应应更快", hi.reactionTicks() < lo.reactionTicks());
         check(violations, pair, "转向应更快", hi.turnRateDegPerTick() > lo.turnRateDegPerTick());
         check(violations, pair, "初始误差应更小", hi.errorInitialDegrees() < lo.errorInitialDegrees());
         check(violations, pair, "收敛误差应更小", hi.errorSettledDegrees() < lo.errorSettledDegrees());
         check(violations, pair, "收敛应更快", hi.errorConvergeTicks() < lo.errorConvergeTicks());
         check(violations, pair, "后坐力应更小", hi.errorPerShotDegrees() < lo.errorPerShotDegrees());
         check(violations, pair, "回落应更快", hi.errorRecoveryPerTick() > lo.errorRecoveryPerTick());
         check(violations, pair, "视野应更广", hi.fovHalfAngleDegrees() > lo.fovHalfAngleDegrees());
         check(violations, pair, "点射停顿应更短", hi.burstPauseTicks() < lo.burstPauseTicks());
         check(violations, pair, "目标记忆应更久", hi.reacquireTicks() > lo.reacquireTicks());
      }

      return violations;
   }

   private static void check(List<String> out, String pair, String rule, boolean ok) {
      if (!ok) {
         out.add(pair + " " + rule);
      }
   }
}
