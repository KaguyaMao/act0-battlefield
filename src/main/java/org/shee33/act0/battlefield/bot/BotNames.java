package org.shee33.act0.battlefield.bot;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class BotNames {
   public static final String UUID_NAMESPACE = "ACT0Bot:";
   public static final int POOL_SIZE = 32;
   private static final List<String> POOL = List.of(
      "Novak",
      "Ivanov",
      "Petrov",
      "Kowalski",
      "Fischer",
      "Lindqvist",
      "Moreau",
      "Bianchi",
      "Okafor",
      "Haddad",
      "Nakamura",
      "Vasquez",
      "Sokolov",
      "Dubois",
      "Weber",
      "Mercier",
      "Rahman",
      "Tanaka",
      "Reyes",
      "Novotny",
      "Larsen",
      "Wolfe",
      "Baranov",
      "Ferreira",
      "Holt",
      "Marchetti",
      "Duarte",
      "Keller",
      "Brennan",
      "Sorensen",
      "Aliyev",
      "Castellan"
   );

   private BotNames() {
   }

   public static List<String> pool() {
      return POOL;
   }

   public static int size() {
      return POOL.size();
   }

   public static String at(int index) {
      return POOL.get(Math.floorMod(index, POOL.size()));
   }

   public static UUID uuidOf(String name) {
      Objects.requireNonNull(name, "name");
      return UUID.nameUUIDFromBytes(("ACT0Bot:" + name).getBytes(StandardCharsets.UTF_8));
   }

   public static List<String> pick(int count, Set<String> taken, long seed) {
      if (count <= 0) {
         return List.of();
      }

      Set<String> occupied = taken == null ? Set.of() : taken;
      List<String> picked = new ArrayList<>(Math.min(count, POOL.size()));
      int start = Math.floorMod(new Random(seed).nextInt(), POOL.size());

      for (int i = 0; i < POOL.size() && picked.size() < count; i++) {
         String candidate = at(start + i);
         if (!containsIgnoreCase(occupied, candidate)) {
            picked.add(candidate);
         }
      }

      return List.copyOf(picked);
   }

   private static boolean containsIgnoreCase(Set<String> set, String value) {
      for (String s : set) {
         if (s != null && s.equalsIgnoreCase(value)) {
            return true;
         }
      }

      return false;
   }
}
