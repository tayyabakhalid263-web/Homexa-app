package com.homexa.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.homexa.app.models.Booking;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes the "bookings" table.
 *
 * PRIVACY RULE: every method here needs a userId and only touches
 * that user's own bookings. There is no method that returns everyone's bookings,
 * so one user can never see another user's bookings.
 *
 * Always pass the ID of the logged-in user:
 *     new SessionManager(context).getUserId()
 */
public class BookingStore {

    private final DatabaseHelper dbHelper;

    public BookingStore(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Saves a new booking for the given user.
     *
     * @return the new booking's id, or -1 if saving failed
     */
    public long addBooking(long userId, String serviceCategory, String providerName,
                           String date, String time, String address, String note,
                           int estimatedPrice, String paymentMethod, String status, String requestToken) {
        if (userId <= 0 || isBlank(requestToken)) {
            // Nobody is logged in, so we refuse to save.
            return -1;
        }
        // Never save an incomplete booking. (The screen checks this too.
        // This is a second safety net.)
        if (isBlank(serviceCategory) || isBlank(providerName) || isBlank(date)
                || isBlank(time) || isBlank(address) || isBlank(paymentMethod)
                || isBlank(status) || estimatedPrice < 0) {
            return -1;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_USER_ID, userId);
        values.put(DatabaseHelper.COL_SERVICE_CATEGORY, serviceCategory);
        values.put(DatabaseHelper.COL_PROVIDER_NAME, providerName);
        values.put(DatabaseHelper.COL_BOOKING_DATE, date);
        values.put(DatabaseHelper.COL_BOOKING_TIME, time);
        values.put(DatabaseHelper.COL_ADDRESS, address);
        values.put(DatabaseHelper.COL_NOTE, note == null ? "" : note);
        values.put(DatabaseHelper.COL_ESTIMATED_PRICE, estimatedPrice);
        values.put(DatabaseHelper.COL_PAYMENT_METHOD, paymentMethod);
        values.put(DatabaseHelper.COL_STATUS, status);
        values.put("request_token", requestToken);
        // The foreign key makes this fail (-1) if the user does not exist.
        long existing = findRequest(userId, requestToken);
        if (existing > 0) return existing;
        long inserted = db.insertWithOnConflict(DatabaseHelper.TABLE_BOOKINGS, null, values,
                SQLiteDatabase.CONFLICT_IGNORE);
        return inserted > 0 ? inserted : findRequest(userId, requestToken);
    }

    public long findRequest(long userId, String requestToken) {
        if (userId <= 0 || requestToken == null) return -1;
        try (Cursor cursor = dbHelper.getReadableDatabase().query(
                DatabaseHelper.TABLE_BOOKINGS, new String[]{DatabaseHelper.COL_BOOKING_ID},
                DatabaseHelper.COL_USER_ID + " = ? AND request_token = ?",
                new String[]{String.valueOf(userId), requestToken}, null, null, null)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : -1;
        }
    }

    /** All bookings of ONE user, newest first. */
    public List<Booking> getBookingsForUser(long userId) {
        List<Booking> bookings = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                DatabaseHelper.TABLE_BOOKINGS,
                allColumns(),
                DatabaseHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                DatabaseHelper.COL_CREATED_AT + " DESC, " + DatabaseHelper.COL_BOOKING_ID + " DESC");
        try {
            while (cursor.moveToNext()) {
                bookings.add(readBooking(cursor));
            }
        } finally {
            cursor.close();
        }
        return bookings;
    }

    /**
     * One booking, but ONLY if it belongs to this user.
     * Both the booking id AND the user id must match.
     *
     * @return the Booking, or null if it does not exist or belongs to someone else
     */
    public Booking getBookingForUser(long bookingId, long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                DatabaseHelper.TABLE_BOOKINGS,
                allColumns(),
                DatabaseHelper.COL_BOOKING_ID + " = ? AND " + DatabaseHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(bookingId), String.valueOf(userId)},
                null, null, null,
                "1");
        try {
            return cursor.moveToFirst() ? readBooking(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    // ------------------------------------------------------------------

    private static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private String[] allColumns() {
        return new String[]{
                DatabaseHelper.COL_BOOKING_ID,       // 0
                DatabaseHelper.COL_SERVICE_CATEGORY, // 1
                DatabaseHelper.COL_PROVIDER_NAME,    // 2
                DatabaseHelper.COL_BOOKING_DATE,     // 3
                DatabaseHelper.COL_BOOKING_TIME,     // 4
                DatabaseHelper.COL_ADDRESS,          // 5
                DatabaseHelper.COL_NOTE,             // 6
                DatabaseHelper.COL_ESTIMATED_PRICE,  // 7
                DatabaseHelper.COL_PAYMENT_METHOD,   // 8
                DatabaseHelper.COL_STATUS            // 9
        };
    }

    /** Turns the current row of the cursor into a Booking object. */
    private Booking readBooking(Cursor c) {
        return new Booking(
                c.getInt(0),
                c.getString(1),
                c.getString(2),
                c.getString(3),
                c.getString(4),
                c.getString(5),
                c.getString(6),
                c.getInt(7),
                c.getString(8),
                c.getString(9));
    }
}
