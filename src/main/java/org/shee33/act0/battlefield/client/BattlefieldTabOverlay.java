package org.shee33.act0.battlefield.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.shee33.act0.battlefield.client.screen.PixelTheme;
import org.shee33.act0.battlefield.network.BattleTabDto;
import org.shee33.act0.battlefield.network.TabEntryDto;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.FORGE, value = Dist.CLIENT)
public final class BattlefieldTabOverlay {
   private static final int BLUE = -11890471;
   private static final int RED = -2536886;
   private static final int WHITE = -1118482;
   private static final int DIM = -6248272;
   private static final int BG = -871756784;
   private static final int PANEL = -1156311008;

   private BattlefieldTabOverlay() {
   }

   @SubscribeEvent
   public static void onRenderOverlayPre(Pre event) {
      if (ClientBattleTab.isShown() && event.getOverlay() == VanillaGuiOverlay.PLAYER_LIST.type()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post event) {
      BattleTabDto tab = ClientBattleTab.tab();
      Minecraft mc = Minecraft.m_91087_();
      if (ClientBattleTab.isShown() && tab != null && mc.f_91074_ != null && mc.f_91066_.f_92099_.m_90857_()) {
         GuiGraphics gg = event.getGuiGraphics();
         Font font = mc.f_91062_;
         int scrimAlpha = (int)(ClientTabFocus.dim() * 102.0F);
         if (scrimAlpha > 0) {
            gg.m_280509_(0, 0, gg.m_280182_(), gg.m_280206_(), scrimAlpha << 24 | 329482);
         }

         int w = Math.min(520, gg.m_280182_() - 40);
         int x = (gg.m_280182_() - w) / 2;
         int y = 72;
         int colGap = 8;
         int colW = (w - colGap) / 2;
         int rows = Math.max(tab.alpha().size(), tab.bravo().size());
         int h = 40 + Math.max(6, rows) * 13 + 16;
         gg.m_280509_(x - 6, y - 6, x + w + 6, y + h + 6, -871756784);
         String title = "大战场";
         gg.m_280056_(font, title, x + w / 2 - font.m_92895_(title) / 2, y, -1118482, false);
         String tickets = "§b" + tab.alphaTickets() + " §7- §c" + tab.bravoTickets();
         gg.m_280056_(font, tickets, x + w / 2 - font.m_92895_(tickets) / 2, y + 12, -1118482, false);
         renderTeam(gg, font, x, y + 30, colW, tab.alphaName(), -11890471, tab.alpha(), tab.myFaction() == 1);
         renderTeam(gg, font, x + colW + colGap, y + 30, colW, tab.bravoName(), -2536886, tab.bravo(), tab.myFaction() == 2);
      }
   }

   private static void renderTeam(GuiGraphics gg, Font font, int x, int y, int w, String name, int color, List<TabEntryDto> entries, boolean mine) {
      int h = 22 + Math.max(6, entries.size()) * 13;
      gg.m_280509_(x, y, x + w, y + h, -1156311008);
      gg.m_280509_(x, y, x + w, y + 2, color);
      String prefix = mine ? "● " : "";
      String suffix = "  " + entries.size() + "人";
      int nameAvail = w - 68 - 6 - font.m_92895_(prefix) - font.m_92895_(suffix);
      gg.m_280056_(font, prefix + PixelTheme.fit(font, name, nameAvail) + suffix, x + 6, y + 7, color, false);
      gg.m_280056_(font, "K", x + w - 68, y + 7, -6248272, false);
      gg.m_280056_(font, "D", x + w - 48, y + 7, -6248272, false);
      gg.m_280056_(font, "ms", x + w - 30, y + 7, -6248272, false);
      int cy = y + 22;

      for (TabEntryDto e : entries) {
         String sq = e.squad() > 0 ? "§7" + e.squad() + " " : "";
         String n = trim(font, sq + e.name(), w - 94);
         int nameColor = e.state() == 0 ? -1118482 : -6248272;
         String state = e.state() == 3 ? " §4倒地" : (e.state() == 1 ? " §8部署" : (e.state() == 2 ? " §8离线" : ""));
         gg.m_280056_(font, n + state, x + 6, cy + 2, nameColor, false);
         gg.m_280056_(font, Integer.toString(e.kills()), x + w - 68, cy + 2, -1118482, false);
         gg.m_280056_(font, Integer.toString(e.deaths()), x + w - 48, cy + 2, -1118482, false);
         gg.m_280056_(font, e.ping() < 0 ? "-" : Integer.toString(e.ping()), x + w - 30, cy + 2, -6248272, false);
         cy += 13;
      }
   }

   private static String trim(Font font, String s, int maxW) {
      if (font.m_92895_(s) <= maxW) {
         return s;
      }

      String out = s;

      while (out.length() > 1 && font.m_92895_(out + "…") > maxW) {
         out = out.substring(0, out.length() - 1);
      }

      return out + "…";
   }
}
