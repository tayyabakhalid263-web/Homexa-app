package com.homexa.app.screens;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.homexa.app.R;
import com.homexa.app.data.ProviderStore;
import com.homexa.app.models.Provider;
import com.homexa.app.utils.Constants;
import com.homexa.app.utils.NavigationHelper;
import com.homexa.app.utils.ProviderViews;
import com.homexa.app.utils.SessionManager;
import java.util.List;
import java.util.Locale;

public class ServicesActivity extends AppCompatActivity {
    private List<Provider> providers;
    private LinearLayout list;
    private String category;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!new SessionManager(this).isLoggedIn()) {
            NavigationHelper.openLogin(this);
            return;
        }
        setContentView(R.layout.activity_services);
        category = state == null ? getIntent().getStringExtra(Constants.EXTRA_SERVICE_CATEGORY)
                : state.getString("category");
        providers = new ProviderStore(this).getAll();
        list = findViewById(R.id.providerList);
        if (category != null) ((TextView) findViewById(R.id.textServicesTitle)).setText(category);
        NavigationHelper.bindBottomNav(this, R.id.navServices);
        // Selecting Services again clears any category filter.
        findViewById(R.id.navServices).setOnClickListener(v -> {
            category = null;
            ((TextView) findViewById(R.id.textServicesTitle)).setText(R.string.nav_services);
            ((EditText) findViewById(R.id.editSearch)).setText("");
            render("");
        });
        EditText search = findViewById(R.id.editSearch);
        String initial = getIntent().getStringExtra(Constants.EXTRA_SEARCH);
        if (initial != null && state == null) search.setText(initial);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { render(s.toString()); }
            public void afterTextChanged(Editable s) {}
        });
        render(search.getText().toString());
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("category", category);
    }

    private void render(String text) {
        list.removeAllViews();
        String query = text.trim().toLowerCase(Locale.ROOT);
        for (Provider p : providers) {
            if (category != null && !category.equals(p.getCategory())) continue;
            if (!(p.getName() + " " + p.getCategory()).toLowerCase(Locale.ROOT).contains(query)) continue;
            View card = getLayoutInflater().inflate(R.layout.item_provider_card, list, false);
            ProviderViews.bind(this, card, p, false);
            list.addView(card);
        }
        if (list.getChildCount() == 0) {
            TextView message = new TextView(this);
            message.setText(R.string.no_providers);
            message.setTextAppearance(R.style.TextAppearance_Homexa_Body);
            list.addView(message);
        }
    }
}
