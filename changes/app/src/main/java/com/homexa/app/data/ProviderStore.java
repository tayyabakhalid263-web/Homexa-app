package com.homexa.app.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.homexa.app.R;
import com.homexa.app.models.Provider;
import java.util.ArrayList;
import java.util.List;

/** Local demonstration catalog. Provider IDs do not change across sessions. */
public final class ProviderStore {
    private final DatabaseHelper helper;

    public ProviderStore(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    public List<Provider> getAll() {
        List<Provider> providers = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query("providers", null,
                null, null, null, null, "provider_id ASC")) {
            while (c.moveToNext()) providers.add(read(c));
        }
        return providers;
    }

    public Provider findById(int id) {
        try (Cursor c = helper.getReadableDatabase().query("providers", null,
                "provider_id = ?", new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? read(c) : null;
        }
    }

    private Provider read(Cursor c) {
        int avatar = c.getInt(c.getColumnIndexOrThrow("avatar"));
        int image = avatar == 2 ? R.drawable.ic_avatar_2 :
                avatar == 3 ? R.drawable.ic_avatar_3 : R.drawable.ic_avatar_1;
        return new Provider(c.getInt(c.getColumnIndexOrThrow("provider_id")),
                c.getString(c.getColumnIndexOrThrow("name")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getFloat(c.getColumnIndexOrThrow("rating")),
                c.getInt(c.getColumnIndexOrThrow("experience")),
                c.getInt(c.getColumnIndexOrThrow("price")),
                c.getString(c.getColumnIndexOrThrow("description")),
                "Demo slots: 10:00 AM, 2:00 PM, 5:00 PM", image);
    }
}
