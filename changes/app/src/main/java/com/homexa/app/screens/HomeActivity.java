package com.homexa.app.screens;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.homexa.app.R;
import com.homexa.app.data.BookingStore;
import com.homexa.app.data.ProviderStore;
import com.homexa.app.models.Booking;
import com.homexa.app.models.Provider;
import com.homexa.app.utils.Constants;
import com.homexa.app.utils.NavigationHelper;
import com.homexa.app.utils.ProviderViews;
import com.homexa.app.utils.SessionManager;
import com.homexa.app.utils.StatusHelper;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private SessionManager session;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        session = new SessionManager(this);
        if (!session.isLoggedIn()) {
            NavigationHelper.openLogin(this);
            return;
        }
        setContentView(R.layout.activity_home);
        ((TextView) findViewById(R.id.textGreeting)).setText(getString(R.string.hello_user, session.getUserName()));
        findViewById(R.id.buttonLogout).setOnClickListener(v -> {
            session.logout();
            NavigationHelper.openLogin(this);
        });
        NavigationHelper.bindBottomNav(this, R.id.navHome);
        int[] cards = {R.id.categoryElectrician, R.id.categoryPlumber, R.id.categoryAc, R.id.categoryCleaning, R.id.categoryPainting};
        int[] names = {R.string.category_electrician, R.string.category_plumber, R.string.category_ac_repair, R.string.category_cleaning, R.string.category_painting};
        for (int i = 0; i < cards.length; i++) {
            final String name = getString(names[i]);
            findViewById(cards[i]).setOnClickListener(v -> openServices(name, null));
            findViewById(cards[i]).setFocusable(true);
        }
        findViewById(R.id.textViewAllPopular).setOnClickListener(v -> openServices(null, null));
        EditText search = findViewById(R.id.editSearch);
        search.setOnEditorActionListener((v, action, event) -> {
            openServices(null, v.getText().toString());
            return true;
        });
        List<Provider> providers = new ProviderStore(this).getAll();
        if (providers.size() >= 4) {
            ProviderViews.bind(this, findViewById(R.id.popular1), providers.get(0), true);
            ProviderViews.bind(this, findViewById(R.id.popular2), providers.get(3), true);
            ProviderViews.bind(this, findViewById(R.id.recommendedCard), providers.get(0), false);
        } else {
            findViewById(R.id.popular1).setVisibility(View.GONE);
            findViewById(R.id.popular2).setVisibility(View.GONE);
            findViewById(R.id.recommendedCard).setVisibility(View.GONE);
        }
        findViewById(R.id.recentBookingCard).setOnClickListener(v -> NavigationHelper.openMyBookings(this));
        findViewById(R.id.recentEmpty).setOnClickListener(v -> NavigationHelper.openMyBookings(this));
    }

    private void openServices(String category, String query) {
        Intent intent = new Intent(this, ServicesActivity.class);
        intent.putExtra(Constants.EXTRA_SERVICE_CATEGORY, category);
        intent.putExtra(Constants.EXTRA_SEARCH, query);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session == null || !session.isLoggedIn()) return;
        long id = session.getUserId();
        View card = findViewById(R.id.recentBookingCard);
        View empty = findViewById(R.id.recentEmpty);
        card.setVisibility(View.GONE);
        empty.setVisibility(View.VISIBLE);
        executor.execute(() -> {
            try {
                List<Booking> bookings = new BookingStore(this).getBookingsForUser(id);
                runOnUiThread(() -> {
                    if (isDestroyed() || isFinishing() || session.getUserId() != id) return;
                    if (bookings.isEmpty()) {
                        ((TextView) empty).setText(R.string.no_bookings);
                        return;
                    }
                    Booking b = bookings.get(0);
                    ((TextView) card.findViewById(R.id.textBookingService)).setText(b.getServiceCategory());
                    ((TextView) card.findViewById(R.id.textBookingProvider)).setText(b.getProviderName());
                    ((TextView) card.findViewById(R.id.textBookingDateTime)).setText(getString(R.string.mybookings_datetime, b.getDate(), b.getTime()));
                    ((TextView) card.findViewById(R.id.textBookingAddress)).setText(b.getAddress());
                    ((TextView) card.findViewById(R.id.textBookingPrice)).setText(ProviderViews.price(b.getEstimatedPrice()));
                    StatusHelper.applyStatus(this, card.findViewById(R.id.textBookingStatus), b.getStatus());
                    card.setVisibility(View.VISIBLE);
                    empty.setVisibility(View.GONE);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!isDestroyed() && !isFinishing()) ((TextView) empty).setText(R.string.mybookings_load_error);
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdown();
        super.onDestroy();
    }
}
