package com.example.petgesthotel.api;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.util.LruCache;
import android.widget.ImageView;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.toolbox.HttpHeaderParser;
import com.android.volley.toolbox.ImageRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.JsonRequest;
import com.android.volley.toolbox.Volley;
import com.example.petgesthotel.LoginActivity;
import com.example.petgesthotel.modelo.Animal;
import com.example.petgesthotel.modelo.Raca;
import com.example.petgesthotel.modelo.User;
import com.example.petgesthotel.modelo.UserProfile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    /** Resposta com só uma mensagem para mostrar: {"message": "..."}. */
    public interface MensagemCallback {
        void onSucesso(String mensagem);

        void onErro(ApiErro erro);
    }

    /** Resposta dos pedidos com sessão iniciada (perfil, animais, raças). */
    public interface Callback<T> {
        void onSucesso(T resultado);

        void onErro(ApiErro erro);
    }

    /** Transforma o corpo da resposta (texto JSON) no objeto que o ecrã quer. */
    private interface Conversor<T> {
        T converter(String corpo) throws JSONException;
    }

    private static ApiClient instancia;
    private final Context contexto;
    private final RequestQueue fila;
    /** Fotografias já descarregadas (as 40 mais recentes), para não as pedir sempre que a lista aparece. */
    private final LruCache<String, Bitmap> imagens = new LruCache<>(40);
    /** As raças quase nunca mudam: pedem-se uma vez por arranque da app. */
    private List<Raca> racas;

    private ApiClient(Context context) {
        // contexto da aplicação: a fila vive mais tempo do que qualquer Activity
        contexto = context.getApplicationContext();
        fila = Volley.newRequestQueue(contexto);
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

    /**
     * POST api/auth/forgot-password. O servidor envia o e-mail com o link para escolher
     * uma password nova (a página é a do site). A resposta é igual quer o e-mail tenha
     * conta quer não.
     */
    public void recuperarPassword(String email, MensagemCallback callback) {
        JSONObject corpo = new JSONObject();
        try {
            corpo.put("email", email);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.POST,
                BASE_URL + "auth/forgot-password",
                corpo,
                resposta -> callback.onSucesso(resposta.optString("message")),
                erro -> callback.onErro(ApiErro.de(erro))
        );
        // enviar o e-mail pelo Gmail pode demorar uns segundos: dá mais tempo e não repete
        // (repetir mandava dois e-mails)
        pedido.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS * 2, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        fila.add(pedido);
    }

    /**
     * POST api/auth/logout. O servidor apaga o token, que deixa de servir em qualquer dispositivo.
     * Não tem callback: a app termina a sessão local logo, sem esperar pela resposta
     * (sem rede o utilizador tem de conseguir sair na mesma).
     */
    public void logout(String token) {
        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.POST,
                BASE_URL + "auth/logout",
                null,
                resposta -> { },
                erro -> { }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> cabecalhos = new HashMap<>();
                cabecalhos.put("Authorization", "Bearer " + token);
                return cabecalhos;
            }
        };
        pedido.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        fila.add(pedido);
    }

    // ---- Perfil ----

    /** GET api/auth/me: dados da conta e do perfil. */
    public void getPerfil(Callback<User> callback) {
        pedir(Request.Method.GET, "auth/me", null, corpo -> User.fromJson(new JSONObject(corpo)), callback);
    }

    /** PUT api/auth/me. Com dados inválidos dá 422 com o erro de cada campo (erro.errosCampos). */
    public void guardarPerfil(UserProfile perfil, Callback<User> callback) {
        pedir(Request.Method.PUT, "auth/me", perfil.toJson(), corpo -> User.fromJson(new JSONObject(corpo)), callback);
    }

    // ---- Animais ----

    /** GET api/animais: os animais do utilizador, por nome. */
    public void listarAnimais(Callback<List<Animal>> callback) {
        pedir(Request.Method.GET, "animais", null, corpo -> {
            JSONArray lista = new JSONArray(corpo);
            List<Animal> animais = new ArrayList<>();
            for (int i = 0; i < lista.length(); i++) {
                animais.add(Animal.fromJson(lista.getJSONObject(i)));
            }
            return animais;
        }, callback);
    }

    /** POST api/animais (animal novo) ou PUT api/animais/{id}. Devolve o animal como ficou gravado. */
    public void guardarAnimal(Animal animal, Callback<Animal> callback) {
        int metodo = animal.isNovo() ? Request.Method.POST : Request.Method.PUT;
        String caminho = animal.isNovo() ? "animais" : "animais/" + animal.getId();
        pedir(metodo, caminho, animal.toJson(), corpo -> Animal.fromJson(new JSONObject(corpo)), callback);
    }

    /**
     * DELETE api/animais/{id}. Como no site: se o animal já teve reservas fica arquivado,
     * senão é apagado. Nos dois casos deixa de aparecer na lista. A resposta não tem corpo.
     */
    public void apagarAnimal(int id, Callback<Void> callback) {
        pedir(Request.Method.DELETE, "animais/" + id, null, corpo -> null, callback);
    }

    /** GET api/racas (todas, por nome). Depois do primeiro pedido vêm da memória. */
    public void listarRacas(Callback<List<Raca>> callback) {
        if (racas != null) {
            callback.onSucesso(racas);
            return;
        }
        pedir(Request.Method.GET, "racas", null, corpo -> {
            JSONArray lista = new JSONArray(corpo);
            List<Raca> resultado = new ArrayList<>();
            for (int i = 0; i < lista.length(); i++) {
                resultado.add(Raca.fromJson(lista.getJSONObject(i)));
            }
            racas = Collections.unmodifiableList(resultado);
            return racas;
        }, callback);
    }

    /**
     * Mostra a fotografia de um animal. O endereço precisa do token (a foto só é dada ao dono),
     * por isso não dá para usar um ImageView normal com o URL. Se a View já estiver a mostrar
     * outro animal quando a foto chegar (listas reaproveitam as Views), a foto é ignorada.
     */
    public void carregarImagem(String url, ImageView destino) {
        destino.setTag(url);
        Bitmap guardada = imagens.get(url);
        if (guardada != null) {
            destino.setImageBitmap(guardada);
            return;
        }
        String token = Sessao.getToken(contexto);
        ImageRequest pedido = new ImageRequest(url, bitmap -> {
            imagens.put(url, bitmap);
            if (url.equals(destino.getTag())) {
                destino.setImageBitmap(bitmap);
            }
        }, 400, 400, ImageView.ScaleType.CENTER_CROP, Bitmap.Config.RGB_565, erro -> {
            // sem foto fica o ícone que já lá estava
        }) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> cabecalhos = new HashMap<>();
                cabecalhos.put("Authorization", "Bearer " + token);
                return cabecalhos;
            }
        };
        fila.add(pedido);
    }

    /**
     * Pedido com o token da sessão. A resposta chega em texto e o conversor transforma-a
     * no objeto que o ecrã quer. Um 401 quer dizer que o token já não vale (por exemplo,
     * terminou a sessão noutro telemóvel): a app volta ao login em vez de mostrar o erro.
     */
    private <T> void pedir(int metodo, String caminho, JSONObject corpo, Conversor<T> conversor,
                           Callback<T> callback) {
        PedidoAutenticado pedido = new PedidoAutenticado(metodo, caminho, corpo, Sessao.getToken(contexto),
                resposta -> {
                    T resultado;
                    try {
                        resultado = conversor.converter(resposta);
                    } catch (JSONException e) {
                        callback.onErro(ApiErro.respostaInvalida());
                        return;
                    }
                    callback.onSucesso(resultado);
                },
                erro -> {
                    ApiErro apiErro = ApiErro.de(erro);
                    if (apiErro.status == 401) {
                        sessaoExpirada();
                        return;
                    }
                    callback.onErro(apiErro);
                });
        fila.add(pedido);
    }

    private void sessaoExpirada() {
        // vários pedidos podem dar 401 ao mesmo tempo: só o primeiro volta ao login
        if (!Sessao.temSessao(contexto)) {
            return;
        }
        Sessao.terminar(contexto);
        Intent intent = new Intent(contexto, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra(LoginActivity.EXTRA_SESSAO_EXPIRADA, true);
        contexto.startActivity(intent);
    }

    /**
     * Pedido JSON com "Authorization: Bearer <token>" que devolve o corpo em texto:
     * as respostas tanto podem ser um objeto, uma lista ou vazias (o DELETE dá 204).
     */
    private static class PedidoAutenticado extends JsonRequest<String> {

        private final String token;

        PedidoAutenticado(int metodo, String caminho, JSONObject corpo, String token,
                          Response.Listener<String> sucesso, Response.ErrorListener erro) {
            super(metodo, BASE_URL + caminho, corpo == null ? null : corpo.toString(), sucesso, erro);
            this.token = token;
            // os dados mudam (ex.: depois de editar um animal): nunca usar uma resposta guardada
            setShouldCache(false);
            setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        }

        @Override
        public Map<String, String> getHeaders() {
            Map<String, String> cabecalhos = new HashMap<>();
            cabecalhos.put("Authorization", "Bearer " + token);
            cabecalhos.put("Accept", "application/json");
            return cabecalhos;
        }

        @Override
        protected Response<String> parseNetworkResponse(NetworkResponse resposta) {
            String corpo = resposta.data == null ? "" : new String(resposta.data, StandardCharsets.UTF_8);
            return Response.success(corpo, HttpHeaderParser.parseCacheHeaders(resposta));
        }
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
