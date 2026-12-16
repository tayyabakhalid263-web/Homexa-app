package com.homexa.app.utils;

import android.content.Context;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.homexa.app.R;
import com.homexa.app.models.Booking;

/**
 * Shows a booking status (Pending, Confirmed, Completed) with the right
 * text and colors, using the status drawables and colors you already have.
 */
public final class StatusHelper {

    private StatusHelper() {
        // No instances.
    }

    public static void applyStatus(Context context, TextView view, String status) {
        int backgroundRes;
        int colorRes;

        if (Booking.STATUS_PENDING.equals(status)) {
            backgroundRes = R.drawable.bg_status_pending;
            colorRes = R.color.status_pending;
        } else if (Booking.STATUS_COMPLETED.equals(status)) {
            backgroundRes = R.drawable.bg_status_completed;
            colorRes = R.color.status_completed;
        } else {
            // Confirmed (also used for any unknown status).
            backgroundRes = R.drawable.bg_status_confirmed;
            colorRes = R.color.status_confirmed;
        }

        view.setText(status);
        view.setBackgroundResource(backgroundRes);
        view.setTextColor(ContextCompat.getColor(context, colorRes));
    }
}
