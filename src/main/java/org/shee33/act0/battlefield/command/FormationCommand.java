package org.shee33.act0.battlefield.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.formation.FormationClassDef;
import org.shee33.act0.battlefield.formation.FormationDef;
import org.shee33.act0.battlefield.formation.FormationLifecycle;
import org.shee33.act0.battlefield.formation.FormationRegistry;
import org.shee33.act0.battlefield.editor.FormationEditorService;
import org.shee33.act0.battlefield.match.MatchFormationSession;

/**
 * {@code /aew1 formation ...}: admin commands for the formation registry and running votes.
 * {@code editor} opens the graphical editor for every field; the other commands cover listing,
 * reloading the JSON directory, deleting, migrating a map's legacy presets and skipping a vote
 * stage. Delete and import share their implementation with the editor.
 */
public final class FormationCommand {
   private static final SuggestionProvider<CommandSourceStack> FACTIONS = (c, b) -> SharedSuggestionProvider.suggest(new String[]{"ALPHA", "BRAVO"}, b);
   private static final SuggestionProvider<CommandSourceStack> FORMATION_IDS = (c, b) -> {
      FormationRegistry registry = FormationRegistry.get();
      return registry == null ? b.buildFuture() : SharedSuggestionProvider.suggest(registry.all().stream().map(FormationDef::id), b);
   };

   private FormationCommand() {
   }

   public static void attachTo(LiteralArgumentBuilder<CommandSourceStack> root) {
      root.then(tree());
   }

   static LiteralArgumentBuilder<CommandSourceStack> tree() {
      LiteralArgumentBuilder<CommandSourceStack> formation = Commands.literal("formation");
      formation.requires(source -> source.hasPermission(2));
      formation.then(Commands.literal("list").executes(FormationCommand::list));
      formation.then(Commands.literal("reload").executes(FormationCommand::reload));
      formation.then(Commands.literal("skip").executes(FormationCommand::skip));
      formation.then(Commands.literal("editor").executes(FormationCommand::editor));
      formation.then(
         Commands.literal("delete").then(Commands.argument("id", StringArgumentType.word()).suggests(FORMATION_IDS).executes(FormationCommand::delete))
      );
      formation.then(
         Commands.literal("import-legacy")
            .then(
               Commands.argument("faction", StringArgumentType.word())
                  .suggests(FACTIONS)
                  .then(Commands.argument("id", StringArgumentType.word()).executes(FormationCommand::importLegacy))
            )
      );
      return formation;
   }

   private static FormationRegistry registryOrFail(CommandContext<CommandSourceStack> c) {
      FormationRegistry registry = FormationRegistry.get();
      if (registry == null) {
         BattlefieldCommand.feedback(c, "§c编制库尚未加载。");
      }

      return registry;
   }

   private static int list(CommandContext<CommandSourceStack> c) {
      FormationRegistry registry = registryOrFail(c);
      if (registry == null) {
         return 0;
      }

      BattlefieldCommand.feedback(c, "§6编制库（" + registry.all().size() + "）：§7" + registry.directory());
      for (FormationDef def : registry.all()) {
         StringBuilder classes = new StringBuilder();
         for (FormationClassDef classDef : def.classes()) {
            if (!classes.isEmpty()) {
               classes.append("、");
            }

            classes.append(classDef.name());
         }

         String maps = def.maps().isEmpty() ? "全部地图" : String.join(",", def.maps());
         String sides = def.sides().size() == Faction.values().length ? "双方" : def.sides().toString();
         BattlefieldCommand.feedback(
            c, "§e" + def.id() + " §f" + def.name() + " §7[" + def.factionId() + "] " + sides + " · " + maps + " · 兵种：" + classes
         );
      }

      for (Map.Entry<String, List<String>> entry : registry.rejected().entrySet()) {
         BattlefieldCommand.feedback(c, "§c[编制拒载] " + entry.getKey() + "：" + String.join("；", entry.getValue()));
      }

      return registry.all().size();
   }

   private static int reload(CommandContext<CommandSourceStack> c) {
      FormationRegistry registry = registryOrFail(c);
      if (registry == null) {
         return 0;
      }

      registry.reload();
      FormationLifecycle.logState(registry);
      BattlefieldCommand.feedback(
         c, "§a已重载编制：" + registry.all().size() + " 个可用，" + registry.rejected().size() + " 个拒载。进行中的对局沿用原编制。"
      );
      for (Map.Entry<String, List<String>> entry : registry.rejected().entrySet()) {
         BattlefieldCommand.feedback(c, "§c[编制拒载] " + entry.getKey() + "：" + String.join("；", entry.getValue()));
      }

      return registry.all().size();
   }

   private static int delete(CommandContext<CommandSourceStack> c) {
      FormationRegistry registry = registryOrFail(c);
      if (registry == null) {
         return 0;
      }

      return report(c, FormationEditorService.delete(registry, StringArgumentType.getString(c, "id")));
   }

   /** Opens the graphical editor for the executing operator. */
   private static int editor(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      FormationEditorService.open(c.getSource().getPlayerOrException());
      return 1;
   }

   private static int report(CommandContext<CommandSourceStack> c, FormationEditorService.Outcome outcome) {
      BattlefieldCommand.feedback(c, (outcome.ok() ? "§a" : "§c") + outcome.message());
      for (String problem : outcome.problems()) {
         BattlefieldCommand.feedback(c, "§c- " + problem);
      }

      return outcome.ok() ? 1 : 0;
   }

   /** Skips the current vote/reveal stage of the match the executing player is in. */
   private static int skip(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerPlayer player = c.getSource().getPlayerOrException();
      MatchFormationSession session = MatchFormationSession.forPlayer(player.getUUID());
      if (session == null || !session.isSelecting()) {
         BattlefieldCommand.feedback(c, "§c你所在的对局没有进行中的编制投票。");
         return 0;
      }

      session.skipStage();
      BattlefieldCommand.feedback(c, "§a已跳过当前编制阶段。");
      return 1;
   }

   /** Converts the current map's presets of one side into a new formation (see the editor service). */
   private static int importLegacy(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      ServerLevel level = c.getSource().getPlayerOrException().serverLevel();
      String side = StringArgumentType.getString(c, "faction");
      String id = StringArgumentType.getString(c, "id");
      return report(c, FormationEditorService.importLegacy(level, side, id));
   }
}
