package org.shee33.act0.battlefield.formation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.FactionNames;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;

/**
 * Reads and writes {@code config/act0_battlefield/formations/<id>.json}.
 *
 * <p>Parsing is strict in the same way as Espetro's formation loader: any problem rejects the
 * whole formation, and every problem found is reported with its JSON path so an admin can fix
 * the file in one pass. {@link #validate} applies the same rules to formations built in the
 * in-game editor, so files and editor saves can never disagree.
 *
 * <p>Pure Java + Gson (no Minecraft classes), so it is unit-testable without a game bootstrap.
 */
public final class FormationJson {
   public static final Pattern FORMATION_ID = Pattern.compile("[a-z0-9_-]{1,48}");
   public static final Pattern CLASS_ID = Pattern.compile("[A-Za-z0-9_]{1,32}");
   public static final Pattern OPTION_ID = Pattern.compile("[A-Za-z0-9_.:-]{1,64}");
   /** Resource location: optional lowercase namespace, then a lowercase path. */
   public static final Pattern RESOURCE_ID = Pattern.compile("([a-z0-9_.-]+:)?[a-z0-9_./-]+");
   public static final int MAX_CLASS_NAME_LENGTH = 16;
   public static final int MAX_DESCRIPTION_LENGTH = 200;
   public static final int MAX_CLASSES = 16;
   public static final int MAX_OPTIONS_PER_SLOT = 64;
   /** Option label shown in lists; longer text would not fit a BF4 row anyway. */
   public static final int MAX_OPTION_LABEL_LENGTH = 32;
   /**
    * Per-option SNBT. Gun snapshots with attachments are typically a few hundred characters;
    * the limit keeps one option from eating the whole sync budget.
    */
   public static final int MAX_OPTION_NBT_CHARS = 32_768;
   /** Upper bounds for limits: matches are capped at 128 players, squads at 16 by config. */
   public static final int MAX_SIDE_LIMIT = 128;
   public static final int MAX_SQUAD_LIMIT = 16;

   private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

   private FormationJson() {
   }

   /**
    * Parses one formation file.
    *
    * @param formationId the file name without extension; becomes {@link FormationDef#id()}
    * @throws FormationException listing every problem when the file is rejected
    */
   public static FormationDef parse(String formationId, String json) throws FormationException {
      List<String> problems = new ArrayList<>();
      JsonObject root;
      try {
         JsonElement element = JsonParser.parseString(json);
         if (!element.isJsonObject()) {
            throw new FormationException(formationId, List.of("根节点必须是 JSON 对象"));
         }

         root = element.getAsJsonObject();
      } catch (JsonParseException | IllegalStateException e) {
         throw new FormationException(formationId, List.of("JSON 语法错误：" + e.getMessage()));
      }

      FormationDef def = readFormation(formationId, root, problems);
      problems.addAll(validate(def));
      if (!problems.isEmpty()) {
         throw new FormationException(formationId, dedupe(problems));
      }

      return def;
   }

   /** Writes a formation as stable, pretty-printed JSON (defaults omitted for options). */
   public static String write(FormationDef def) {
      JsonObject root = new JsonObject();
      root.addProperty("name", def.name());
      root.addProperty("short_name", def.shortName());
      root.addProperty("description", def.description());
      root.addProperty("faction_id", def.factionId());
      root.addProperty("color", String.format(Locale.ROOT, "%06X", def.color()));
      root.addProperty("icon", def.icon());
      root.addProperty("image", def.image());
      root.add("maps", stringArray(def.maps()));
      JsonArray sides = new JsonArray();
      for (Faction side : def.sides()) {
         sides.add(side.name());
      }

      root.add("sides", sides);
      JsonArray classes = new JsonArray();
      for (FormationClassDef classDef : def.classes()) {
         classes.add(writeClass(classDef));
      }

      root.add("classes", classes);
      return PRETTY.toJson(root) + "\n";
   }

   /**
    * Checks every rule a loadable formation must satisfy.
    *
    * @return human-readable problems prefixed with their JSON path; empty when valid
    */
   public static List<String> validate(FormationDef def) {
      List<String> problems = new ArrayList<>();
      if (!FORMATION_ID.matcher(def.id()).matches()) {
         problems.add("文件名（编制 ID）只能用小写字母、数字、_、-，长度 1-48：" + def.id());
      }

      if (def.name().isEmpty()) {
         problems.add("name: 不能为空");
      } else if (def.name().length() > FormationDef.MAX_NAME_LENGTH) {
         problems.add("name: 超过 " + FormationDef.MAX_NAME_LENGTH + " 字");
      }

      FactionNames.Problem shortProblem = FactionNames.checkName(def.shortName());
      if (shortProblem != FactionNames.Problem.OK) {
         problems.add("short_name: 不可用（" + shortProblem + "），需 1-" + FactionNames.MAX_LENGTH + " 字且不含 § 与控制字符");
      }

      if (def.factionId().isBlank()) {
         problems.add("faction_id: 必填，用于排除与对方同阵营的编制");
      }

      if (def.description().length() > MAX_DESCRIPTION_LENGTH) {
         problems.add("description: 超过 " + MAX_DESCRIPTION_LENGTH + " 字");
      }

      if (!def.image().isEmpty() && !RESOURCE_ID.matcher(def.image()).matches()) {
         problems.add("image: 不是合法的资源位置（例如 act0_battlefield:textures/gui/formations/x.png）：" + def.image());
      }

      validateClasses(def.classes(), problems);
      long payload = FormationPayloadBudget.estimateLoadoutBytes(def);
      if (payload > FormationPayloadBudget.MAX_LOADOUT_BYTES) {
         problems.add(
            "编制配装数据约 " + payload / 1024 + " KB，超过同步上限 " + FormationPayloadBudget.MAX_LOADOUT_BYTES / 1024 + " KB：请减少选项或缩短 nbt"
         );
      }

      return problems;
   }

   private static void validateClasses(List<FormationClassDef> classes, List<String> problems) {
      if (classes.isEmpty()) {
         problems.add("classes: 至少需要一个兵种");
         return;
      }

      if (classes.size() > MAX_CLASSES) {
         problems.add("classes: 最多 " + MAX_CLASSES + " 个兵种");
      }

      Set<String> seen = new LinkedHashSet<>();
      boolean hasUnlimited = false;
      for (int i = 0; i < classes.size(); i++) {
         FormationClassDef classDef = classes.get(i);
         String path = "classes[" + i + "](" + classDef.id() + ")";
         if (!CLASS_ID.matcher(classDef.id()).matches()) {
            problems.add(path + ".id: 只能用字母、数字、_，长度 1-32");
         } else if (!seen.add(classDef.id())) {
            problems.add(path + ".id: 与前面的兵种重复");
         }

         if (classDef.name().isEmpty()) {
            problems.add(path + ".name: 不能为空");
         } else if (classDef.name().length() > MAX_CLASS_NAME_LENGTH) {
            problems.add(path + ".name: 超过 " + MAX_CLASS_NAME_LENGTH + " 字");
         }

         if (classDef.description().length() > MAX_DESCRIPTION_LENGTH) {
            problems.add(path + ".description: 超过 " + MAX_DESCRIPTION_LENGTH + " 字");
         }

         validateLimits(classDef, path, problems);
         if (classDef.maxPlayers() == 0 && classDef.maxPerSquad() == 0) {
            hasUnlimited = true;
         }

         if (classDef.hasNoItems()) {
            problems.add(path + ": 所有槽位和护甲都为空，部署后将赤手空拳");
         }

         for (Map.Entry<LoadoutSlot, SlotPool> entry : classDef.slots().entrySet()) {
            validatePool(entry.getKey(), entry.getValue(), path + ".slots." + entry.getKey().id(), problems);
         }

         validateArmor(classDef.armor(), path + ".armor", problems);
      }

      if (!hasUnlimited) {
         // Every player must always be able to deploy with some class; with all classes capped,
         // late joiners on a full side would have none to choose.
         problems.add("classes: 至少要有一个兵种 max_players 与 max_per_squad 都为 0（不限人数），保证人满时仍有兵种可选");
      }
   }

   private static void validateLimits(FormationClassDef classDef, String path, List<String> problems) {
      if (classDef.maxPlayers() < 0 || classDef.maxPlayers() > MAX_SIDE_LIMIT) {
         problems.add(path + ".max_players: 需在 0-" + MAX_SIDE_LIMIT + " 之间（0 = 不限）");
      }

      if (classDef.maxPerSquad() < 0 || classDef.maxPerSquad() > MAX_SQUAD_LIMIT) {
         problems.add(path + ".max_per_squad: 需在 0-" + MAX_SQUAD_LIMIT + " 之间（0 = 不限）");
      }

      boolean bothLimited = classDef.maxPlayers() > 0 && classDef.maxPerSquad() > 0;
      if (bothLimited && classDef.maxPerSquad() > classDef.maxPlayers()) {
         problems.add(path + ".max_per_squad: 不能大于 max_players");
      }
   }

   private static void validatePool(LoadoutSlot slot, SlotPool pool, String path, List<String> problems) {
      if (pool.options().size() > MAX_OPTIONS_PER_SLOT) {
         problems.add(path + ".options: 最多 " + MAX_OPTIONS_PER_SLOT + " 项");
      }

      if (!pool.optional() && pool.isEmpty()) {
         problems.add(path + ": 不可留空（optional=false）却没有任何选项");
      }

      Set<String> seen = new LinkedHashSet<>();
      for (int i = 0; i < pool.options().size(); i++) {
         SlotOption option = pool.options().get(i);
         String optionPath = path + ".options[" + i + "](" + option.id() + ")";
         if (!OPTION_ID.matcher(option.id()).matches()) {
            problems.add(optionPath + ".id: 只能用字母、数字及 _ . : -，长度 1-64");
         } else if (!seen.add(option.id())) {
            problems.add(optionPath + ".id: 与同槽位前面的选项重复");
         }

         if (option.itemId().isEmpty()) {
            problems.add(optionPath + ".item: 不能为空");
         } else if (!RESOURCE_ID.matcher(option.itemId()).matches()) {
            String kind = LoadoutPresetDef.isWeaponSlot(slot) ? "TaCZ 枪械 ID" : "物品 ID";
            problems.add(optionPath + ".item: 不是合法的" + kind + "：" + option.itemId());
         }

         if (option.ammo() < 0 || option.ammo() > SlotOption.MAX_AMMO) {
            problems.add(optionPath + ".ammo: 需在 0-" + SlotOption.MAX_AMMO + " 之间");
         }

         if (option.count() < 1 || option.count() > SlotOption.MAX_COUNT) {
            problems.add(optionPath + ".count: 需在 1-" + SlotOption.MAX_COUNT + " 之间");
         }

         if (option.label().length() > MAX_OPTION_LABEL_LENGTH) {
            problems.add(optionPath + ".label: 超过 " + MAX_OPTION_LABEL_LENGTH + " 字");
         }

         if (option.nbt() != null && option.nbt().length() > MAX_OPTION_NBT_CHARS) {
            problems.add(optionPath + ".nbt: 超过 " + MAX_OPTION_NBT_CHARS + " 字符");
         }
      }

      if (!pool.defaultOptionId().isEmpty() && pool.option(pool.defaultOptionId()) == null) {
         problems.add(path + ".default: 指向不存在的选项 " + pool.defaultOptionId());
      }
   }

   private static void validateArmor(LoadoutPresetDef.ArmorSet armor, String path, List<String> problems) {
      String[] names = {"helmet", "chest", "legs", "boots"};
      String[] values = {armor.helmet(), armor.chest(), armor.legs(), armor.boots()};
      for (int i = 0; i < names.length; i++) {
         if (values[i] != null && !RESOURCE_ID.matcher(values[i]).matches()) {
            problems.add(path + "." + names[i] + ": 不是合法的物品 ID：" + values[i]);
         }
      }
   }

   // ---- reading -------------------------------------------------------------------------

   private static FormationDef readFormation(String formationId, JsonObject root, List<String> problems) {
      String name = string(root, "", "name");
      String shortName = string(root, "", "short_name", "shortName");
      String description = string(root, "", "description");
      String factionId = rawString(root, "faction_id", "factionId");
      int color = color(root, problems);
      String icon = string(root, "", "icon");
      String image = string(root, "", "image", "selection_image", "selectionImage");
      Set<String> maps = new LinkedHashSet<>(stringList(root, "maps", problems));
      Set<Faction> sides = sides(root, problems);
      List<FormationClassDef> classes = new ArrayList<>();
      JsonElement classesElement = root.get("classes");
      if (classesElement != null && !classesElement.isJsonArray()) {
         problems.add("classes: 必须是数组（按显示顺序排列）");
      } else if (classesElement != null) {
         JsonArray array = classesElement.getAsJsonArray();
         for (int i = 0; i < array.size(); i++) {
            if (!array.get(i).isJsonObject()) {
               problems.add("classes[" + i + "]: 必须是对象");
               continue;
            }

            classes.add(readClass(array.get(i).getAsJsonObject(), "classes[" + i + "]", problems));
         }
      }

      return new FormationDef(formationId, name, shortName, description, factionId, color, icon, image, maps, sides, classes);
   }

   private static FormationClassDef readClass(JsonObject obj, String path, List<String> problems) {
      String id = string(obj, "", "id");
      String name = string(obj, "", "name");
      String description = string(obj, "", "description");
      String icon = string(obj, "", "icon");
      String roleId = string(obj, SoldierClass.DEFAULT.id(), "role");
      SoldierClass role = SoldierClass.byId(roleId);
      if (role == null) {
         problems.add(path + ".role: 未知角色 " + roleId + "（可用：assault/recon/medic/engineer）");
         role = SoldierClass.DEFAULT;
      }

      int maxPlayers = integer(obj, 0, path, problems, "max_players", "maxPlayers");
      int maxPerSquad = integer(obj, 0, path, problems, "max_per_squad", "maxPerSquad");
      Map<LoadoutSlot, SlotPool> slots = new EnumMap<>(LoadoutSlot.class);
      JsonElement slotsElement = obj.get("slots");
      if (slotsElement != null && !slotsElement.isJsonObject()) {
         problems.add(path + ".slots: 必须是对象，键为 primary/secondary/melee/gadget1/gadget2/gadget3");
      } else if (slotsElement != null) {
         for (Map.Entry<String, JsonElement> entry : slotsElement.getAsJsonObject().entrySet()) {
            LoadoutSlot slot = LoadoutSlot.byId(entry.getKey());
            String slotPath = path + ".slots." + entry.getKey();
            if (slot == null) {
               problems.add(slotPath + ": 未知槽位（可用：primary/secondary/melee/gadget1/gadget2/gadget3）");
               continue;
            }

            if (!entry.getValue().isJsonObject()) {
               problems.add(slotPath + ": 必须是对象");
               continue;
            }

            slots.put(slot, readPool(entry.getValue().getAsJsonObject(), slotPath, problems));
         }
      }

      LoadoutPresetDef.ArmorSet armor = LoadoutPresetDef.ArmorSet.EMPTY;
      JsonElement armorElement = obj.get("armor");
      if (armorElement != null && armorElement.isJsonObject()) {
         JsonObject armorObj = armorElement.getAsJsonObject();
         armor = LoadoutPresetDef.ArmorSet.of(
            string(armorObj, "", "helmet", "head"),
            string(armorObj, "", "chest"),
            string(armorObj, "", "legs"),
            string(armorObj, "", "boots", "feet")
         );
      } else if (armorElement != null && !armorElement.isJsonNull()) {
         problems.add(path + ".armor: 必须是对象 {helmet, chest, legs, boots}");
      }

      return new FormationClassDef(id, name, description, icon, role, maxPlayers, maxPerSquad, slots, armor);
   }

   private static SlotPool readPool(JsonObject obj, String path, List<String> problems) {
      String defaultId = string(obj, "", "default", "default_option", "defaultOption");
      boolean optional = bool(obj, false, "optional");
      List<SlotOption> options = new ArrayList<>();
      JsonElement optionsElement = obj.get("options");
      if (optionsElement != null && !optionsElement.isJsonArray()) {
         problems.add(path + ".options: 必须是数组");
      } else if (optionsElement != null) {
         JsonArray array = optionsElement.getAsJsonArray();
         for (int i = 0; i < array.size(); i++) {
            JsonElement element = array.get(i);
            String optionPath = path + ".options[" + i + "]";
            if (element.isJsonPrimitive()) {
               // Shorthand: a bare item id string, id derived from it.
               String itemId = element.getAsString().trim();
               options.add(new SlotOption(deriveOptionId(itemId, options), itemId, "", 0, 1, null));
               continue;
            }

            if (!element.isJsonObject()) {
               problems.add(optionPath + ": 必须是对象或物品 ID 字符串");
               continue;
            }

            JsonObject optionObj = element.getAsJsonObject();
            String itemId = string(optionObj, "", "item", "item_id", "itemId");
            String id = string(optionObj, "", "id");
            if (id.isEmpty()) {
               id = deriveOptionId(itemId, options);
            }

            String label = string(optionObj, "", "label", "name");
            int ammo = integer(optionObj, 0, optionPath, problems, "ammo");
            int count = integer(optionObj, 1, optionPath, problems, "count");
            String nbt = string(optionObj, "", "nbt", "snbt");
            options.add(new SlotOption(id, itemId, label, ammo, count, nbt));
         }
      }

      return new SlotPool(options, defaultId, optional);
   }

   /**
    * Option ids default to the item path ({@code tacz:ak47} → {@code ak47}); a numeric suffix keeps
    * them unique when the same item appears twice (e.g. two attachment variants).
    */
   public static String deriveOptionId(String itemId, List<SlotOption> existing) {
      String base = itemId == null ? "" : itemId.trim();
      int colon = base.indexOf(':');
      if (colon >= 0) {
         base = base.substring(colon + 1);
      }

      base = base.replaceAll("[^A-Za-z0-9_.:-]", "_");
      if (base.isEmpty()) {
         base = "option";
      }

      if (base.length() > 56) {
         base = base.substring(0, 56);
      }

      String candidate = base;
      int suffix = 2;
      while (containsId(existing, candidate)) {
         candidate = base + "_" + suffix;
         suffix++;
      }

      return candidate;
   }

   private static boolean containsId(List<SlotOption> options, String id) {
      for (SlotOption option : options) {
         if (option.id().equals(id)) {
            return true;
         }
      }

      return false;
   }

   private static int color(JsonObject root, List<String> problems) {
      String text = string(root, "", "color");
      if (text.isEmpty()) {
         return FormationDef.DEFAULT_COLOR;
      }

      String hex = text.startsWith("#") ? text.substring(1) : text;
      if (!hex.matches("[0-9A-Fa-f]{6}")) {
         problems.add("color: 需为 6 位十六进制 RGB，例如 C0392B：" + text);
         return FormationDef.DEFAULT_COLOR;
      }

      return Integer.parseInt(hex, 16);
   }

   private static Set<Faction> sides(JsonObject root, List<String> problems) {
      Set<Faction> sides = EnumSet.noneOf(Faction.class);
      for (String value : stringList(root, "sides", problems)) {
         try {
            sides.add(Faction.valueOf(value.trim().toUpperCase(Locale.ROOT)));
         } catch (IllegalArgumentException e) {
            problems.add("sides: 未知阵营方 " + value + "（可用：ALPHA、BRAVO；突破模式 ALPHA 为进攻方）");
         }
      }

      return sides;
   }

   // ---- writing -------------------------------------------------------------------------

   private static JsonObject writeClass(FormationClassDef classDef) {
      JsonObject obj = new JsonObject();
      obj.addProperty("id", classDef.id());
      obj.addProperty("name", classDef.name());
      obj.addProperty("description", classDef.description());
      obj.addProperty("role", classDef.role().id());
      obj.addProperty("icon", classDef.icon());
      obj.addProperty("max_players", classDef.maxPlayers());
      obj.addProperty("max_per_squad", classDef.maxPerSquad());
      LoadoutPresetDef.ArmorSet armor = classDef.armor();
      JsonObject armorObj = new JsonObject();
      armorObj.addProperty("helmet", nz(armor.helmet()));
      armorObj.addProperty("chest", nz(armor.chest()));
      armorObj.addProperty("legs", nz(armor.legs()));
      armorObj.addProperty("boots", nz(armor.boots()));
      obj.add("armor", armorObj);
      JsonObject slots = new JsonObject();
      for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
         SlotPool pool = classDef.slots().get(slot);
         if (pool != null) {
            slots.add(slot.id(), writePool(pool));
         }
      }

      obj.add("slots", slots);
      return obj;
   }

   private static JsonObject writePool(SlotPool pool) {
      JsonObject obj = new JsonObject();
      obj.addProperty("default", pool.defaultOptionId());
      obj.addProperty("optional", pool.optional());
      JsonArray options = new JsonArray();
      for (SlotOption option : pool.options()) {
         JsonObject optionObj = new JsonObject();
         optionObj.addProperty("id", option.id());
         optionObj.addProperty("item", option.itemId());
         if (!option.label().isEmpty()) {
            optionObj.addProperty("label", option.label());
         }

         if (option.ammo() != 0) {
            optionObj.addProperty("ammo", option.ammo());
         }

         if (option.count() != 1) {
            optionObj.addProperty("count", option.count());
         }

         if (option.nbt() != null) {
            optionObj.addProperty("nbt", option.nbt());
         }

         options.add(optionObj);
      }

      obj.add("options", options);
      return obj;
   }

   // ---- small JSON helpers --------------------------------------------------------------

   private static String string(JsonObject obj, String fallback, String... keys) {
      String raw = rawString(obj, keys);
      return raw == null ? fallback : raw.trim();
   }

   /** Untrimmed string value: {@code faction_id} is compared exactly, as in Espetro. */
   @Nullable
   private static String rawString(JsonObject obj, String... keys) {
      for (String key : keys) {
         JsonElement element = obj.get(key);
         if (element != null && element.isJsonPrimitive()) {
            return element.getAsString();
         }
      }

      return null;
   }

   private static int integer(JsonObject obj, int fallback, String path, List<String> problems, String... keys) {
      for (String key : keys) {
         JsonElement element = obj.get(key);
         if (element == null || element.isJsonNull()) {
            continue;
         }

         if (element.isJsonPrimitive() && ((JsonPrimitive)element).isNumber()) {
            double value = element.getAsDouble();
            if (value == Math.rint(value)) {
               return (int)value;
            }
         }

         problems.add(path + "." + key + ": 必须是整数");
         return fallback;
      }

      return fallback;
   }

   private static boolean bool(JsonObject obj, boolean fallback, String key) {
      JsonElement element = obj.get(key);
      return element != null && element.isJsonPrimitive() && ((JsonPrimitive)element).isBoolean() ? element.getAsBoolean() : fallback;
   }

   private static List<String> stringList(JsonObject obj, String key, List<String> problems) {
      JsonElement element = obj.get(key);
      List<String> out = new ArrayList<>();
      if (element == null || element.isJsonNull()) {
         return out;
      }

      if (!element.isJsonArray()) {
         problems.add(key + ": 必须是字符串数组");
         return out;
      }

      for (JsonElement item : element.getAsJsonArray()) {
         if (item.isJsonPrimitive()) {
            String value = item.getAsString().trim();
            if (!value.isEmpty()) {
               out.add(value);
            }
         } else {
            problems.add(key + ": 只能包含字符串");
         }
      }

      return out;
   }

   private static JsonArray stringArray(Set<String> values) {
      JsonArray array = new JsonArray();
      for (String value : values) {
         array.add(value);
      }

      return array;
   }

   private static String nz(@Nullable String value) {
      return value == null ? "" : value;
   }

   private static List<String> dedupe(List<String> problems) {
      return List.copyOf(new LinkedHashSet<>(problems));
   }
}
