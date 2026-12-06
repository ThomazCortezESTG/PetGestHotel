package com.example.petgesthotel.api;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Pedidos à API REST do PetGestHotel (backend/modules/api no projeto Yii).
 *
 * Singleton: a app inteira partilha a mesma fila de pedidos do Volley.
 * As respostas chegam já na thread principal, por isso os callbacks podem mexer nos ecrãs.
 */
public class ApiClient {

    /** Servidor da equipa (precisa da VPN da escola). */
    private static final String SERVIDOR = "http://172.22.21.205/PetGestHotel/petgesthotel/backend/web/api/";

    /** WAMP do próprio PC, visto de dentro do emulador (10.0.2.2 = o PC). Para desenvolver sem VPN. */
    private static final String WAMP_LOCAL = "http://10.0.2.2/PetGestHotel/petgesthotel/backend/web/api/";

    /**
     * Endereço base da API: todos os pedidos são BASE_URL + caminho (ex.: "auth/login").
     * Para mudar de servidor basta trocar esta linha. Um endereço novo tem de ser
     * juntado também a res/xml/network_security_config.xml (por ser HTTP).
     */
    public static final String BASE_URL = SERVIDOR;

    /** 10 s de espera e sem repetir: repetir um registo criava a conta e depois dizia "já existe". */
    private static final int TIMEOUT_MS = 10000;

    /** Resposta do login e do registo: {"token": "...", "user": {...}}. */
    public interface AuthCallback {
        void onSucesso(String token, JSONObject user);

        void onErro(ApiErro erro);
    }

    private static ApiClient instancia;
    private final RequestQueue fila;

    private ApiClient(Context context) {
        // contexto da aplicação: a fila vive mais tempo do que qualquer Activity
        fila = Volley.newRequestQueue(context.getApplicationContext());
    }

    public static synchronized ApiClient getInstance(Context context) {
        if (instancia == null) {
            instancia = new ApiClient(context);
        }
        return instancia;
    }

    /** POST api/auth/login. Aceita o nome de utilizador ou o e-mail. */
    public void login(String username, String password, AuthCallback callback) {
        JSONObject corpo = new JSONObject();
        try {
            corpo.put("username", username);
            corpo.put("password", password);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        pedidoAuth("auth/login", corpo, callback);
    }

    /** POST api/auth/register. A conta fica logo ativa e a resposta já traz o token. */
    public void registar(String username, String email, String password, String passwordRepeat,
                         AuthCallback callback) {
        JSONObject corpo = new JSONObject();
        try {
            corpo.put("username", username);
            corpo.put("email", email);
            corpo.put("password", password);
            corpo.put("password_repeat", passwordRepeat);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        pedidoAuth("auth/register", corpo, callback);
    }

    private void pedidoAuth(String caminho, JSONObject corpo, AuthCallback callback) {
        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.POST,
                BASE_URL + caminho,
                corpo,
                resposta -> callback.onSucesso(resposta.optString("token"), resposta.optJSONObject("user")),
                erro -> callback.onErro(ApiErro.de(erro))
        );
        pedido.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        fila.add(pedido);
    }
}
