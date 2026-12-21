package org.shee33.act0.battlefield.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class Aew1Command {
   public static final String ROOT = "aew1";
   public static final String CMD_LEAVE = "aew1 leave";
   public static final String CMD_QUICKJOIN = "aew1 quickjoin";
   public static final String CMD_SUICIDE = "aew1 suicide";
   public static final String CMD_BREAKTHROUGH_LEAVE = "aew1 breakthrough leave";
   public static final String CMD_BREAKTHROUGH_QUICKJOIN = "aew1 breakthrough quickjoin";

   private Aew1Command() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("aew1");
      BattlefieldCommand.attachTo(root);
      root.then(BreakthroughCommand.tree());
      LoadoutCommand.attachTo(root);
      FormationCommand.attachTo(root);
      MapManageCommand.attachTo(root);
      dispatcher.register(root);
   }
}
