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
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.example.petgesthotel.LoginActivity;
import com.example.petgesthotel.modelo.Animal;
import com.example.petgesthotel.modelo.Conversa;
import com.example.petgesthotel.modelo.Documento;
import com.example.petgesthotel.modelo.Mensagem;
import com.example.petgesthotel.modelo.Notificacao;
import com.example.petgesthotel.modelo.Quarto;
import com.example.petgesthotel.modelo.Raca;
import com.example.petgesthotel.modelo.ServicoExtra;
import com.example.petgesthotel.modelo.User;
import com.example.petgesthotel.modelo.UserProfile;
import com.example.petgesthotel.modelo.Avaliacao;
import com.example.petgesthotel.modelo.Booking;
import com.example.petgesthotel.modelo.BookingAnimal;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    private static final String WAMP_LOCAL = "http://10.0.2.2/Projeto/PetGestHotel/petgesthotel/backend/web/api/";

    /**
     * Endereço base da API: todos os pedidos são BASE_URL + caminho (ex.: "auth/login").
     * Para mudar de servidor basta trocar esta linha. Um endereço novo tem de ser
     * juntado também a res/xml/network_security_config.xml (por ser HTTP).
     */
    public static final String BASE_URL = SERVIDOR;

    /** 10 s de espera e sem repetir: repetir um registo criava a conta e depois dizia "já existe". */
    private static final int TIMEOUT_MS = 10000;
    /** Enviar e descarregar ficheiros pode demorar mais, sobretudo com dados móveis. */
    private static final int TIMEOUT_ENVIO_MS = 45000;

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

    // ---- Servidor ----

    /**
     * Endereço completo de um pedido: o servidor escolhido no menu de configuração
     * (ver Servidor) + o caminho (ex.: "auth/login").
     */
    private String url(String caminho) {
        return Servidor.getUrl(contexto) + caminho;
    }

    /**
     * Chamado quando o utilizador escolhe outro servidor: esquece o que veio do antigo
     * (raças e fotografias guardadas) e cancela os pedidos que ainda iam para lá.
     */
    public void servidorMudou() {
        fila.cancelAll(pedido -> true);
        racas = null;
        imagens.evictAll();
    }

    /**
     * Testa o endereço antes de o guardar: pede api/auth/me sem token.
     * A API responde 401 ("falta o login"), e isso chega para saber que está lá.
     * - 200 ou 401: a API do PetGestHotel respondeu;
     * - 0: nem chegou ao servidor (endereço errado, sem VPN, servidor desligado);
     * - outro código (ex.: 404): há um servidor, mas o caminho da API está errado.
     */
    public void testarServidor(String urlServidor, Callback<Integer> callback) {
        StringRequest pedido = new StringRequest(Request.Method.GET, urlServidor + "auth/me",
                resposta -> callback.onSucesso(200),
                erro -> {
                    ApiErro apiErro = ApiErro.de(erro);
                    if (apiErro.status == 401) {
                        callback.onSucesso(401);
                    } else {
                        callback.onErro(apiErro);
                    }
                });
        pedido.setShouldCache(false);
        pedido.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        fila.add(pedido);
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
                url("auth/forgot-password"),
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
                url("auth/logout"),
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

    // ---- Fotografias e documentos (multipart, como o formulário do site) ----

    /** POST api/auth/me/foto: troca a fotografia de perfil. Devolve o utilizador com o "avatar_url" novo. */
    public void enviarAvatar(Ficheiro foto, Callback<User> callback) {
        enviar("auth/me/foto", "foto", foto, corpo -> User.fromJson(new JSONObject(corpo)), callback);
    }

    /** DELETE api/auth/me/foto: volta às iniciais. */
    public void removerAvatar(Callback<User> callback) {
        pedir(Request.Method.DELETE, "auth/me/foto", null, corpo -> User.fromJson(new JSONObject(corpo)), callback);
    }

    /** POST api/animais/{id}/foto. Devolve o animal com o "foto_url" novo. */
    public void enviarFotoAnimal(int idAnimal, Ficheiro foto, Callback<Animal> callback) {
        enviar("animais/" + idAnimal + "/foto", "foto", foto,
                corpo -> Animal.fromJson(new JSONObject(corpo)), callback);
    }

    /** DELETE api/animais/{id}/foto. */
    public void removerFotoAnimal(int idAnimal, Callback<Animal> callback) {
        pedir(Request.Method.DELETE, "animais/" + idAnimal + "/foto", null,
                corpo -> Animal.fromJson(new JSONObject(corpo)), callback);
    }

    /** GET api/animais/{id}/documentos: os documentos de vacinas do animal. */
    public void listarDocumentos(int idAnimal, Callback<List<Documento>> callback) {
        pedir(Request.Method.GET, "animais/" + idAnimal + "/documentos", null, ApiClient::lerDocumentos, callback);
    }

    /** POST api/animais/{id}/documentos (um de cada vez). Devolve a lista já com o novo. */
    public void enviarDocumento(int idAnimal, Ficheiro documento, Callback<List<Documento>> callback) {
        enviar("animais/" + idAnimal + "/documentos", "documentos", documento, ApiClient::lerDocumentos, callback);
    }

    /** DELETE api/animais/{id}/documentos/{doc}. */
    public void removerDocumento(int idAnimal, int idDocumento, Callback<Void> callback) {
        pedir(Request.Method.DELETE, "animais/" + idAnimal + "/documentos/" + idDocumento, null,
                corpo -> null, callback);
    }

    private static List<Documento> lerDocumentos(String corpo) throws JSONException {
        JSONArray lista = new JSONObject(corpo).getJSONArray("documentos");
        List<Documento> documentos = new ArrayList<>();
        for (int i = 0; i < lista.length(); i++) {
            documentos.add(Documento.fromJson(lista.getJSONObject(i)));
        }
        return documentos;
    }

    /** Descarrega um ficheiro que precisa do token (ex.: o "url" de um documento), para o abrir noutra app. */
    public void descarregar(String url, Callback<byte[]> callback) {
        Request<byte[]> pedido = new Request<byte[]>(Request.Method.GET, url, erro -> {
            ApiErro apiErro = ApiErro.de(erro);
            if (apiErro.status == 401) {
                sessaoExpirada();
                return;
            }
            callback.onErro(apiErro);
        }) {
            @Override
            public Map<String, String> getHeaders() {
                return cabecalhos(Sessao.getToken(contexto));
            }

            @Override
            protected Response<byte[]> parseNetworkResponse(NetworkResponse resposta) {
                return Response.success(resposta.data, HttpHeaderParser.parseCacheHeaders(resposta));
            }

            @Override
            protected void deliverResponse(byte[] dados) {
                callback.onSucesso(dados);
            }
        };
        pedido.setShouldCache(false);
        pedido.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_ENVIO_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        fila.add(pedido);
    }

    /** Pedido multipart com um ficheiro no campo indicado. */
    private <T> void enviar(String caminho, String campo, Ficheiro ficheiro, Conversor<T> conversor,
                            Callback<T> callback) {
        fila.add(new PedidoFicheiro(url(caminho), campo, ficheiro, Sessao.getToken(contexto),
                sucesso(conversor, callback), erro(callback)));
    }

    // ---- Chat (uma conversa por reserva confirmada, com o colaborador que a acompanha) ----

    /** GET api/conversas: as conversas do cliente, a mais recente primeiro. */
    public void listarConversas(Callback<List<Conversa>> callback) {
        pedir(Request.Method.GET, "conversas", null, corpo -> {
            JSONArray lista = new JSONArray(corpo);
            List<Conversa> conversas = new ArrayList<>();
            for (int i = 0; i < lista.length(); i++) {
                conversas.add(Conversa.fromJson(lista.getJSONObject(i)));
            }
            return conversas;
        }, callback);
    }

    /** A conversa e as mensagens dela, que é o que GET api/conversas/{id} devolve. */
    public static class ConversaCompleta {
        public final Conversa conversa;
        public final List<Mensagem> mensagens;

        ConversaCompleta(Conversa conversa, List<Mensagem> mensagens) {
            this.conversa = conversa;
            this.mensagens = mensagens;
        }
    }

    /** GET api/conversas/{id}: o cabeçalho da conversa e todas as mensagens. */
    public void abrirConversa(int id, Callback<ConversaCompleta> callback) {
        pedir(Request.Method.GET, "conversas/" + id, null, corpo -> {
            JSONObject json = new JSONObject(corpo);
            return new ConversaCompleta(Conversa.fromJson(json), lerMensagens(json.getJSONArray("mensagens")));
        }, callback);
    }

    /**
     * GET api/conversas/{id}/mensagens?depois={idMensagem}: só as que chegaram depois da última
     * que a app já tem. É o que se pede quando o Mosquitto avisa que há uma mensagem nova.
     */
    public void mensagensDepois(int idConversa, int depois, Callback<List<Mensagem>> callback) {
        pedir(Request.Method.GET, "conversas/" + idConversa + "/mensagens?depois=" + depois, null,
                corpo -> lerMensagens(new JSONArray(corpo)), callback);
    }

    /** POST api/conversas/{id}/mensagens. Devolve a mensagem criada; 422 se não se pode escrever. */
    public void enviarMensagem(int idConversa, String texto, Callback<Mensagem> callback) {
        JSONObject corpo = new JSONObject();
        try {
            corpo.put("texto", texto);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        pedir(Request.Method.POST, "conversas/" + idConversa + "/mensagens", corpo,
                resposta -> Mensagem.fromJson(new JSONObject(resposta)), callback);
    }

    /**
     * POST api/conversas/{id}/lida: marca tudo como lido (e a notificação dessa conversa).
     * Sem callback: se falhar, as mensagens só continuam a contar como novas.
     */
    public void marcarConversaLida(int idConversa) {
        fila.add(new PedidoAutenticado(Request.Method.POST, url("conversas/" + idConversa + "/lida"), null,
                Sessao.getToken(contexto), resposta -> { }, erro -> { }));
    }

    // ---- Notificações (as mesmas do sino do site) ----

    /** GET api/notificacoes: as 30 mais recentes, primeiro as que estão por ler. */
    public void listarNotificacoes(Callback<List<Notificacao>> callback) {
        pedir(Request.Method.GET, "notificacoes", null, corpo -> {
            JSONArray lista = new JSONObject(corpo).getJSONArray("itens");
            List<Notificacao> notificacoes = new ArrayList<>();
            for (int i = 0; i < lista.length(); i++) {
                notificacoes.add(Notificacao.fromJson(lista.getJSONObject(i)));
            }
            return notificacoes;
        }, callback);
    }

    /** POST api/notificacoes/{id}/lida. Sem callback: se falhar, só continua a aparecer por ler. */
    public void marcarNotificacaoLida(int id) {
        fila.add(new PedidoAutenticado(Request.Method.POST, url("notificacoes/" + id + "/lida"), null,
                Sessao.getToken(contexto), resposta -> { }, erro -> { }));
    }

    private static List<Mensagem> lerMensagens(JSONArray lista) throws JSONException {
        List<Mensagem> mensagens = new ArrayList<>();
        for (int i = 0; i < lista.length(); i++) {
            mensagens.add(Mensagem.fromJson(lista.getJSONObject(i)));
        }
        return mensagens;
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
        carregarImagem(url, destino, 400, ImageView.ScaleType.CENTER_CROP);
    }

    /**
     * O mesmo, com outro tamanho: as fotografias do chat mostram-se inteiras e maiores
     * (lado = o maior lado com que a imagem fica em memória).
     */
    public void carregarImagem(String url, ImageView destino, int lado, ImageView.ScaleType escala) {
        destino.setTag(url);
        // a mesma foto pode estar em memória noutro tamanho (ex.: o avatar pequeno)
        String chave = lado == 400 ? url : url + "@" + lado;
        Bitmap guardada = imagens.get(chave);
        if (guardada != null) {
            destino.setImageBitmap(guardada);
            return;
        }
        String token = Sessao.getToken(contexto);
        ImageRequest pedido = new ImageRequest(url, bitmap -> {
            imagens.put(chave, bitmap);
            if (url.equals(destino.getTag())) {
                destino.setImageBitmap(bitmap);
            }
        }, lado, lado, escala, Bitmap.Config.RGB_565, erro -> {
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
        fila.add(new PedidoAutenticado(metodo, url(caminho), corpo, Sessao.getToken(contexto),
                sucesso(conversor, callback), erro(callback)));
    }

    private static <T> Response.Listener<String> sucesso(Conversor<T> conversor, Callback<T> callback) {
        return resposta -> {
            T resultado;
            try {
                resultado = conversor.converter(resposta);
            } catch (JSONException e) {
                callback.onErro(ApiErro.respostaInvalida());
                return;
            }
            callback.onSucesso(resultado);
        };
    }

    private Response.ErrorListener erro(Callback<?> callback) {
        return erro -> {
            ApiErro apiErro = ApiErro.de(erro);
            if (apiErro.status == 401) {
                sessaoExpirada();
                return;
            }
            callback.onErro(apiErro);
        };
    }

    private static Map<String, String> cabecalhos(String token) {
        Map<String, String> cabecalhos = new HashMap<>();
        cabecalhos.put("Authorization", "Bearer " + token);
        cabecalhos.put("Accept", "application/json");
        return cabecalhos;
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

        PedidoAutenticado(int metodo, String url, JSONObject corpo, String token,
                          Response.Listener<String> sucesso, Response.ErrorListener erro) {
            super(metodo, url, corpo == null ? null : corpo.toString(), sucesso, erro);
            this.token = token;
            // os dados mudam (ex.: depois de editar um animal): nunca usar uma resposta guardada
            setShouldCache(false);
            setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        }

        @Override
        public Map<String, String> getHeaders() {
            return cabecalhos(token);
        }

        @Override
        protected Response<String> parseNetworkResponse(NetworkResponse resposta) {
            return Response.success(texto(resposta), HttpHeaderParser.parseCacheHeaders(resposta));
        }
    }

    private static String texto(NetworkResponse resposta) {
        return resposta.data == null ? "" : new String(resposta.data, StandardCharsets.UTF_8);
    }

    /**
     * POST multipart/form-data com um ficheiro, igual ao que o browser envia no formulário do site.
     * O PHP recebe-o em $_FILES, por isso o servidor valida-o com as mesmas regras.
     */
    private static class PedidoFicheiro extends Request<String> {

        private static final String FIM_LINHA = "\r\n";

        private final String token;
        private final String fronteira = "PetGest" + UUID.randomUUID().toString().replace("-", "");
        private final byte[] corpo;
        private final Response.Listener<String> sucesso;

        PedidoFicheiro(String url, String campo, Ficheiro ficheiro, String token,
                       Response.Listener<String> sucesso, Response.ErrorListener erro) {
            super(Request.Method.POST, url, erro);
            this.token = token;
            this.sucesso = sucesso;
            this.corpo = montarCorpo(campo, ficheiro);
            setShouldCache(false);
            // enviar uma fotografia com rede fraca demora: mais tempo e, como sempre, sem repetir
            setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_ENVIO_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        }

        private byte[] montarCorpo(String campo, Ficheiro ficheiro) {
            // aspas e mudanças de linha no nome partiam o cabeçalho
            String nome = ficheiro.nome.replaceAll("[\"\\r\\n\\\\]", "_");
            String cabecalho = "--" + fronteira + FIM_LINHA
                    + "Content-Disposition: form-data; name=\"" + campo + "\"; filename=\"" + nome + "\"" + FIM_LINHA
                    + "Content-Type: " + ficheiro.mime + FIM_LINHA + FIM_LINHA;
            String fim = FIM_LINHA + "--" + fronteira + "--" + FIM_LINHA;
            ByteArrayOutputStream saida = new ByteArrayOutputStream(ficheiro.dados.length + 512);
            saida.write(cabecalho.getBytes(StandardCharsets.UTF_8), 0, cabecalho.getBytes(StandardCharsets.UTF_8).length);
            saida.write(ficheiro.dados, 0, ficheiro.dados.length);
            saida.write(fim.getBytes(StandardCharsets.UTF_8), 0, fim.getBytes(StandardCharsets.UTF_8).length);
            return saida.toByteArray();
        }

        @Override
        public String getBodyContentType() {
            return "multipart/form-data; boundary=" + fronteira;
        }

        @Override
        public byte[] getBody() {
            return corpo;
        }

        @Override
        public Map<String, String> getHeaders() {
            return cabecalhos(token);
        }

        @Override
        protected Response<String> parseNetworkResponse(NetworkResponse resposta) {
            return Response.success(texto(resposta), HttpHeaderParser.parseCacheHeaders(resposta));
        }

        @Override
        protected void deliverResponse(String resposta) {
            sucesso.onResponse(resposta);
        }
    }

    private void pedidoAuth(String caminho, JSONObject corpo, AuthCallback callback) {
        JsonObjectRequest pedido = new JsonObjectRequest(
                Request.Method.POST,
                url(caminho),
                corpo,
                resposta -> callback.onSucesso(resposta.optString("token"), resposta.optJSONObject("user")),
                erro -> callback.onErro(ApiErro.de(erro))
        );
        pedido.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        fila.add(pedido);
    }

    public void listarReservasAtivas(Callback<List<Booking>> callback) {
        pedir(Request.Method.GET, "bookings/ativas", null, ApiClient::lerBookings, callback);
    }

    /** GET api/bookings/passadas: as concluídas, rejeitadas e canceladas. */
    public void listarReservasPassadas(Callback<List<Booking>> callback) {
        pedir(Request.Method.GET, "bookings/passadas", null, ApiClient::lerBookings, callback);
    }

    /** POST api/bookings: cria uma nova reserva. */
    public void criarReserva(String dataInicio, String dataFim, List<BookingAnimal> animais,
                             Callback<Booking> callback) {
        pedir(Request.Method.POST, "bookings", corpoReserva(dataInicio, dataFim, animais),
                resposta -> Booking.fromJson(new JSONObject(resposta)), callback);
    }

    /**
     * PUT api/bookings/{id}: altera uma reserva pendente. "animais" tem de trazer TODOS os animais
     * da reserva, porque a API troca a lista antiga por esta (quem não vier sai da reserva).
     */
    public void atualizarReserva(int bookingId, String dataInicio, String dataFim,
                                 List<BookingAnimal> animais, Callback<Booking> callback) {
        pedir(Request.Method.PUT, "bookings/" + bookingId, corpoReserva(dataInicio, dataFim, animais),
                resposta -> Booking.fromJson(new JSONObject(resposta)), callback);
    }

    private static JSONObject corpoReserva(String dataInicio, String dataFim, List<BookingAnimal> animais) {
        try {
            JSONArray lista = new JSONArray();
            for (BookingAnimal animal : animais) {
                lista.put(animal.toJson());
            }
            return new JSONObject()
                    .put("datainicio", dataInicio)
                    .put("datafim", dataFim)
                    .put("animais", lista);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** POST api/bookings/{id}/cancelar: cancela uma reserva pendente/confirmada sem fatura. */
    public void cancelarReserva(int bookingId, Callback<Booking> callback) {
        pedir(Request.Method.POST, "bookings/" + bookingId + "/cancelar", null,
                resposta -> Booking.fromJson(new JSONObject(resposta)),
                callback);
    }

    public void listarQuartos(Callback<List<Quarto>> callback) {
        pedir(Request.Method.GET, "quartos", null, ApiClient::lerQuartos, callback);
    }

    public void listarServicosExtras(Callback<List<ServicoExtra>> callback) {
        pedir(Request.Method.GET, "servicos-extras", null, ApiClient::lerServicosExtras, callback);
    }

    private static List<Booking> lerBookings(String corpo) throws JSONException {
        JSONArray lista = new JSONArray(corpo);
        List<Booking> bookings = new ArrayList<>();
        for (int i = 0; i < lista.length(); i++) {
            bookings.add(Booking.fromJson(lista.getJSONObject(i)));
        }
        return bookings;
    }

    private static List<Quarto> lerQuartos(String corpo) throws JSONException {
        JSONArray arr = new JSONArray(corpo);
        List<Quarto> lista = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            lista.add(Quarto.fromJson(arr.getJSONObject(i)));
        }
        return lista;
    }

    private static List<ServicoExtra> lerServicosExtras(String corpo) throws JSONException {
        JSONArray arr = new JSONArray(corpo);
        List<ServicoExtra> lista = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            lista.add(ServicoExtra.fromJson(arr.getJSONObject(i)));
        }
        return lista;
    }

    // ---- Avaliações ----

    /** GET api/avaliacoes: as avaliações que o cliente já fez. */
    public void listarAvaliacoes(Callback<List<Avaliacao>> callback) {
        pedir(Request.Method.GET, "avaliacoes", null, Avaliacao::lista, callback);
    }

    /** POST api/avaliacoes: avalia uma reserva concluída (só uma vez por reserva). */
    public void criarAvaliacao(int bookingId, int estrelas, String comentario, Callback<Avaliacao> callback) {
        JSONObject corpo = corpoAvaliacao(estrelas, comentario);
        try {
            corpo.put("id_booking", bookingId);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        pedir(Request.Method.POST, "avaliacoes", corpo,
                resposta -> Avaliacao.fromJson(new JSONObject(resposta)), callback);
    }

    /** PUT api/avaliacoes/{id}: muda as estrelas e o comentário. */
    public void atualizarAvaliacao(int id, int estrelas, String comentario, Callback<Avaliacao> callback) {
        pedir(Request.Method.PUT, "avaliacoes/" + id, corpoAvaliacao(estrelas, comentario),
                resposta -> Avaliacao.fromJson(new JSONObject(resposta)), callback);
    }

    /** DELETE api/avaliacoes/{id}. */
    public void apagarAvaliacao(int id, Callback<Void> callback) {
        pedir(Request.Method.DELETE, "avaliacoes/" + id, null, resposta -> null, callback);
    }

    private static JSONObject corpoAvaliacao(int estrelas, String comentario) {
        try {
            return new JSONObject()
                    .put("classificacao", estrelas)
                    .put("comentario", comentario);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** GET api/bookings/{id}: a reserva com o quarto e os serviços de cada animal. */
    public void obterReserva(int bookingId, Callback<Booking> callback) {
        pedir(Request.Method.GET, "bookings/" + bookingId, null,
                resposta -> Booking.fromJson(new JSONObject(resposta)),
                callback);
    }
}
