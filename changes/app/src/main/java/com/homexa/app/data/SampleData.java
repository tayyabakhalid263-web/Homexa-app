package com.homexa.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import com.homexa.app.R;

/** Seeds the original 15 demonstration providers once, on creation or migration. */
final class SampleData {
    private SampleData() {}
    static void seedProviders(Context context, SQLiteDatabase db) {
        insert(context, db, 1, R.string.category_electrician, R.string.provider_ahmed_name, R.string.provider_ahmed_rating, R.string.provider_ahmed_exp, R.string.provider_ahmed_price, R.string.provider_ahmed_desc, 1);
        insert(context, db, 2, R.string.category_electrician, R.string.provider_bright_name, R.string.provider_bright_rating, R.string.provider_bright_exp, R.string.provider_bright_price, R.string.provider_bright_desc, 2);
        insert(context, db, 3, R.string.category_electrician, R.string.provider_power_name, R.string.provider_power_rating, R.string.provider_power_exp, R.string.provider_power_price, R.string.provider_power_desc, 3);
        insert(context, db, 4, R.string.category_plumber, R.string.provider_ali_name, R.string.provider_ali_rating, R.string.provider_ali_exp, R.string.provider_ali_price, R.string.provider_ali_desc, 1);
        insert(context, db, 5, R.string.category_plumber, R.string.provider_fresh_name, R.string.provider_fresh_rating, R.string.provider_fresh_exp, R.string.provider_fresh_price, R.string.provider_fresh_desc, 2);
        insert(context, db, 6, R.string.category_plumber, R.string.provider_aqua_name, R.string.provider_aqua_rating, R.string.provider_aqua_exp, R.string.provider_aqua_price, R.string.provider_aqua_desc, 3);
        insert(context, db, 7, R.string.category_ac_repair, R.string.provider_coolcare_name, R.string.provider_coolcare_rating, R.string.provider_coolcare_exp, R.string.provider_coolcare_price, R.string.provider_coolcare_desc, 1);
        insert(context, db, 8, R.string.category_ac_repair, R.string.provider_chill_name, R.string.provider_chill_rating, R.string.provider_chill_exp, R.string.provider_chill_price, R.string.provider_chill_desc, 2);
        insert(context, db, 9, R.string.category_ac_repair, R.string.provider_frost_name, R.string.provider_frost_rating, R.string.provider_frost_exp, R.string.provider_frost_price, R.string.provider_frost_desc, 3);
        insert(context, db, 10, R.string.category_cleaning, R.string.provider_sparkle_name, R.string.provider_sparkle_rating, R.string.provider_sparkle_exp, R.string.provider_sparkle_price, R.string.provider_sparkle_desc, 1);
        insert(context, db, 11, R.string.category_cleaning, R.string.provider_neat_name, R.string.provider_neat_rating, R.string.provider_neat_exp, R.string.provider_neat_price, R.string.provider_neat_desc, 2);
        insert(context, db, 12, R.string.category_cleaning, R.string.provider_glow_name, R.string.provider_glow_rating, R.string.provider_glow_exp, R.string.provider_glow_price, R.string.provider_glow_desc, 3);
        insert(context, db, 13, R.string.category_painting, R.string.provider_perfect_name, R.string.provider_perfect_rating, R.string.provider_perfect_exp, R.string.provider_perfect_price, R.string.provider_perfect_desc, 1);
        insert(context, db, 14, R.string.category_painting, R.string.provider_colorcraft_name, R.string.provider_colorcraft_rating, R.string.provider_colorcraft_exp, R.string.provider_colorcraft_price, R.string.provider_colorcraft_desc, 2);
        insert(context, db, 15, R.string.category_painting, R.string.provider_brush_name, R.string.provider_brush_rating, R.string.provider_brush_exp, R.string.provider_brush_price, R.string.provider_brush_desc, 3);
    }

    private static void insert(Context context, SQLiteDatabase db, int id, int category,
                               int name, int rating, int experience, int price, int description, int avatar) {
        ContentValues v = new ContentValues();
        v.put("provider_id", id);
        v.put("category", context.getString(category));
        v.put("name", context.getString(name));
        v.put("rating", Float.parseFloat(context.getString(rating)));
        v.put("experience", Integer.parseInt(context.getString(experience).replaceAll("[^0-9]", "")));
        v.put("price", Integer.parseInt(context.getString(price).replaceAll("[^0-9]", "")));
        v.put("description", context.getString(description));
        v.put("avatar", avatar);
        db.insertOrThrow("providers", null, v);
    }
}
