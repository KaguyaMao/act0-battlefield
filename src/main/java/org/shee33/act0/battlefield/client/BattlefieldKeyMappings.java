package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "act0_battlefield", bus = Bus.MOD, value = Dist.CLIENT)
public final class BattlefieldKeyMappings {
   public static final KeyMapping OPEN_MENU = new KeyMapping("key.act0_battlefield.open_menu", Type.KEYSYM, 66, "key.categories.act0_battlefield");
   public static final KeyMapping SPOT_ENEMY = new KeyMapping("key.act0_battlefield.spot_enemy", Type.KEYSYM, 81, "key.categories.act0_battlefield");
   public static final KeyMapping SPECTATE_NEXT = new KeyMapping("key.act0_battlefield.spectate_next", Type.KEYSYM, 86, "key.categories.act0_battlefield");
   public static final KeyMapping MARK_PING = new KeyMapping("key.act0_battlefield.mark_ping", Type.KEYSYM, 88, "key.categories.act0_battlefield");
   public static final KeyMapping REVIVE = new KeyMapping("key.act0_battlefield.revive", Type.KEYSYM, 70, "key.categories.act0_battlefield");

   private BattlefieldKeyMappings() {
   }

   @SubscribeEvent
   public static void registerKeys(RegisterKeyMappingsEvent event) {
      event.register(OPEN_MENU);
      event.register(SPOT_ENEMY);
      event.register(SPECTATE_NEXT);
      event.register(REVIVE);
      event.register(MARK_PING);
   }
}
