package com.homexa.app;

import android.app.Application;

import com.homexa.app.data.DatabaseHelper;

/**
 * Runs once when the app process starts.
 * Here we open the database so it is created right away.
 */
public class HomexaApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Creates the HomexaDB file and its tables the first time the app runs.
        // On later runs it just opens the existing database.
        DatabaseHelper.getInstance(this).getWritableDatabase();
    }
}
