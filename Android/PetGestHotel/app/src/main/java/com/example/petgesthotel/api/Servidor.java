package com.example.petgesthotel.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

/**
 * Endereço da API escolhido no menu de configuração (ver ConfigServidor).
 *
 * Fica guardado nas SharedPreferences ("servidor"), separado da sessão: terminar sessão
 * não esquece o servidor. Enquanto o utilizador não escolher nenhum, usa-se o da equipa.
 * O ApiClient junta o caminho de cada pedido a este endereço (ex.: getUrl() + "auth/login")
 * e o TempoReal liga-se ao Mosquitto na mesma máquina.
 */
public final class Servidor {

    /** Servidor da equipa (precisa da VPN da escola). É o endereço por defeito. */
    public static final String ESCOLA = "http://172.22.21.205/PetGestHotel/petgesthotel/backend/web/api/";

    /** WAMP do próprio PC, visto de dentro do emulador (10.0.2.2 = o PC). Para desenvolver sem VPN. */
    public static final String WAMP_EMULADOR = "http://10.0.2.2/Projeto/PetGestHotel/petgesthotel/backend/web/api/";

    private static final String PREFS = "servidor";
    private static final String URL_API = "url_api";

    /** Cópia em memória: os pedidos leem o endereço muitas vezes, assim não vão sempre ao ficheiro. */
    private static String url;

    private Servidor() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Endereço base da API, sempre acabado em "/". */
    public static synchronized String getUrl(Context context) {
        if (url == null) {
            url = prefs(context).getString(URL_API, ESCOLA);
        }
        return url;
    }

    /** Guarda o endereço (já normalizado, ver normalizar) e passa a usá-lo logo. */
    public static synchronized void guardar(Context context, String novoUrl) {
        url = novoUrl;
        prefs(context).edit().putString(URL_API, novoUrl).apply();
    }

    /**
     * Máquina do servidor (ex.: "172.22.21.205"), para o Mosquitto.
     * Sem Context: o TempoReal só liga depois de o ApiClient ter feito um pedido
     * (a lista de conversas), e esse pedido já leu o endereço para a memória.
     */
    public static synchronized String getHost() {
        return Uri.parse(url != null ? url : ESCOLA).getHost();
    }

    /**
     * Aceita o que o utilizador escreveu e devolve o endereço como a app o usa,
     * ou null se não servir:
     * - sem "http://" ou "https://" à frente, junta "http://" (os nossos servidores não têm HTTPS);
     * - junta a "/" do fim, porque os pedidos fazem endereço + caminho.
     * Ex.: "192.168.1.10/api" passa a "http://192.168.1.10/api/".
     */
    public static String normalizar(String texto) {
        if (texto == null) {
            return null;
        }
        String endereco = texto.trim();
        if (endereco.isEmpty() || endereco.contains(" ")) {
            return null;
        }
        String minusculas = endereco.toLowerCase();
        if (!minusculas.startsWith("http://") && !minusculas.startsWith("https://")) {
            endereco = "http://" + endereco;
        }
        if (!endereco.endsWith("/")) {
            endereco = endereco + "/";
        }
        String host = Uri.parse(endereco).getHost();
        return host == null || host.isEmpty() ? null : endereco;
    }
}
