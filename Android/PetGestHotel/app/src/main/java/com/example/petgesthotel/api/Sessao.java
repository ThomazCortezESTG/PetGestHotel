package com.example.petgesthotel.api;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.petgesthotel.db.AnimalDao;

import org.json.JSONObject;

/**
 * Sessão do utilizador na app: guarda o token da API (e alguns dados do utilizador)
 * nas SharedPreferences, para não ter de fazer login sempre que abre a app.
 * Os pedidos autenticados enviam o token no cabeçalho "Authorization: Bearer <token>".
 */
public final class Sessao {

    private static final String PREFS = "sessao";
    private static final String TOKEN = "token";
    private static final String USER_ID = "user_id";
    private static final String USERNAME = "username";
    private static final String EMAIL = "email";

    private Sessao() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void guardar(Context context, String token, JSONObject user) {
        SharedPreferences.Editor editor = prefs(context).edit().putString(TOKEN, token);
        if (user != null) {
            editor.putInt(USER_ID, user.optInt("id"))
                    .putString(USERNAME, user.optString("username"))
                    .putString(EMAIL, user.optString("email"));
        }
        editor.apply();
    }

    public static boolean temSessao(Context context) {
        String token = getToken(context);
        return token != null && !token.isEmpty();
    }

    public static String getToken(Context context) {

        return prefs(context).getString(TOKEN, null);
    }

    public static String getUsername(Context context) {
        return prefs(context).getString(USERNAME, null);
    }

    /** Esquece o token e os dados guardados (logout). */
    public static void terminar(Context context) {

        new Thread(() -> new AnimalDao(context).limpar()).start();

        prefs(context).edit().clear().apply();
    }
}
