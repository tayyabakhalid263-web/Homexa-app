package com.homexa.app.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.homexa.app.R;
import com.homexa.app.data.BookingStore;
import com.homexa.app.models.Booking;
import com.homexa.app.utils.NavigationHelper;
import com.homexa.app.utils.SessionManager;
import com.homexa.app.utils.StatusHelper;

import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * My Bookings screen.
 * Shows the bookings of the logged-in user, read from the SQLite database.
 *
 * The XML layout is NOT changed. The two sample cards in the layout are
 * swapped for real cards when the screen opens. Each real card is made from
 * your existing item_booking_card.xml, so it looks exactly the same.
 */
public class MyBookingsActivity extends AppCompatActivity {

    private static final String DATE_FORMAT = "dd MMM yyyy";
    private static final String DATE_TIME_FORMAT = "dd MMM yyyy h:mm a";

    private SessionManager sessionManager;
    private BookingStore bookingStore;

    // Places where the cards are added (created in place of the two sample cards).
    private LinearLayout upcomingContainer;
    private LinearLayout previousContainer;

    // Reading the database runs on a background thread so the screen never freezes.
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Only a logged-in user can see bookings. Everyone else goes to Login.
        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            NavigationHelper.openLogin(this);
            return;
        }

        setContentView(R.layout.activity_my_bookings);
        bookingStore = new BookingStore(this);
        replaceSampleCardsWithContainers();
        NavigationHelper.bindBottomNav(this, R.id.navBookings);
    }

    /**
     * onResume runs every time this screen comes to the front: when it first opens
     * AND when the user comes back to it. So the list is always fresh, and a booking
     * that was just created appears straight away.
     */
    @Override
    protected void onResume() {
        super.onResume();
        if (upcomingContainer == null || previousContainer == null) {
            return; // Screen was not set up (for example the user was sent to Login).
        }
        if (!sessionManager.isLoggedIn()) {
            NavigationHelper.openLogin(this);
            return;
        }
        loadBookings();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // ------------------------------------------------------------------
    // Setting up the screen
    // ------------------------------------------------------------------

    /**
     * The layout has two fixed sample cards (one under "Upcoming", one under "Previous").
     * We put an empty vertical box in the exact place of each one. Real booking cards
     * are added into these boxes later. The box copies the sample card's spacing,
     * so the screen keeps the same spacing.
     */
    private void replaceSampleCardsWithContainers() {
        List<View> sampleCards = new ArrayList<>();
        collectViewsById(findViewById(android.R.id.content), R.id.bookingCardRoot, sampleCards);
        if (sampleCards.size() < 2) {
            return; // Layout is different than expected. Leave it alone.
        }
        upcomingContainer = replaceWithContainer(sampleCards.get(0));
        previousContainer = replaceWithContainer(sampleCards.get(1));
    }

    private LinearLayout replaceWithContainer(View sampleCard) {
        ViewGroup parent = (ViewGroup) sampleCard.getParent();
        int index = parent.indexOfChild(sampleCard);
        ViewGroup.LayoutParams params = sampleCard.getLayoutParams();
        parent.removeViewAt(index);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        parent.addView(container, index, params);
        return container;
    }

    /** Finds every view with the given id, in the order they appear on screen. */
    private void collectViewsById(View view, int id, List<View> result) {
        if (view.getId() == id) {
            result.add(view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectViewsById(group.getChildAt(i), id, result);
            }
        }
    }

    // ------------------------------------------------------------------
    // Step 1: read this user's bookings from the database
    // ------------------------------------------------------------------

    private void loadBookings() {
        // The ID of the logged-in user. Only THEIR bookings are read.
        final long userId = sessionManager.getUserId();

        executor.execute(() -> {
            try {
                List<Booking> all = bookingStore.getBookingsForUser(userId);

                List<Booking> upcoming = new ArrayList<>();
                List<Booking> previous = new ArrayList<>();
                splitIntoUpcomingAndPrevious(all, upcoming, previous);

                final boolean noBookingsAtAll = all.isEmpty();
                runOnUiThread(() -> showBookings(upcoming, previous, noBookingsAtAll));
            } catch (Exception e) {
                runOnUiThread(this::showLoadError);
            }
        });
    }

    /**
     * Upcoming = today or a future date, and not Completed. Soonest first.
     * Previous = a date that has passed, or Completed. Most recent first.
     */
    private void splitIntoUpcomingAndPrevious(List<Booking> all,
                                              List<Booking> upcoming,
                                              List<Booking> previous) {
        final long startOfToday = startOfTodayMillis();

        for (Booking booking : all) {
            boolean completed = Booking.STATUS_COMPLETED.equals(booking.getStatus());
            long dateMillis = parseDateMillis(booking.getDate());
            boolean dateIsPast = dateMillis != -1 && dateMillis < startOfToday;

            if (completed || dateIsPast) {
                previous.add(booking);
            } else {
                upcoming.add(booking);
            }
        }

        // Sort by date and time. Booking id breaks ties.
        Collections.sort(upcoming, byDateTime(true));
        Collections.sort(previous, byDateTime(false));
    }

    private Comparator<Booking> byDateTime(final boolean oldestFirst) {
        return (a, b) -> {
            long timeA = parseDateTimeMillis(a);
            long timeB = parseDateTimeMillis(b);
            int result = Long.compare(timeA, timeB);
            if (result == 0) {
                result = Integer.compare(a.getId(), b.getId());
            }
            return oldestFirst ? result : -result;
        };
    }

    /** "20 Oct 2026" -> milliseconds, or -1 if the text cannot be read. */
    private long parseDateMillis(String date) {
        try {
            Date parsed = new SimpleDateFormat(DATE_FORMAT, Locale.ENGLISH).parse(date);
            return parsed == null ? -1 : parsed.getTime();
        } catch (ParseException | NullPointerException e) {
            return -1;
        }
    }

    /** "20 Oct 2026" + "10:00 AM" -> milliseconds. Falls back to the date alone. */
    private long parseDateTimeMillis(Booking booking) {
        try {
            Date parsed = new SimpleDateFormat(DATE_TIME_FORMAT, Locale.ENGLISH)
                    .parse(booking.getDate() + " " + booking.getTime());
            if (parsed != null) {
                return parsed.getTime();
            }
        } catch (ParseException | NullPointerException e) {
            // Fall through to the date-only version below.
        }
        return parseDateMillis(booking.getDate());
    }

    private long startOfTodayMillis() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        return today.getTimeInMillis();
    }

    // ------------------------------------------------------------------
    // Step 2: show the bookings (this runs on the main screen thread)
    // ------------------------------------------------------------------

    private void showBookings(List<Booking> upcoming, List<Booking> previous,
                              boolean noBookingsAtAll) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        fillSection(upcomingContainer, upcoming,
                noBookingsAtAll ? R.string.mybookings_empty_all : R.string.mybookings_empty_upcoming);
        fillSection(previousContainer, previous, R.string.mybookings_empty_previous);
    }

    private void showLoadError() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Toast.makeText(this, R.string.mybookings_load_error, Toast.LENGTH_LONG).show();
    }

    /** Clears a section, then adds one card per booking (or a message if there are none). */
    private void fillSection(LinearLayout container, List<Booking> bookings, int emptyMessageResId) {
        container.removeAllViews();

        if (bookings.isEmpty()) {
            container.addView(createMessage(emptyMessageResId));
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Booking booking : bookings) {
            // Same card design as your item_booking_card.xml.
            View card = inflater.inflate(R.layout.item_booking_card, container, false);
            bindCard(card, booking);
            container.addView(card);
        }

        // The sample card had no space below it, so remove it from the last card too.
        View last = container.getChildAt(container.getChildCount() - 1);
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) last.getLayoutParams();
        params.bottomMargin = 0;
        last.setLayoutParams(params);
    }

    /** Puts one booking's information into one card. */
    private void bindCard(View card, Booking booking) {
        ((TextView) card.findViewById(R.id.textBookingService))
                .setText(booking.getServiceCategory());
        ((TextView) card.findViewById(R.id.textBookingProvider))
                .setText(booking.getProviderName());
        ((TextView) card.findViewById(R.id.textBookingDateTime))
                .setText(getString(R.string.mybookings_datetime, booking.getDate(), booking.getTime()));
        ((TextView) card.findViewById(R.id.textBookingAddress))
                .setText(booking.getAddress());
        ((TextView) card.findViewById(R.id.textBookingPrice))
                .setText(getString(R.string.mybookings_price,
                        NumberFormat.getIntegerInstance(Locale.US).format(booking.getEstimatedPrice())));

        StatusHelper.applyStatus(this,
                (TextView) card.findViewById(R.id.textBookingStatus), booking.getStatus());

        addPaymentLine(card, booking.getPaymentMethod());
    }

    /**
     * The card design has no place for the payment method, so we add one small line
     * (same caption style as the date and address lines) just below the address.
     */
    private void addPaymentLine(View card, String paymentMethod) {
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            return;
        }
        View addressView = card.findViewById(R.id.textBookingAddress);
        ViewGroup cardContent = (ViewGroup) addressView.getParent();

        TextView paymentView = new TextView(this);
        paymentView.setTextAppearance(R.style.TextAppearance_Homexa_Caption);
        paymentView.setText(getString(R.string.mybookings_payment, paymentMethod));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = getResources().getDimensionPixelSize(R.dimen.space_xs);

        cardContent.addView(paymentView, cardContent.indexOfChild(addressView) + 1, params);
    }

    private TextView createMessage(int messageResId) {
        TextView message = new TextView(this);
        message.setTextAppearance(R.style.TextAppearance_Homexa_Body);
        message.setText(messageResId);
        message.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return message;
    }
}
