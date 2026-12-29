package com.sayanthrock.colorosthemes.lsposed;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/**
 * Local persistence for customer-created and imported "My Themes" inside the app.
 */
public final class MyThemesStore {

    private static final String PREFS = "rock_my_themes_v1";
    private static final String KEY_LIST = "saved_themes";
    private static final int MAX_SAVED = 30;

    private MyThemesStore() { }

    public static List<ThemePackCodec.ThemePack> list(Context context) {
        List<ThemePackCodec.ThemePack> out = new ArrayList<>();
        String raw = prefs(context).getString(KEY_LIST, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                try {
                    out.add(ThemePackCodec.fromJson(arr.getString(i)));
                } catch (Exception ignored) { }
            }
        } catch (Exception ignored) { }
        return out;
    }

    public static void save(Context context, ThemePackCodec.ThemePack pack) {
        List<ThemePackCodec.ThemePack> current = list(context);
        List<ThemePackCodec.ThemePack> next = new ArrayList<>();
        pack.builtIn = false;
        next.add(pack);
        for (ThemePackCodec.ThemePack existing : current) {
            if (!existing.id.equals(pack.id) && next.size() < MAX_SAVED) {
                next.add(existing);
            }
        }
        persist(context, next);
    }

    public static void delete(Context context, String id) {
        List<ThemePackCodec.ThemePack> current = list(context);
        List<ThemePackCodec.ThemePack> next = new ArrayList<>();
        for (ThemePackCodec.ThemePack existing : current) {
            if (!existing.id.equals(id)) next.add(existing);
        }
        persist(context, next);
    }

    private static void persist(Context context, List<ThemePackCodec.ThemePack> list) {
        JSONArray arr = new JSONArray();
        for (ThemePackCodec.ThemePack t : list) {
            arr.put(ThemePackCodec.toJson(t).toString());
        }
        prefs(context).edit().putString(KEY_LIST, arr.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
