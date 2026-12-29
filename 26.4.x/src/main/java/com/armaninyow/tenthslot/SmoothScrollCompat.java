package com.armaninyow.tenthslot;

import net.fabricmc.loader.api.FabricLoader;

public final class SmoothScrollCompat {

	public static final int LAP = 213;

	private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("smoothscroll");

	private static float position = 0.0F;

	private SmoothScrollCompat() {}

	public static boolean isActive() {
		return LOADED && !(boolean) setting("staticSelector", true);
	}

	private static int offsetOf(int slot, boolean rightHanded) {
		if (rightHanded) return slot == TenthSlot.TENTH_SLOT_INDEX ? 189 : slot * 20;
		return slot == TenthSlot.TENTH_SLOT_INDEX ? 0 : 29 + slot * 20;
	}

	public static void onScroll(int oldSlot, int newSlot, double scrollY, boolean rightHanded) {
		if (!LOADED || oldSlot == newSlot || !(boolean) setting("hotbarRollover", true)) return;
		int moved = offsetOf(newSlot, rightHanded) - offsetOf(oldSlot, rightHanded);
		if (scrollY < 0.0 && moved < 0) position -= LAP;      // off the right end
		else if (scrollY > 0.0 && moved > 0) position += LAP; // off the left end
	}

	public static float update(int slot, boolean rightHanded, float frameTicks) {
		float target = offsetOf(slot, rightHanded);
		float smoothness = (float) setting("hotbarSmoothness", 0.2F);
		position = (float) ((position - target) * Math.pow(smoothness, frameTicks) + target);
		float wrapped = position % LAP;
		return wrapped < 0.0F ? wrapped + LAP : wrapped;
	}

	private static Object setting(String name, Object fallback) {
		try {
			return Class.forName("io.github.smajloslovakian.smoothscroll.cfg.SmScCfg")
				.getField(name).get(null);
		} catch (ReflectiveOperationException e) {
			return fallback;
		}
	}
}
