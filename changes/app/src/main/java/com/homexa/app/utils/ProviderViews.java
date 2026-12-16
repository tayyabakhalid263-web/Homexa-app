package com.homexa.app.utils;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import com.homexa.app.R;
import com.homexa.app.models.Provider;
import com.homexa.app.screens.ServiceDetailsActivity;
import java.util.Locale;

public final class ProviderViews {
    private ProviderViews() {}

    public static void open(Activity activity, Provider provider) {
        Intent intent = new Intent(activity, ServiceDetailsActivity.class);
        intent.putExtra(Constants.EXTRA_PROVIDER_ID, provider.getId());
        activity.startActivity(intent);
    }

    public static String price(int amount) {
        return String.format(Locale.US, "PKR %,d", amount);
    }

    public static void bind(Activity activity, View card, Provider p, boolean compact) {
        ((TextView) card.findViewById(compact ? R.id.textServiceName : R.id.textProviderName)).setText(p.getName());
        ((TextView) card.findViewById(compact ? R.id.textServiceCategory : R.id.textProviderCategory)).setText(p.getCategory());
        ((TextView) card.findViewById(compact ? R.id.textServicePrice : R.id.textProviderPrice)).setText(price(p.getStartingPrice()));
        ((ImageView) card.findViewById(compact ? R.id.imageServiceAvatar : R.id.imageProviderAvatar)).setImageResource(p.getImageResId());
        ((TextView) card.findViewById(R.id.textRatingValue)).setText(String.format(Locale.US, "%.1f", p.getRating()));
        if (!compact) {
            ((TextView) card.findViewById(R.id.textProviderExperience)).setText(
                    activity.getString(R.string.experience_years_label, p.getExperienceYears()));
            card.findViewById(R.id.buttonViewDetails).setOnClickListener(v -> open(activity, p));
            card.findViewById(R.id.buttonViewDetails).setFocusable(true);
        }
        card.setOnClickListener(v -> open(activity, p));
        card.setFocusable(true);
    }
}
