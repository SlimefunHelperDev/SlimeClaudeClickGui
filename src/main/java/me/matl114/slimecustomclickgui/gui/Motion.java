package me.matl114.slimecustomclickgui.gui;

import me.matl114.slimecustomclickgui.modules.CustomGuiModule;

/** A value that eases towards its target at a frame rate independent speed; it jumps when animations are off. */
final class Motion {
    private static final float SPEED = 18.0f;

    private float value;
    private long lastNanos = System.nanoTime();

    Motion(float initial) {
        this.value = initial;
    }

    float towards(float target) {
        long now = System.nanoTime();
        float seconds = Math.min(0.1f, (now - this.lastNanos) / 1.0e9f);
        this.lastNanos = now;
        if (!CustomGuiModule.INSTANCE.animations.get()) return this.value = target;
        this.value += (target - this.value) * (1.0f - (float) Math.exp(-seconds * SPEED));
        if (Math.abs(target - this.value) < 0.004f * Math.max(1.0f, Math.abs(target))) this.value = target;
        return this.value;
    }

    float value() {
        return this.value;
    }

    void jump(float target) {
        this.value = target;
    }
}
