package com.homexa.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.homexa.app.models.User;

/**
 * Reads and writes the "users" table.
 * (Works like BookingStore, but for users.)
 */
public class UserStore {

    private final DatabaseHelper dbHelper;

    public UserStore(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Checks if an account with this email already exists.
     * Upper and lower case letters are ignored (the column was created with NOCASE).
     */
    public boolean emailExists(String email) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        // The "?" is filled safely from the array. This prevents "SQL injection" attacks.
        Cursor cursor = db.query(
                DatabaseHelper.TABLE_USERS,
                new String[]{DatabaseHelper.COL_USER_ID},
                DatabaseHelper.COL_EMAIL + " = ?",
                new String[]{email},
                null, null, null,
                "1");
        try {
            return cursor.getCount() > 0;
        } finally {
            cursor.close();
        }
    }

    /**
     * Finds the user with this email (upper and lower case are ignored).
     *
     * @return the User, or null if no account has this email
     */
    public User findByEmail(String email) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(
                DatabaseHelper.TABLE_USERS,
                new String[]{
                        DatabaseHelper.COL_USER_ID,
                        DatabaseHelper.COL_FULL_NAME,
                        DatabaseHelper.COL_EMAIL,
                        DatabaseHelper.COL_PHONE,
                        DatabaseHelper.COL_PASSWORD_HASH,
                        DatabaseHelper.COL_PASSWORD_SALT},
                DatabaseHelper.COL_EMAIL + " = ?",
                new String[]{email},
                null, null, null,
                "1");
        try {
            if (cursor.moveToFirst()) {
                return new User(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5));
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    /**
     * Saves a new user.
     * The password must already be hashed. Never pass a real password here.
     *
     * @return the new user's id, or -1 if saving failed
     */
    public long addUser(String fullName, String email, String phone,
                        String passwordHash, String passwordSalt) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_FULL_NAME, fullName);
        values.put(DatabaseHelper.COL_EMAIL, email);
        values.put(DatabaseHelper.COL_PHONE, phone);
        values.put(DatabaseHelper.COL_PASSWORD_HASH, passwordHash);
        values.put(DatabaseHelper.COL_PASSWORD_SALT, passwordSalt);
        // insert() returns -1 if something goes wrong (for example a duplicate email).
        return db.insert(DatabaseHelper.TABLE_USERS, null, values);
    }
}
