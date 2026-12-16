package com.homexa.app.screens;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.homexa.app.R;
import com.homexa.app.data.BookingStore;
import com.homexa.app.data.ProviderStore;
import com.homexa.app.models.Provider;
import com.homexa.app.utils.ProviderViews;
import java.util.UUID;
import com.homexa.app.models.Booking;
import com.homexa.app.utils.Constants;
import com.homexa.app.utils.NavigationHelper;
import com.homexa.app.utils.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Booking screen.
 * The user picks a date and time, types an address, chooses how to pay,
 * and taps Confirm Booking. The booking is checked and then saved in SQLite
 * for the logged-in user. The layout design is not changed.
 */
public class BookingActivity extends AppCompatActivity {

    private static final int MIN_ADDRESS_LENGTH = 10;
    private static final int MAX_NOTE_LENGTH = 300;

    /** Means "the user has not chosen a date yet". */
    private static final long NO_DATE = -1L;

    // Keys for remembering the choices when the phone is rotated.
    private static final String STATE_DATE = "state_date";
    private static final String STATE_TIME = "state_time";
    private static final String STATE_PAYMENT = "state_payment";
    private static final String STATE_SAVED = "state_saved";

    // Views
    private TextView textSelectedService;
    private TextView textSelectedProvider;
    private TextView textSelectDate;
    private TextView textSelectTime;
    private TextView textEstimatedPrice;
    private EditText editAddress;
    private EditText editNote;
    private TextView[] timeChips;
    private View[] paymentRows;
    private ImageView[] paymentRadios;
    private MaterialButton buttonConfirmBooking;

    // The user's choices
    private long selectedDateMillis = NO_DATE;
    private int selectedTimeIndex = 0;      // 0 = first slot (the design's default)
    private int selectedPaymentIndex = 0;   // 0 = Cash on Delivery (the design's default)
    private boolean bookingSaved = false;
    private String requestToken;
    private Provider provider;
    private static final int SERVICE_FEE = 150;

    private String[] timeSlots;
    private String[] paymentMethods;

    private SessionManager sessionManager;
    private BookingStore bookingStore;

    // Saving to the database runs on a background thread so the screen never freezes.
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Only a logged-in user can book. Everyone else goes to Login.
        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            NavigationHelper.openLogin(this);
            return;
        }

        setContentView(R.layout.activity_booking);

        bookingStore = new BookingStore(this);
        timeSlots = new String[]{
                getString(R.string.time_slot_morning),
                getString(R.string.time_slot_afternoon),
                getString(R.string.time_slot_evening)};
        paymentMethods = new String[]{
                getString(R.string.payment_cod),
                getString(R.string.payment_jazzcash)};

        provider = new ProviderStore(this).findById(getIntent().getIntExtra(Constants.EXTRA_PROVIDER_ID, -1));
        if (provider == null) {
            showToast(R.string.booking_error_service_missing);
            finish();
            return;
        }
        requestToken = savedInstanceState == null ? UUID.randomUUID().toString()
                : savedInstanceState.getString("request_token", UUID.randomUUID().toString());
        findViews();
        showChosenServiceAndProvider();
        paymentRows[1].setAlpha(0.55f);

        if (savedInstanceState != null) {
            selectedDateMillis = savedInstanceState.getLong(STATE_DATE, NO_DATE);
            selectedTimeIndex = savedInstanceState.getInt(STATE_TIME, 0);
            selectedPaymentIndex = 0;
            bookingSaved = savedInstanceState.getBoolean(STATE_SAVED, false);
        }

        updateDateText();
        applyTimeSelection();
        applyPaymentSelection();
        setClickListeners();

        if (bookingSaved || bookingStore.findRequest(sessionManager.getUserId(), requestToken) > 0) {
            bookingSaved = true;
            showSuccessPanel();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_DATE, selectedDateMillis);
        outState.putInt(STATE_TIME, selectedTimeIndex);
        outState.putInt(STATE_PAYMENT, selectedPaymentIndex);
        outState.putBoolean(STATE_SAVED, bookingSaved);
        outState.putString("request_token", requestToken);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    // ------------------------------------------------------------------
    // Setting up the screen
    // ------------------------------------------------------------------

    private void findViews() {
        textSelectedService = findViewById(R.id.textSelectedService);
        textSelectedProvider = findViewById(R.id.textSelectedProvider);
        textSelectDate = findViewById(R.id.textSelectDate);
        textSelectTime = findViewById(R.id.textSelectTime);
        textEstimatedPrice = findViewById(R.id.textEstimatedPrice);
        editAddress = findViewById(R.id.editAddress);
        editNote = findViewById(R.id.editNote);
        buttonConfirmBooking = findViewById(R.id.buttonConfirmBooking);

        timeChips = new TextView[]{
                findViewById(R.id.chipTimeMorning),
                findViewById(R.id.chipTimeAfternoon),
                findViewById(R.id.chipTimeEvening)};

        paymentRows = new View[]{
                findViewById(R.id.paymentCodRow),
                findViewById(R.id.paymentJazzCashRow)};
        paymentRadios = new ImageView[]{
                findViewById(R.id.imagePaymentCodRadio),
                findViewById(R.id.imagePaymentJazzRadio)};
    }

    /**
     * If the previous screen sent a service and provider, show them.
     * If not, the screen keeps the text from the layout.
     */
    private void showChosenServiceAndProvider() {
        textSelectedService.setText(provider.getCategory());
        textSelectedProvider.setText(provider.getName());
        textEstimatedPrice.setText(ProviderViews.price(provider.getStartingPrice()));
        ((TextView) findViewById(R.id.textBookingTotal)).setText(
                ProviderViews.price(provider.getStartingPrice() + SERVICE_FEE));
    }

    private void setClickListeners() {
        // A click listener also makes a view tappable (the XML said clickable="false").
        findViewById(R.id.buttonBack).setOnClickListener(v -> finish());

        textSelectDate.setOnClickListener(v -> showDatePicker());
        textSelectTime.setOnClickListener(v -> showTimeDialog());

        for (int i = 0; i < timeChips.length; i++) {
            final int index = i;
            timeChips[i].setOnClickListener(v -> {
                selectedTimeIndex = index;
                applyTimeSelection();
            });
        }

        for (int i = 0; i < paymentRows.length; i++) {
            final int index = i;
            paymentRows[i].setOnClickListener(v -> {
                if (index != 0) {
                    showToast(R.string.jazzcash_unavailable);
                    return;
                }
                selectedPaymentIndex = index;
                applyPaymentSelection();
            });
        }

        buttonConfirmBooking.setOnClickListener(v -> attemptConfirmBooking());

        // Buttons of the success panel.
        findViewById(R.id.buttonBackToHome).setOnClickListener(v ->
                NavigationHelper.openHome(this));
        findViewById(R.id.buttonViewMyBookings).setOnClickListener(v ->
                NavigationHelper.openMyBookings(this));
    }

    // ------------------------------------------------------------------
    // Date, time and payment choices
    // ------------------------------------------------------------------

    private void showDatePicker() {
        Calendar start = Calendar.getInstance();
        if (selectedDateMillis != NO_DATE) {
            start.setTimeInMillis(selectedDateMillis);
        }
        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (picker, year, month, day) -> {
                    Calendar chosen = Calendar.getInstance();
                    chosen.set(year, month, day, 0, 0, 0);
                    chosen.set(Calendar.MILLISECOND, 0);
                    selectedDateMillis = chosen.getTimeInMillis();
                    updateDateText();
                },
                start.get(Calendar.YEAR),
                start.get(Calendar.MONTH),
                start.get(Calendar.DAY_OF_MONTH));
        // Past days cannot be chosen.
        dialog.getDatePicker().setMinDate(startOfTodayMillis());
        dialog.show();
    }

    /** Shows the chosen date, or nothing (so the hint "Tap to choose date" appears). */
    private void updateDateText() {
        textSelectDate.setText(selectedDateMillis == NO_DATE ? "" : formatDate(selectedDateMillis));
    }

    /** Same style as your sample bookings, for example: 20 Oct 2026 */
    private String formatDate(long millis) {
        return new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(millis);
    }

    private long startOfTodayMillis() {
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        return today.getTimeInMillis();
    }

    private void showTimeDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.select_time)
                .setItems(timeSlots, (dialog, which) -> {
                    selectedTimeIndex = which;
                    applyTimeSelection();
                })
                .show();
    }

    /** Highlights the chosen time chip (using your existing drawables and colors). */
    private void applyTimeSelection() {
        for (int i = 0; i < timeChips.length; i++) {
            boolean selected = (i == selectedTimeIndex);
            timeChips[i].setBackgroundResource(
                    selected ? R.drawable.bg_time_chip_selected : R.drawable.bg_time_chip);
            timeChips[i].setTextColor(ContextCompat.getColor(this,
                    selected ? R.color.accent : R.color.text_primary));
        }
        textSelectTime.setText(timeSlots[selectedTimeIndex]);
    }

    /** Highlights the chosen payment row (using your existing drawables). */
    private void applyPaymentSelection() {
        for (int i = 0; i < paymentRows.length; i++) {
            boolean selected = (i == selectedPaymentIndex);
            paymentRows[i].setBackgroundResource(
                    selected ? R.drawable.bg_payment_selected : R.drawable.bg_payment_unselected);
            paymentRadios[i].setImageResource(
                    selected ? R.drawable.ic_radio_selected : R.drawable.ic_radio_unselected);
        }
    }

    // ------------------------------------------------------------------
    // Step 1: collect and validate the booking
    // ------------------------------------------------------------------

    private void attemptConfirmBooking() {
        if (bookingSaved || !buttonConfirmBooking.isEnabled()) {
            return; // Already saved. Never save the same booking twice.
        }

        // The ID of the logged-in user. Every booking is saved with this ID.
        final long userId = sessionManager.getUserId();
        if (userId == SessionManager.NO_USER) {
            NavigationHelper.openLogin(this);
            return;
        }

        final String service = textSelectedService.getText().toString().trim();
        final String provider = textSelectedProvider.getText().toString().trim();
        final String address = editAddress.getText().toString().trim();
        final String note = editNote.getText().toString().trim();
        final String time = timeSlots[selectedTimeIndex];
        final String payment = paymentMethods[selectedPaymentIndex];
        final int price = this.provider.getStartingPrice() + SERVICE_FEE;

        if (service.isEmpty() || provider.isEmpty()) {
            showToast(R.string.booking_error_service_missing);
            return;
        }
        if (selectedDateMillis == NO_DATE) {
            showToast(R.string.please_select_date);
            return;
        }
        if (selectedDateMillis < startOfTodayMillis()) {
            // The day has passed since the date was chosen.
            selectedDateMillis = NO_DATE;
            updateDateText();
            showToast(R.string.please_select_date);
            return;
        }
        Calendar slot = Calendar.getInstance();
        slot.setTimeInMillis(selectedDateMillis);
        slot.set(Calendar.HOUR_OF_DAY, new int[]{10, 14, 17}[selectedTimeIndex]);
        if (slot.getTimeInMillis() <= System.currentTimeMillis()) {
            showToast(R.string.booking_past_time);
            return;
        }
        if (time.isEmpty()) {
            showToast(R.string.please_select_time);
            return;
        }
        if (address.isEmpty()) {
            showFieldError(editAddress, R.string.booking_error_address_required);
            return;
        }
        if (address.length() < MIN_ADDRESS_LENGTH) {
            showFieldError(editAddress, R.string.booking_error_address_short);
            return;
        }
        if (note.length() > MAX_NOTE_LENGTH) {
            showFieldError(editNote, R.string.booking_error_note_long);
            return;
        }
        if (price < 0) {
            showToast(R.string.booking_error_price);
            return;
        }

        final String date = formatDate(selectedDateMillis);
        saveBookingInBackground(userId, service, provider, date, time, address, note, price, payment);
    }

    // ------------------------------------------------------------------
    // Step 2: save in the database
    // ------------------------------------------------------------------

    private void saveBookingInBackground(long userId, String service, String provider,
                                         String date, String time, String address,
                                         String note, int price, String payment) {
        // Stop double taps while saving.
        buttonConfirmBooking.setEnabled(false);

        executor.execute(() -> {
            try {
                long bookingId = bookingStore.addBooking(
                        userId, service, provider, date, time, address, note,
                        price, payment, Booking.STATUS_PENDING, requestToken);

                if (bookingId == -1) {
                    runOnUiThread(this::onSaveFailed);
                } else {
                    runOnUiThread(() -> onSaveSuccess(bookingId));
                }
            } catch (Exception e) {
                runOnUiThread(this::onSaveFailed);
            }
        });
    }

    // ------------------------------------------------------------------
    // Step 3: show the result (these run on the main screen thread)
    // ------------------------------------------------------------------

    private void onSaveSuccess(long bookingId) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        bookingSaved = true;
        Toast.makeText(this, getString(R.string.booking_saved_toast, bookingId),
                Toast.LENGTH_LONG).show();
        showSuccessPanel();
    }

    private void onSaveFailed() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        buttonConfirmBooking.setEnabled(true);
        showToast(R.string.booking_error_generic);
    }

    /** Hides the form and shows your existing "Booking Confirmed" panel. */
    private void showSuccessPanel() {
        findViewById(R.id.layoutBookingForm).setVisibility(View.GONE);
        findViewById(R.id.layoutBookingSuccess).setVisibility(View.VISIBLE);
    }

    private void showToast(int messageResId) {
        Toast.makeText(this, messageResId, Toast.LENGTH_LONG).show();
    }

    private void showFieldError(EditText field, int messageResId) {
        field.setError(getString(messageResId));
        field.requestFocus();
    }
}
