package org.shee33.act0.battlefield.bot.mc;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.entity.player.PlayerEvent.TabListNameFormat;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class BotTabListMarker {
   public static final BotTabListMarker INSTANCE = new BotTabListMarker();

   private BotTabListMarker() {
   }

   @SubscribeEvent
   public void onTabListNameFormat(TabListNameFormat event) {
      if (event.getEntity() instanceof BotPlayer bot) {
         Component current = event.getDisplayName();
         Component base = (Component)(current != null ? current : Component.literal(bot.getGameProfile().getName()));
         event.setDisplayName(Component.empty().append(base).append(Component.literal(" [BOT]").withStyle(ChatFormatting.DARK_GRAY)));
      }
   }
}
