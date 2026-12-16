package com.homexa.app.utils;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ImageView;
import androidx.core.content.ContextCompat;
import com.homexa.app.R;
import com.homexa.app.screens.ServicesActivity;

import com.homexa.app.screens.HomeActivity;
import com.homexa.app.screens.LoginActivity;
import com.homexa.app.screens.MyBookingsActivity;
import com.homexa.app.screens.SignupActivity;

/**
 * Small helpers for moving between screens.
 */
public final class NavigationHelper {

    private NavigationHelper() {
        // No instances.
    }

    /**
     * Opens the Home screen and closes the current screen.
     * If Home is already open underneath, it is reused and all screens above it
     * (for example Service Details and Booking) are closed.
     */
    public static void openHome(Activity from) {
        Intent intent = new Intent(from, HomeActivity.class);
        if (from instanceof LoginActivity || from instanceof SignupActivity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        } else {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        from.startActivity(intent);
        from.finish();
    }

    /** Opens the Login screen and closes the current screen. */
    public static void openLogin(Activity from) {
        Intent intent = new Intent(from, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        from.startActivity(intent);
        from.finish();
    }

    /** Opens the Signup screen. The current screen stays, so Back returns to it. */
    public static void openSignup(Activity from) {
        from.startActivity(new Intent(from, SignupActivity.class));
    }

    /** Opens the My Bookings screen and closes the current screen. */
    public static void openMyBookings(Activity from) {
        Intent intent = new Intent(from, MyBookingsActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        from.startActivity(intent);
        from.finish();
    }

    public static void bindBottomNav(Activity activity, int active) {
        int[] ids = {R.id.navHome, R.id.navServices, R.id.navBookings};
        Class<?>[] screens = {HomeActivity.class, ServicesActivity.class, MyBookingsActivity.class};
        for (int i = 0; i < ids.length; i++) {
            LinearLayout tab = activity.findViewById(ids[i]);
            boolean selected = ids[i] == active;
            int color = ContextCompat.getColor(activity, selected ? R.color.accent : R.color.text_secondary);
            ((ImageView) tab.getChildAt(0)).setColorFilter(color);
            TextView label = (TextView) tab.getChildAt(1);
            label.setTextColor(color);
            label.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
            tab.setSelected(selected);
            final Class<?> screen = screens[i];
            tab.setOnClickListener(v -> {
                if (selected) return;
                Intent intent = new Intent(activity, screen);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
                activity.finish();
            });
        }
    }
}
