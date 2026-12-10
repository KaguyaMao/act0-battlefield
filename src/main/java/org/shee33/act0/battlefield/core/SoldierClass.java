package org.shee33.act0.battlefield.core;

import java.util.Locale;
import javax.annotation.Nullable;

public enum SoldierClass {
   ASSAULT("assault", "突击兵"),
   RECON("recon", "侦查兵"),
   MEDIC("medic", "支援兵"),
   ENGINEER("engineer", "工程兵");

   public static final SoldierClass DEFAULT = ASSAULT;
   private final String id;
   private final String displayName;

   SoldierClass(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String id() {
      return this.id;
   }

   public String displayName() {
      return this.displayName;
   }

   @Nullable
   public static SoldierClass byId(@Nullable String id) {
      if (id == null) {
         return null;
      }

      String key = id.trim().toLowerCase(Locale.ROOT);

      for (SoldierClass c : values()) {
         if (c.id.equals(key)) {
            return c;
         }
      }

      return null;
   }

   public static SoldierClass byIdOrDefault(@Nullable String id) {
      SoldierClass parsed = byId(id);
      return parsed != null ? parsed : DEFAULT;
   }
}
