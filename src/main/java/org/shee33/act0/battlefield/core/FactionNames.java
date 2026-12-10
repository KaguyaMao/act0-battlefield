package org.shee33.act0.battlefield.core;

public record FactionNames(String alpha, String bravo) {
   public static final int MAX_LENGTH = 16;
   public static final FactionNames LEGACY = new FactionNames("北大西洋公约", "无邦军团");

   public FactionNames {
      FactionNames.Problem problem = check(alpha, bravo);
      if (problem != FactionNames.Problem.OK) {
         throw new IllegalArgumentException("非法阵营名 (" + problem + "): " + alpha + " / " + bravo);
      }

      alpha = alpha.trim();
      bravo = bravo.trim();
   }

   public static FactionNames.Problem checkName(String name) {
      if (name != null && !name.isBlank()) {
         String trimmed = name.trim();
         if (trimmed.length() > 16) {
            return FactionNames.Problem.TOO_LONG;
         }

         for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c == 167 || c < ' ' || c == 127) {
               return FactionNames.Problem.ILLEGAL_CHAR;
            }
         }

         return FactionNames.Problem.OK;
      } else {
         return FactionNames.Problem.BLANK;
      }
   }

   public static FactionNames.Problem check(String alpha, String bravo) {
      FactionNames.Problem a = checkName(alpha);
      if (a != FactionNames.Problem.OK) {
         return a;
      } else {
         FactionNames.Problem b = checkName(bravo);
         if (b != FactionNames.Problem.OK) {
            return b;
         } else {
            return alpha.trim().equalsIgnoreCase(bravo.trim()) ? FactionNames.Problem.DUPLICATE : FactionNames.Problem.OK;
         }
      }
   }

   public static FactionNames sanitize(String alpha, String bravo) {
      return check(alpha, bravo) == FactionNames.Problem.OK ? new FactionNames(alpha, bravo) : LEGACY;
   }

   public String name(Faction faction) {
      return faction == Faction.ALPHA ? this.alpha : this.bravo;
   }

   public String colored(Faction faction) {
      return faction.colorCode() + this.name(faction);
   }

   public enum Problem {
      OK,
      BLANK,
      TOO_LONG,
      ILLEGAL_CHAR,
      DUPLICATE;
   }
}
