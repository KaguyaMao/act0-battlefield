package org.shee33.act0.battlefield.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.shee33.act0.battlefield.client.screen.BattlefieldLoadoutScreen;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.DeployStatusDto;
import org.shee33.act0.battlefield.network.SquadActionPacket;

public final class BattlefieldPauseScreen extends Screen {
   private static final int DEFER_MS = 460;
   private final BattlefieldPauseAnimator animator = new BattlefieldPauseAnimator(Tween.now(), isInBattlefield());
   @Nullable
   private BattlefieldPauseAnimator.Item deferred;
   private long deferredAtMs;
   private boolean enterHeld;

   public BattlefieldPauseScreen() {
      super(Component.m_237113_("暂停"));
   }

   public void m_88315_(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      long now = Tween.now();
      this.animator.render(gg, this.f_96547_, this.f_96543_, this.f_96544_, mouseX, mouseY, now);
      BattlefieldPauseAnimator.Item item = this.animator.pollPendingItem();
      if (item != null) {
         this.dispatch(item, now);
      }

      if (this.deferred != null && now >= this.deferredAtMs) {
         BattlefieldPauseAnimator.Item run = this.deferred;
         this.deferred = null;
         this.execute(run);
      } else {
         if (this.animator.isClosing() && now >= this.animator.closeDoneAt()) {
            Minecraft mc = Minecraft.m_91087_();
            mc.m_91152_(null);
         }
      }
   }

   private void dispatch(BattlefieldPauseAnimator.Item item, long now) {
      switch (item) {
         case RESUME:
            this.animator.beginClose(now);
            break;
         case SETTINGS:
            Minecraft mc = Minecraft.m_91087_();
            mc.m_91152_(new OptionsScreen(this, mc.f_91066_));
            break;
         case LEAVE_MATCH:
         case QUIT_GAME:
            this.deferred = item;
            this.deferredAtMs = now + 460L;
            break;
         case LOADOUT:
            Minecraft.m_91087_().m_91152_(new BattlefieldLoadoutScreen());
         case SQUAD:
      }
   }

   private void execute(BattlefieldPauseAnimator.Item item) {
      Minecraft mc = Minecraft.m_91087_();
      if (item == BattlefieldPauseAnimator.Item.LEAVE_MATCH) {
         LocalPlayer player = mc.f_91074_;
         if (player != null) {
            player.f_108617_.m_246623_("aew1 leave");
         }

         mc.m_91152_(null);
      } else {
         ClientLevel level = mc.f_91073_;
         if (level != null) {
            level.m_7462_();
         }

         mc.m_91399_();
         mc.m_91395_();
      }
   }

   private void fireSquadAction(PauseSquadPanel.Request request, long now) {
      BattlefieldNetwork.CHANNEL.sendToServer(new SquadActionPacket(request.kind(), request.targetSquadId()));
      this.animator.toast(request.toast(), now);
   }

   public void m_94757_(double mouseX, double mouseY) {
      this.animator.onMouseMoved(mouseX, mouseY, Tween.now());
   }

   public boolean m_6375_(double mouseX, double mouseY, int button) {
      if (button == 0 && !this.animator.isClosing()) {
         long now = Tween.now();
         if (this.animator.insideSub(mouseX, this.f_96543_)) {
            PauseSquadPanel.Request request = this.animator.clickSub(mouseX, mouseY, now);
            if (request != null) {
               this.fireSquadAction(request, now);
            }

            return true;
         } else {
            int index = this.animator.itemAt(mouseX, mouseY);
            if (index < 0) {
               return super.m_6375_(mouseX, mouseY, button);
            }

            this.animator.setFocus(index, now);
            BattlefieldPauseAnimator.Item item = this.animator.itemOf(index);
            if (item.hold) {
               this.animator.beginHold(index, now);
            } else {
               this.animator.activate(item, now);
            }

            return true;
         }
      } else {
         return super.m_6375_(mouseX, mouseY, button);
      }
   }

   public boolean m_6348_(double mouseX, double mouseY, int button) {
      if (button == 0 && this.animator.isHolding()) {
         this.animator.cancelHold(Tween.now());
         return true;
      } else {
         return super.m_6348_(mouseX, mouseY, button);
      }
   }

   public boolean m_7979_(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (button == 0 && this.animator.isHolding() && this.animator.itemAt(mouseX, mouseY) != this.animator.holdingIndex()) {
         this.animator.cancelHold(Tween.now());
      }

      return super.m_7979_(mouseX, mouseY, button, dragX, dragY);
   }

   public boolean m_7933_(int keyCode, int scanCode, int modifiers) {
      long now = Tween.now();
      if (keyCode == 256) {
         if (!this.animator.collapseSub(now)) {
            this.animator.beginClose(now);
         }

         return true;
      } else {
         if (keyCode == 265 || keyCode == 87) {
            this.animator.setFocus(this.animator.focusIndex() - 1, now);
            return true;
         }

         if (keyCode == 264 || keyCode == 83) {
            this.animator.setFocus(this.animator.focusIndex() + 1, now);
            return true;
         }

         if (keyCode != 257 && keyCode != 335 && keyCode != 32) {
            return super.m_7933_(keyCode, scanCode, modifiers);
         }

         BattlefieldPauseAnimator.Item item = this.animator.focusedItem();
         if (item.hold) {
            if (!this.enterHeld) {
               this.enterHeld = true;
               this.animator.beginHold(this.animator.focusIndex(), now);
            }
         } else {
            this.animator.activate(item, now);
         }

         return true;
      }
   }

   public boolean m_7920_(int keyCode, int scanCode, int modifiers) {
      if (keyCode != 257 && keyCode != 335 && keyCode != 32) {
         return super.m_7920_(keyCode, scanCode, modifiers);
      }

      this.enterHeld = false;
      this.animator.cancelHold(Tween.now());
      return true;
   }

   public boolean m_6913_() {
      return false;
   }

   public boolean m_7043_() {
      return false;
   }

   static boolean isInBattlefield() {
      if (ClientBattleHud.isShown()) {
         return true;
      }

      DeployStatusDto deploy = ClientDeployStatus.status();
      return deploy != null && deploy.active();
   }
}
