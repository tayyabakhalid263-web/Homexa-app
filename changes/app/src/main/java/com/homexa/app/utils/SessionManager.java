package com.homexa.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Remembers WHO is logged in, using Android's SharedPreferences.
 *
 * SharedPreferences is a small private file that only this app can read.
 * We save only the user's ID, name and the "Remember me" choice.
 * We never save the password here.
 *
 * Every screen that shows personal data should ask this class for the
 * current user ID: sessionManager.getUserId()
 */
public class SessionManager {

    /** Returned when nobody is logged in. Real user IDs start at 1. */
    public static final long NO_USER = -1;

    private static final String PREFS_NAME = "homexa_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_REMEMBER_ME = "remember_me";

    private final SharedPreferences prefs;
    private static long temporaryUser = NO_USER;
    private static String temporaryName = "";

    public SessionManager(Context context) {
        // MODE_PRIVATE = no other app can read this file.
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Call this after a successful login or signup. */
    public void saveLogin(long userId, String fullName, boolean rememberMe) {
        temporaryUser = userId;
        temporaryName = fullName;
        if (!rememberMe) {
            prefs.edit().clear().apply();
            return;
        }
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USER_NAME, fullName)
                .putBoolean(KEY_REMEMBER_ME, rememberMe)
                .apply();
    }

    /** The ID of the logged-in user, or NO_USER if nobody is logged in. */
    public long getUserId() {
        return temporaryUser != NO_USER ? temporaryUser : (isRememberMe() ? prefs.getLong(KEY_USER_ID, NO_USER) : NO_USER);
    }

    public String getUserName() {
        return temporaryUser != NO_USER ? temporaryName : prefs.getString(KEY_USER_NAME, "");
    }

    public boolean isLoggedIn() {
        return getUserId() > 0;
    }

    /** True if the user ticked "Remember me" when logging in. */
    public boolean isRememberMe() {
        return prefs.getBoolean(KEY_REMEMBER_ME, false);
    }

    /** Forgets the logged-in user. */
    public void logout() {
        temporaryUser = NO_USER;
        temporaryName = "";
        prefs.edit().clear().apply();
    }
}
