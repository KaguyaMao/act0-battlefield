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
import org.shee33.act0.battlefield.client.screen.FormationCustomizeScreen;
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
      super(Component.literal("暂停"));
   }

   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      long now = Tween.now();
      this.animator.render(gg, this.font, this.width, this.height, mouseX, mouseY, now);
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
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(null);
         }
      }
   }

   private void dispatch(BattlefieldPauseAnimator.Item item, long now) {
      switch (item) {
         case RESUME:
            this.animator.beginClose(now);
            break;
         case SETTINGS:
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new OptionsScreen(this, mc.options));
            break;
         case LEAVE_MATCH:
         case QUIT_GAME:
            this.deferred = item;
            this.deferredAtMs = now + 460L;
            break;
         case LOADOUT:
            // Formation matches customize per class and slot; otherwise the map preset screen.
            if (ClientFormationLoadout.current() != null) {
               Minecraft.getInstance().setScreen(new FormationCustomizeScreen(null, null, null));
            } else {
               Minecraft.getInstance().setScreen(new BattlefieldLoadoutScreen());
            }

         case SQUAD:
      }
   }

   private void execute(BattlefieldPauseAnimator.Item item) {
      Minecraft mc = Minecraft.getInstance();
      if (item == BattlefieldPauseAnimator.Item.LEAVE_MATCH) {
         LocalPlayer player = mc.player;
         if (player != null) {
            player.connection.sendCommand("aew1 leave");
         }

         mc.setScreen(null);
      } else {
         ClientLevel level = mc.level;
         if (level != null) {
            level.disconnect();
         }

         mc.clearLevel();
         mc.stop();
      }
   }

   private void fireSquadAction(PauseSquadPanel.Request request, long now) {
      BattlefieldNetwork.CHANNEL.sendToServer(new SquadActionPacket(request.kind(), request.targetSquadId()));
      this.animator.toast(request.toast(), now);
   }

   public void mouseMoved(double mouseX, double mouseY) {
      this.animator.onMouseMoved(mouseX, mouseY, Tween.now());
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && !this.animator.isClosing()) {
         long now = Tween.now();
         if (this.animator.insideSub(mouseX, this.width)) {
            PauseSquadPanel.Request request = this.animator.clickSub(mouseX, mouseY, now);
            if (request != null) {
               this.fireSquadAction(request, now);
            }

            return true;
         } else {
            int index = this.animator.itemAt(mouseX, mouseY);
            if (index < 0) {
               return super.mouseClicked(mouseX, mouseY, button);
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
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0 && this.animator.isHolding()) {
         this.animator.cancelHold(Tween.now());
         return true;
      } else {
         return super.mouseReleased(mouseX, mouseY, button);
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (button == 0 && this.animator.isHolding() && this.animator.itemAt(mouseX, mouseY) != this.animator.holdingIndex()) {
         this.animator.cancelHold(Tween.now());
      }

      return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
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
            return super.keyPressed(keyCode, scanCode, modifiers);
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

   public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
      if (keyCode != 257 && keyCode != 335 && keyCode != 32) {
         return super.keyReleased(keyCode, scanCode, modifiers);
      }

      this.enterHeld = false;
      this.animator.cancelHold(Tween.now());
      return true;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean isPauseScreen() {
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
