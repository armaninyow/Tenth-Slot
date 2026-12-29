package com.armaninyow.tenthslot.mixin;

import com.armaninyow.tenthslot.SmoothScrollCompat;
import com.armaninyow.tenthslot.TenthSlot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Hud.class)
public class InGameHudMixin {

	private static final Identifier HOTBAR_SPRITE =
		Identifier.withDefaultNamespace("hud/hotbar");
	private static final Identifier HOTBAR_SELECTION_SPRITE =
		Identifier.withDefaultNamespace("hud/hotbar_selection");
	private static final Identifier HOTBAR_OFFHAND_LEFT_SPRITE =
		Identifier.withDefaultNamespace("hud/hotbar_offhand_left");
	private static final Identifier HOTBAR_OFFHAND_RIGHT_SPRITE =
		Identifier.withDefaultNamespace("hud/hotbar_offhand_right");
	private static final Identifier BARRIER_TEXTURE =
		Identifier.withDefaultNamespace("textures/item/barrier.png");
	private static final int BARRIER_SIZE = 16;
	private static final Identifier HOTBAR_SELECTION_TEXTURE =
		Identifier.withDefaultNamespace("textures/gui/sprites/hud/hotbar_selection.png");
	private static final boolean RAISED_LOADED = FabricLoader.getInstance().isModLoaded("raised");

	@Inject(
		at = @At("HEAD"),
		method = "extractItemHotbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
		cancellable = true
	)
	private void onExtractItemHotbar(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) return;

		int selected = ((InventoryAccessor) client.player.getInventory()).tenthslot$getSelected();
		if (selected != TenthSlot.TENTH_SLOT_INDEX) return;

		ci.cancel();

		DeltaTracker deltaTracker = client.getDeltaTracker();

		net.minecraft.world.entity.player.Player player =
			client.getCameraEntity() instanceof net.minecraft.world.entity.player.Player p ? p : null;
		if (player == null) return;

		net.minecraft.world.item.ItemStack offhand = player.getOffhandItem();
		net.minecraft.world.entity.HumanoidArm humanoidArm = player.getMainArm().getOpposite();
		int i = guiGraphics.guiWidth() / 2;
		int screenH = guiGraphics.guiHeight();

		guiGraphics.blitSprite(GuiPipeline.TEXTURED, HOTBAR_SPRITE, i - 91, screenH - 22, 182, 22);

		if (!offhand.isEmpty()) {
			if (humanoidArm == HumanoidArm.LEFT) {
				guiGraphics.blitSprite(GuiPipeline.TEXTURED, HOTBAR_OFFHAND_LEFT_SPRITE, i - 91 - 29, screenH - 23, 29, 24);
			} else {
				guiGraphics.blitSprite(GuiPipeline.TEXTURED, HOTBAR_OFFHAND_RIGHT_SPRITE, i + 91, screenH - 23, 29, 24);
			}
		}

		drawTenthSlot(guiGraphics, client, player, i, screenH);

		int l = 1;
		for (int m = 0; m < 9; m++) {
			int x = i - 90 + m * 20 + 2;
			int y = screenH - 16 - 3;
			renderSlotItem(guiGraphics, deltaTracker, player,
				x, y, ((InventoryAccessor) player.getInventory()).tenthslot$getItems().get(m), l++);
		}

		if (!offhand.isEmpty()) {
			int y = screenH - 16 - 3;
			if (humanoidArm == HumanoidArm.LEFT) {
				renderSlotItem(guiGraphics, deltaTracker, player, i - 91 - 26, y, offhand, l++);
			} else {
				renderSlotItem(guiGraphics, deltaTracker, player, i + 91 + 10, y, offhand, l++);
			}
		}

	}

	@WrapOperation(
		method = "extractItemHotbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
		at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V")
	)
	private void wrapHotbarSelector(GuiGraphicsExtractor guiGraphics, GuiPipeline pipeline, Identifier sprite,
	                                int x, int y, int width, int height, Operation<Void> operation) {
		Minecraft client = Minecraft.getInstance();
		if (client.getCameraEntity() instanceof net.minecraft.world.entity.player.Player player && useSmoothSelector(player)) {
			drawTenthSlot(guiGraphics, client, player, guiGraphics.guiWidth() / 2, guiGraphics.guiHeight());
		} else {
			operation.call(guiGraphics, pipeline, sprite, x, y, width, height);
		}
	}

	@Inject(
		at = @At("TAIL"),
		method = "extractItemHotbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"
	)
	private void onExtractItemHotbarTail(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null) return;

		if (client.gameMode.getPlayerMode() == GameType.SPECTATOR) return;

		if (((InventoryAccessor) client.player.getInventory()).tenthslot$getSelected() == TenthSlot.TENTH_SLOT_INDEX) return;

		net.minecraft.world.entity.player.Player player =
			client.getCameraEntity() instanceof net.minecraft.world.entity.player.Player p ? p : null;
		if (player == null || useSmoothSelector(player)) return; // already drawn with the selector

		int i = guiGraphics.guiWidth() / 2;
		int screenH = guiGraphics.guiHeight();
		drawTenthSlot(guiGraphics, client, player, i, screenH);
	}

	private void drawTenthSlot(GuiGraphicsExtractor guiGraphics, Minecraft client,
	                            net.minecraft.world.entity.player.Player player,
	                            int i, int screenH) {
		if (com.armaninyow.tenthslot.TenthSlotConfig.get().showOnlyWhenHotbarFull) {
			boolean hotbarFull = true;
			for (int slot = 0; slot < 9; slot++) {
				if (((InventoryAccessor) player.getInventory()).tenthslot$getItems().get(slot).isEmpty()) {
					hotbarFull = false;
					break;
				}
			}
			if (!hotbarFull) {
				InventoryAccessor inv = (InventoryAccessor) client.player.getInventory();
				if (inv.tenthslot$getSelected() == TenthSlot.TENTH_SLOT_INDEX) {
					inv.tenthslot$setSelected(0);
				}
				return;
			}
		}

		HumanoidArm mainArm = player.getMainArm();
		int slotY = screenH - 23;

		int slotX;
		Identifier sprite;

		if (mainArm == HumanoidArm.RIGHT) {
			slotX = i + 91;
			sprite = HOTBAR_OFFHAND_RIGHT_SPRITE;
		} else {
			slotX = i - 91 - 29;
			sprite = HOTBAR_OFFHAND_LEFT_SPRITE;
		}

		guiGraphics.blitSprite(GuiPipeline.TEXTURED, sprite, slotX, slotY, 29, 24);

		int barrierX = slotX + (mainArm == HumanoidArm.RIGHT ? 10 : 3);
		int barrierY = slotY + 4;
		guiGraphics.blit(GuiPipeline.TEXTURED, BARRIER_TEXTURE, barrierX, barrierY, 0.0F, 0.0F,
			BARRIER_SIZE, BARRIER_SIZE, BARRIER_SIZE, BARRIER_SIZE, 0x80000000);

		boolean rightHanded = mainArm == HumanoidArm.RIGHT;
		int selected = ((InventoryAccessor) client.player.getInventory()).tenthslot$getSelected();
		int selY = slotY;

		if (useSmoothSelector(player)) {
			int left = rightHanded ? i - 92 : i - 121;
			float position = SmoothScrollCompat.update(selected, rightHanded,
				client.getDeltaTracker().getGameTimeDeltaTicks());
			guiGraphics.enableScissor(left, selY, left + SmoothScrollCompat.LAP, selY + 24);
			drawSelector(guiGraphics, left + Math.round(position), selY);
			drawSelector(guiGraphics, left + Math.round(position) - SmoothScrollCompat.LAP, selY);
			guiGraphics.disableScissor();
		} else if (selected == TenthSlot.TENTH_SLOT_INDEX) {
			drawSelector(guiGraphics, rightHanded ? slotX + 6 : slotX - 1, selY);
		}
	}

	private void drawSelector(GuiGraphicsExtractor guiGraphics, int selX, int selY) {
		guiGraphics.blitSprite(GuiPipeline.TEXTURED, HOTBAR_SELECTION_SPRITE, selX, selY, 24, 23);

		if (RAISED_LOADED) {
			guiGraphics.blit(GuiPipeline.TEXTURED, HOTBAR_SELECTION_TEXTURE, selX, selY + 23,
				0.0F, 1.0F, 24, 1, 24, -1, 24, 23);
		}
	}

	private boolean useSmoothSelector(net.minecraft.world.entity.player.Player player) {
		if (!SmoothScrollCompat.isActive()) return false;
		if (!com.armaninyow.tenthslot.TenthSlotConfig.get().showOnlyWhenHotbarFull) return true;
		for (int slot = 0; slot < 9; slot++) {
			if (((InventoryAccessor) player.getInventory()).tenthslot$getItems().get(slot).isEmpty()) return false;
		}
		return true;
	}

	private void renderSlotItem(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker,
	                             net.minecraft.world.entity.player.Player player,
	                             int x, int y, net.minecraft.world.item.ItemStack stack, int seed) {
		if (stack.isEmpty()) return;
		float pop = stack.getPopTime() - deltaTracker.getGameTimeDeltaPartialTick(false);
		if (pop > 0.0F) {
			float scale = 1.0F + pop / 5.0F;
			guiGraphics.pose().pushMatrix();
			guiGraphics.pose().translate(x + 8, y + 12);
			guiGraphics.pose().scale(1.0F / scale, (scale + 1.0F) / 2.0F);
			guiGraphics.pose().translate(-(x + 8), -(y + 12));
		}
		guiGraphics.item(player, stack, x, y, seed);
		if (pop > 0.0F) guiGraphics.pose().popMatrix();
		guiGraphics.itemDecorations(Minecraft.getInstance().font, stack, x, y);
	}
}