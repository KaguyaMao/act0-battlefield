package org.shee33.act0.battlefield.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.shee33.act0.battlefield.client.BattlefieldRoomBrowserAnimator;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.RequestBattlefieldRoomListPacket;

public final class BattlefieldRoomBrowserScreen extends Screen {
   private static final int POLL_INTERVAL_TICKS = 40;
   private final BattlefieldRoomBrowserAnimator animator = new BattlefieldRoomBrowserAnimator();
   private int pollTicks;

   public BattlefieldRoomBrowserScreen() {
      super(Component.literal("对局浏览器"));
   }

   protected void init() {
      this.pollTicks = 0;
      requestRoomList();
   }

   public void onRoomsUpdated() {
      this.animator.onRoomsUpdated();
   }

   public void tick() {
      if (++this.pollTicks >= 40) {
         this.pollTicks = 0;
         requestRoomList();
      }
   }

   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      this.animator.render(gg, this.font, this.width, this.height, mouseX, mouseY);
      BattlefieldRoomBrowserAnimator.RoomActionRequest action = this.animator.pollPendingAction();
      if (action != null) {
         this.dispatch(action);
      }
   }

   private void dispatch(BattlefieldRoomBrowserAnimator.RoomActionRequest action) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player == null) {
         this.onClose();
      } else {
         boolean breakthrough = action.breakthrough();

         String command = switch (action.action()) {
            case JOIN -> (breakthrough ? "aew1 breakthrough quickjoin" : "aew1 quickjoin") + " \"" + action.roomKey() + "\"";
            case LEAVE -> breakthrough ? "aew1 breakthrough leave" : "aew1 leave";
         };
         player.connection.sendCommand(command);
         if (action.closesBrowser()) {
            this.onClose();
         }
      }
   }

   private static void requestRoomList() {
      BattlefieldNetwork.CHANNEL.sendToServer(new RequestBattlefieldRoomListPacket());
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      return button == 0 && this.animator.handleClick(mouseX, mouseY) ? true : super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
      return this.animator.isInListRegion(mouseX, mouseY) && this.animator.handleScroll(delta) ? true : super.mouseScrolled(mouseX, mouseY, delta);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
