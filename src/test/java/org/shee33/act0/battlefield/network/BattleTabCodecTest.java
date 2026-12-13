package org.shee33.act0.battlefield.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class BattleTabCodecTest {
   private static TabEntryDto row(String name, int kills, int deaths, int score) {
      return new TabEntryDto(name, 1, kills, deaths, 42, 0, 2, score, 3);
   }

   @Test
   void tabRoundTripsIncludingNoTicketsMarker() {
      BattleTabDto tab = new BattleTabDto(
         2, 180, -1, "进攻方", "防守方", List.of(row("a", 3, 1, 450)), List.of(row("b", 0, 2, 100)), "突破", "海岸要塞"
      );
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
      tab.encode(buf);
      assertEquals(tab, BattleTabDto.decode(buf));
      assertEquals(0, buf.readableBytes());
   }

   @Test
   void scoreboardOrdersByScoreThenKillsThenDeathsThenName() {
      List<TabEntryDto> rows = new ArrayList<>(List.of(row("d", 9, 0, 100), row("c", 1, 5, 300), row("b", 2, 4, 300), row("a", 2, 1, 300)));
      rows.sort(TabEntryDto.BY_SCORE);
      assertEquals(List.of("a", "b", "c", "d"), rows.stream().map(TabEntryDto::name).toList());
   }

   @Test
   void resultRoundTripsWithLabelsAndBestSquadScore() {
      BattleResultDto result = new BattleResultDto(
         1, 2, 120, 0, "甲", "乙", 4, 2, List.of(row("a", 4, 2, 600), row("b", 1, 3, 150)), "a", 95, "第2小队", 750, 812, 0, 0, "征服", "雪原"
      );
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
      result.encode(buf);
      assertEquals(result, BattleResultDto.decode(buf));
      assertEquals(0, buf.readableBytes());
   }
}
