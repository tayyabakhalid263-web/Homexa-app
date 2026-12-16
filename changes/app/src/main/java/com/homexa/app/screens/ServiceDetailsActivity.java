package com.homexa.app.screens;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.homexa.app.R;
import com.homexa.app.data.ProviderStore;
import com.homexa.app.models.Provider;
import com.homexa.app.utils.Constants;
import com.homexa.app.utils.NavigationHelper;
import com.homexa.app.utils.ProviderViews;
import com.homexa.app.utils.SessionManager;
import java.util.Locale;

public class ServiceDetailsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!new SessionManager(this).isLoggedIn()) {
            NavigationHelper.openLogin(this);
            return;
        }
        Provider p = new ProviderStore(this).findById(getIntent().getIntExtra(Constants.EXTRA_PROVIDER_ID, -1));
        if (p == null) {
            Toast.makeText(this, R.string.provider_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_service_details);
        setText(R.id.textProviderName, p.getName());
        setText(R.id.textServiceType, p.getCategory());
        setText(R.id.textExperience, getString(R.string.experience_years_label, p.getExperienceYears()));
        setText(R.id.textStartingPrice, ProviderViews.price(p.getStartingPrice()));
        setText(R.id.textDescription, p.getDescription());
        setText(R.id.textAvailableTime, p.getAvailableTime());
        setText(R.id.textRatingValue, String.format(Locale.US, "%.1f", p.getRating()));
        ImageView image = findViewById(R.id.imageProvider);
        image.setImageResource(p.getImageResId());
        image.setContentDescription(p.getName());
        ((TextView) findViewById(R.id.reviewHeading)).setText(R.string.demo_provider_notice);
        findViewById(R.id.reviewCardRoot).setVisibility(View.GONE);
        findViewById(R.id.buttonBack).setOnClickListener(v -> finish());
        View book = findViewById(R.id.buttonBookNow);
        book.setFocusable(true);
        book.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookingActivity.class);
            intent.putExtra(Constants.EXTRA_PROVIDER_ID, p.getId());
            startActivity(intent);
        });
    }

    private void setText(int id, String value) {
        ((TextView) findViewById(id)).setText(value);
    }
}
