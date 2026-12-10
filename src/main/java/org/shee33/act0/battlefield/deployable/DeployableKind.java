package org.shee33.act0.battlefield.deployable;

public enum DeployableKind {
   AMMO,
   MEDIC;

   private static final DeployableKind[] VALUES = values();

   public static DeployableKind byId(int id) {
      return id >= 0 && id < VALUES.length ? VALUES[id] : AMMO;
   }
}
