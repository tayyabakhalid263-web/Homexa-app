package com.homexa.app.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.homexa.app.models.Booking;

/**
 * DatabaseHelper creates and manages the Homexa SQLite database.
 *
 * Database name : HomexaDB
 * Tables        : users, bookings, providers
 *
 * This class only builds the database structure (tables, keys, rules).
 * Saving and loading data will be done in other classes (for example BookingStore).
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "HomexaDB";

    // ------------------------------------------------------------------
    // Database name and version
    // ------------------------------------------------------------------

    public static final String DATABASE_NAME = "HomexaDB";

    /**
     * Increase this number whenever you change the table structure.
     * Then add the change inside onUpgrade().
     */
    public static final int DATABASE_VERSION = 2;

    // ------------------------------------------------------------------
    // Users table: names of table and columns
    // ------------------------------------------------------------------

    public static final String TABLE_USERS = "users";

    /** Used in BOTH tables: it is the primary key in users and the foreign key in bookings. */
    public static final String COL_USER_ID = "user_id";
    public static final String COL_FULL_NAME = "full_name";
    public static final String COL_EMAIL = "email";
    public static final String COL_PHONE = "phone";
    public static final String COL_PASSWORD_HASH = "password_hash";
    public static final String COL_PASSWORD_SALT = "password_salt";

    // ------------------------------------------------------------------
    // Bookings table: names of table and columns
    // ------------------------------------------------------------------

    public static final String TABLE_BOOKINGS = "bookings";

    public static final String COL_BOOKING_ID = "booking_id";
    public static final String COL_SERVICE_CATEGORY = "service_category";
    public static final String COL_PROVIDER_NAME = "provider_name";
    public static final String COL_BOOKING_DATE = "booking_date";
    public static final String COL_BOOKING_TIME = "booking_time";
    public static final String COL_ADDRESS = "address";
    public static final String COL_NOTE = "note";
    public static final String COL_ESTIMATED_PRICE = "estimated_price";
    public static final String COL_PAYMENT_METHOD = "payment_method";
    public static final String COL_STATUS = "status";

    /** Used in both tables. Stores the time the row was created (Unix time in seconds). */
    public static final String COL_CREATED_AT = "created_at";

    private static final String INDEX_BOOKINGS_USER = "idx_bookings_user_id";

    /** Default payment method when none is given. Same text as the payment_cod string. */
    private static final String DEFAULT_PAYMENT_METHOD = "Cash on Delivery";

    // ------------------------------------------------------------------
    // SQL: create the users table
    // ------------------------------------------------------------------

    private static final String CREATE_TABLE_USERS =
            "CREATE TABLE " + TABLE_USERS + " ("
                    // Primary key: a unique number given automatically to every user.
                    + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_FULL_NAME + " TEXT NOT NULL, "
                    // UNIQUE = two users cannot share one email.
                    // NOCASE = "Ali@x.com" and "ali@x.com" count as the same email.
                    + COL_EMAIL + " TEXT NOT NULL UNIQUE COLLATE NOCASE, "
                    // Phone is TEXT (not a number) so leading zeros like 0300... are kept.
                    + COL_PHONE + " TEXT NOT NULL, "
                    // We never store the real password. Only a hash and a random salt.
                    + COL_PASSWORD_HASH + " TEXT NOT NULL, "
                    + COL_PASSWORD_SALT + " TEXT NOT NULL, "
                    + COL_CREATED_AT + " INTEGER NOT NULL "
                    + "DEFAULT (CAST(strftime('%s','now') AS INTEGER))"
                    + ")";

    // ------------------------------------------------------------------
    // SQL: create the bookings table
    // ------------------------------------------------------------------

    private static final String CREATE_TABLE_BOOKINGS =
            "CREATE TABLE " + TABLE_BOOKINGS + " ("
                    // Primary key: a unique number given automatically to every booking.
                    + COL_BOOKING_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    // Which user made this booking (links to users.user_id).
                    + COL_USER_ID + " INTEGER NOT NULL, "
                    + COL_SERVICE_CATEGORY + " TEXT NOT NULL, "
                    + COL_PROVIDER_NAME + " TEXT NOT NULL, "
                    + COL_BOOKING_DATE + " TEXT NOT NULL, "
                    + COL_BOOKING_TIME + " TEXT NOT NULL, "
                    + COL_ADDRESS + " TEXT NOT NULL, "
                    // The note is optional, so an empty text is allowed.
                    + COL_NOTE + " TEXT NOT NULL DEFAULT '', "
                    // Price in PKR, stored as a whole number. It can never be negative.
                    + COL_ESTIMATED_PRICE + " INTEGER NOT NULL CHECK (" + COL_ESTIMATED_PRICE + " >= 0), "
                    + COL_PAYMENT_METHOD + " TEXT NOT NULL DEFAULT '" + DEFAULT_PAYMENT_METHOD + "', "
                    // Status can only be one of the three values from the Booking model.
                    + COL_STATUS + " TEXT NOT NULL DEFAULT '" + Booking.STATUS_PENDING + "' "
                    + "CHECK (" + COL_STATUS + " IN ('"
                    + Booking.STATUS_CONFIRMED + "', '"
                    + Booking.STATUS_PENDING + "', '"
                    + Booking.STATUS_COMPLETED + "')), "
                    + COL_CREATED_AT + " INTEGER NOT NULL "
                    + "DEFAULT (CAST(strftime('%s','now') AS INTEGER)), "
                    // Foreign key: every booking MUST belong to a real user.
                    // ON DELETE CASCADE = if a user is deleted, their bookings are deleted too.
                    // ON UPDATE CASCADE = if a user id ever changes, bookings follow it.
                    + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                    + TABLE_USERS + "(" + COL_USER_ID + ") "
                    + "ON DELETE CASCADE ON UPDATE CASCADE"
                    + ")";

    /** An index makes "show all bookings of this user" fast. */
    private static final String CREATE_INDEX_BOOKINGS_USER =
            "CREATE INDEX " + INDEX_BOOKINGS_USER
                    + " ON " + TABLE_BOOKINGS + "(" + COL_USER_ID + ")";

    // ------------------------------------------------------------------
    // One shared helper for the whole app (singleton)
    // ------------------------------------------------------------------

    static final String CREATE_PROVIDERS = "CREATE TABLE providers ("
            + "provider_id INTEGER PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL, "
            + "rating REAL NOT NULL CHECK(rating BETWEEN 0 AND 5), experience INTEGER NOT NULL, "
            + "price INTEGER NOT NULL CHECK(price >= 0), description TEXT NOT NULL, avatar INTEGER NOT NULL)";
    private final Context context;
    private static DatabaseHelper instance;

    /**
     * Always use this method to get the helper:
     *     DatabaseHelper.getInstance(context)
     * It makes sure the whole app uses ONE helper, which avoids "database is locked" problems.
     */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            // getApplicationContext() prevents a screen from being kept in memory by mistake.
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    // Private on purpose: other classes must use getInstance().
    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context;
    }

    // ------------------------------------------------------------------
    // Android calls these methods for us
    // ------------------------------------------------------------------

    /**
     * Runs BEFORE the database is created or opened.
     * This is the correct place to turn on foreign keys.
     * SQLite has foreign keys OFF by default, so without this line the
     * FOREIGN KEY rule above would be ignored.
     */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    /**
     * Runs only ONCE: the very first time the database file is created
     * (or after the app is uninstalled and installed again).
     * Android wraps this in a transaction, so either everything is created or nothing is.
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_USERS);
        db.execSQL(CREATE_TABLE_BOOKINGS);
        db.execSQL(CREATE_INDEX_BOOKINGS_USER);
        upgradeToVersion2(db);
        Log.d(TAG, "onCreate: database " + DATABASE_NAME
                + " created with tables: " + TABLE_USERS + ", " + TABLE_BOOKINGS);
    }

    /**
     * Runs when DATABASE_VERSION is higher than the version stored on the phone.
     *
     * IMPORTANT: we never DROP the tables here, because that would delete
     * every user's accounts and bookings. Instead we change the tables step by step.
     *
     * Version 2 adds the local provider catalog and booking request tokens.
     * Example for the future (do not uncomment now):
     *
     *   if (oldVersion < 2) {
     *       db.execSQL("ALTER TABLE " + TABLE_BOOKINGS + " ADD COLUMN rating INTEGER");
     *   }
     *   if (oldVersion < 3) {
     *       ... next change ...
     *   }
     *
     * Using "if (oldVersion < N)" means someone on version 1 receives ALL the
     * changes in order, and someone already on version 2 receives only the new ones.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "onUpgrade: from version " + oldVersion + " to " + newVersion);
        if (oldVersion < 2) upgradeToVersion2(db);
    }

    private void upgradeToVersion2(SQLiteDatabase db) {
        db.execSQL(CREATE_PROVIDERS);
        SampleData.seedProviders(context, db);
        db.execSQL("ALTER TABLE bookings ADD COLUMN request_token TEXT");
        db.execSQL("CREATE UNIQUE INDEX idx_booking_request ON bookings(user_id, request_token)");
    }

    /**
     * Runs EVERY time the database is opened (not only the first time).
     * We use it to write the database state into Logcat, which helps you test.
     */
    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        Cursor cursor = db.rawQuery("PRAGMA foreign_keys", null);
        try {
            if (cursor.moveToFirst()) {
                Log.d(TAG, "onOpen: foreign_keys = " + cursor.getInt(0)
                        + " (1 means ON), version = " + db.getVersion());
            }
        } finally {
            cursor.close();
        }
    }
}
