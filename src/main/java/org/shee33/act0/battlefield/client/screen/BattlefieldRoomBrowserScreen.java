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
      super(Component.m_237113_("对局浏览器"));
   }

   protected void m_7856_() {
      this.pollTicks = 0;
      requestRoomList();
   }

   public void onRoomsUpdated() {
      this.animator.onRoomsUpdated();
   }

   public void m_86600_() {
      if (++this.pollTicks >= 40) {
         this.pollTicks = 0;
         requestRoomList();
      }
   }

   public void m_88315_(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      this.animator.render(gg, this.f_96547_, this.f_96543_, this.f_96544_, mouseX, mouseY);
      BattlefieldRoomBrowserAnimator.RoomActionRequest action = this.animator.pollPendingAction();
      if (action != null) {
         this.dispatch(action);
      }
   }

   private void dispatch(BattlefieldRoomBrowserAnimator.RoomActionRequest action) {
      LocalPlayer player = Minecraft.m_91087_().f_91074_;
      if (player == null) {
         this.m_7379_();
      } else {
         boolean breakthrough = action.breakthrough();

         String command = switch (action.action()) {
            case JOIN -> (breakthrough ? "aew1 breakthrough quickjoin" : "aew1 quickjoin") + " \"" + action.roomKey() + "\"";
            case LEAVE -> breakthrough ? "aew1 breakthrough leave" : "aew1 leave";
         };
         player.f_108617_.m_246623_(command);
         if (action.closesBrowser()) {
            this.m_7379_();
         }
      }
   }

   private static void requestRoomList() {
      BattlefieldNetwork.CHANNEL.sendToServer(new RequestBattlefieldRoomListPacket());
   }

   public boolean m_6375_(double mouseX, double mouseY, int button) {
      return button == 0 && this.animator.handleClick(mouseX, mouseY) ? true : super.m_6375_(mouseX, mouseY, button);
   }

   public boolean m_6050_(double mouseX, double mouseY, double delta) {
      return this.animator.isInListRegion(mouseX, mouseY) && this.animator.handleScroll(delta) ? true : super.m_6050_(mouseX, mouseY, delta);
   }

   public boolean m_7043_() {
      return false;
   }
}
