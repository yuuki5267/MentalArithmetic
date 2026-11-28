package com.example.mentalarithmetic;

import android.app.Activity;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Keeps an activity's content clear of the status bar, navigation bar and display cutout.
 *
 * <p>Apps targeting API 35+ are drawn edge-to-edge on Android 15+, and from API 36 there is no
 * opt-out on Android 16+. Call {@link #apply(Activity)} right after {@code setContentView}.
 */
final class SystemBarInsets {

    private SystemBarInsets() {
    }

    static void apply(Activity activity) {
        ViewGroup content = activity.findViewById(android.R.id.content);
        View root = content.getChildAt(0);

        // Remember the padding declared in XML so the insets are added on top of it,
        // not instead of it (the listener can run many times, e.g. on rotation).
        final int left = root.getPaddingLeft();
        final int top = root.getPaddingTop();
        final int right = root.getPaddingRight();
        final int bottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return windowInsets;
        });

        // The bars are now transparent over our window background, so pick icon colours that
        // contrast with it. Ask the theme rather than the system night mode: both our day and
        // night themes extend a Light AppCompat theme, so the background is light either way.
        TypedValue isLight = new TypedValue();
        boolean lightBackground = !activity.getTheme()
                .resolveAttribute(androidx.appcompat.R.attr.isLightTheme, isLight, true)
                || isLight.data != 0;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(lightBackground);
        controller.setAppearanceLightNavigationBars(lightBackground);
    }
}
