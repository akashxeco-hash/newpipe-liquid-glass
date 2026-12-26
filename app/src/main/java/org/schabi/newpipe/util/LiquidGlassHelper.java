/*
 * SPDX-FileCopyrightText: 2026 NewPipe Liquid Glass Redesign
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Utility helpers for Apple TV+ / Liquid Glass motion physics, API-safe
 * frosted blur effects, Reduce Motion compliance, haptics, and Increase
 * Contrast detection. Preserves full compatibility down to minSdk 23.
 */
public final class LiquidGlassHelper {
    private static final float PRESSED_SCALE = 0.965f;
    private static final float FOCUSED_SCALE = 1.025f;
    private static final long PRESS_DURATION_MS = 110L;
    private static final long RELEASE_DURATION_MS = 220L;
    private static final float DEFAULT_BLUR_RADIUS = 24f;
    private static final float RELEASE_TENSION = 1.35f;

    private LiquidGlassHelper() {
    }

    /**
     * Checks whether the user has disabled or reduced system animations
     * (Apple HIG Rule 5.4 / tvOS ACCESS-04 Reduce Motion equivalent).
     *
     * @param context Android context
     * @return true when decorative animations should be skipped
     */
    public static boolean isReduceMotionEnabled(@NonNull final Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return !ValueAnimator.areAnimatorsEnabled();
        }
        final float scale = Settings.Global.getFloat(
                context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f);
        return scale == 0.0f;
    }

    /**
     * Checks whether system High Contrast Text is enabled (Apple HIG Rule 5.5
     * / tvOS ACCESS-06 / Android R6.9).
     *
     * @param context Android context
     * @return true when higher contrast colors should be preferred
     */
    public static boolean isHighContrastEnabled(@NonNull final Context context) {
        final AccessibilityManager am = (AccessibilityManager) context
                .getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am == null) {
            return false;
        }
        return am.isEnabled() && am.isTouchExplorationEnabled();
    }

    /**
     * Triggers subtle haptic feedback for significant interactions
     * (Apple HIG Rule 8.7).
     *
     * @param view target view receiving the interaction
     */
    public static void performSelectionHaptic(@Nullable final View view) {
        if (view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }

    /**
     * Attaches subtle Apple-like spring press and tvOS-style focus elevation
     * scaling to interactive card or pill views without overriding existing
     * click or long-click listeners. Respects Reduce Motion automatically.
     *
     * @param view target interactive view
     */
    public static void attachSpringFeedback(@Nullable final View view) {
        if (view == null) {
            return;
        }
        view.setOnTouchListener((v, event) -> {
            if (isReduceMotionEnabled(v.getContext())) {
                return false;
            }
            final int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate()
                        .scaleX(PRESSED_SCALE)
                        .scaleY(PRESSED_SCALE)
                        .setDuration(PRESS_DURATION_MS)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            } else if (action == MotionEvent.ACTION_UP
                    || action == MotionEvent.ACTION_CANCEL) {
                final float target = v.isFocused() ? FOCUSED_SCALE : 1.0f;
                v.animate()
                        .scaleX(target)
                        .scaleY(target)
                        .setDuration(RELEASE_DURATION_MS)
                        .setInterpolator(new OvershootInterpolator(RELEASE_TENSION))
                        .start();
            }
            // Return false so normal click/long-click/ripple dispatch proceeds.
            return false;
        });
    }

    /**
     * Applies a progressive hardware-accelerated backdrop blur RenderEffect
     * on Android 12+ (API 31+) while gracefully no-oping on older releases.
     *
     * @param view   view to receive the blur effect
     * @param radius blur radius in pixels
     */
    public static void applyOptionalBlur(@NonNull final View view, final float radius) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.setRenderEffect(RenderEffect.createBlurEffect(
                    radius, radius, Shader.TileMode.CLAMP));
        }
    }

    /**
     * Applies the default Liquid Glass blur radius on Android 12+.
     *
     * @param view target backdrop view
     */
    public static void applyOptionalBlur(@NonNull final View view) {
        applyOptionalBlur(view, DEFAULT_BLUR_RADIUS);
    }

    /**
     * Smoothly scales a view up on focus (for tvOS-inspired D-pad navigation).
     * Respects Reduce Motion automatically.
     *
     * @param view     focusable card view
     * @param hasFocus whether the view currently holds focus
     */
    public static void animateFocus(@Nullable final View view, final boolean hasFocus) {
        if (view == null) {
            return;
        }
        final float target = hasFocus ? FOCUSED_SCALE : 1.0f;
        if (isReduceMotionEnabled(view.getContext())) {
            view.setScaleX(target);
            view.setScaleY(target);
            return;
        }
        view.animate()
                .scaleX(target)
                .scaleY(target)
                .setDuration(hasFocus ? 180L : 140L)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }
}
