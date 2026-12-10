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
         Component base = (Component)(current != null ? current : Component.m_237113_(bot.m_36316_().getName()));
         event.setDisplayName(Component.m_237119_().m_7220_(base).m_7220_(Component.m_237113_(" [BOT]").m_130940_(ChatFormatting.DARK_GRAY)));
      }
   }
}
