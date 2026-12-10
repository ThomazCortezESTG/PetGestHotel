package com.example.petgesthotel.api;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.eclipse.paho.client.mqttv3.IMqttActionListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Avisos em tempo real pelo Mosquitto (MQTT), como o chat do site.
 *
 * O servidor publica no tópico de cada conversa ("petgest/conversa/3") um aviso só com ids,
 * ex.: {"tipo":"mensagem","conversa":3,"mensagem":57}. O texto nunca vem por aqui (qualquer
 * pessoa pode subscrever os tópicos): quem recebe o aviso vai buscar as mensagens à API.
 *
 * Uma só ligação para a app inteira. Cada ecrã diz que tópicos quer ouvir (ouvir) e deixa
 * de os ouvir quando sai (deixarDeOuvir). Sem ninguém a ouvir, a ligação fecha.
 *
 * Se o Mosquitto estiver em baixo (ou bloqueado pela rede), o chat continua a funcionar:
 * os ecrãs veem isLigado() == false e perguntam à API de tempos a tempos.
 *
 * Tudo o que é público chama-se e responde na thread principal.
 */
public final class TempoReal {

    private static final String TAG = "TempoReal";

    /** Porta do Mosquitto para as apps (a 9001 é a dos browsers, por WebSocket). */
    private static final int PORTA = 1883;
    /** Se a primeira ligação falhar, tenta outra vez passado este tempo. */
    private static final long REPETIR_MS = 30_000;
    /** Sem ninguém a ouvir, a ligação fecha passado este tempo. */
    private static final long ESPERA_DESLIGAR_MS = 3_000;

    /** Quem quer saber dos avisos de um tópico. */
    public interface Ouvinte {
        /** Chegou um aviso neste tópico (o JSON vem tal como o servidor o mandou). */
        void onAviso(String topico, String aviso);

        /**
         * A ligação ficou feita (ou voltou depois de cair). Os avisos de quando esteve em baixo
         * perderam-se, por isso vale a pena ir buscar o que houver de novo.
         */
        default void onLigado() {
        }
    }

    private static TempoReal instancia;

    private final Handler principal = new Handler(Looper.getMainLooper());
    private final Map<String, List<Ouvinte>> ouvintes = new HashMap<>();
    /** Tópicos já subscritos na ligação atual. */
    private final Set<String> subscritos = new HashSet<>();

    private MqttAsyncClient cliente;
    private boolean ligado;
    private final Runnable repetirLigacao = this::ligar;
    private final Runnable desligarSemOuvintes = () -> {
        if (ouvintes.isEmpty()) {
            desligar();
        }
    };

    private TempoReal() {
    }

    public static synchronized TempoReal getInstance() {
        if (instancia == null) {
            instancia = new TempoReal();
        }
        return instancia;
    }

    /** O Mosquitto está ligado: os avisos chegam sozinhos e não é preciso perguntar à API. */
    public boolean isLigado() {
        return ligado;
    }

    public void ouvir(String topico, Ouvinte ouvinte) {
        if (topico == null) {
            return;
        }
        List<Ouvinte> lista = ouvintes.get(topico);
        if (lista == null) {
            lista = new ArrayList<>();
            ouvintes.put(topico, lista);
        }
        if (!lista.contains(ouvinte)) {
            lista.add(ouvinte);
        }
        principal.removeCallbacks(desligarSemOuvintes);
        if (cliente == null) {
            ligar();
        } else if (ligado) {
            subscrever(topico);
        }
    }

    /**
     * Este ouvinte passa a ouvir só estes tópicos (ex.: a lista de conversas depois de recarregar).
     * Ao contrário de deixarDeOuvir + ouvir, a ligação não fecha pelo meio.
     */
    public void ouvirApenas(Collection<String> topicos, Ouvinte ouvinte) {
        Set<String> querer = new HashSet<>(topicos);
        querer.remove(null);
        for (Map.Entry<String, List<Ouvinte>> entrada : new ArrayList<>(ouvintes.entrySet())) {
            if (!querer.contains(entrada.getKey())) {
                largar(entrada.getKey(), entrada.getValue(), ouvinte);
            }
        }
        for (String topico : querer) {
            ouvir(topico, ouvinte);
        }
        if (ouvintes.isEmpty()) {
            desligarDaquiAPouco();
        }
    }

    /** Deixa de ouvir todos os tópicos deste ouvinte. */
    public void deixarDeOuvir(Ouvinte ouvinte) {
        for (Map.Entry<String, List<Ouvinte>> entrada : new ArrayList<>(ouvintes.entrySet())) {
            largar(entrada.getKey(), entrada.getValue(), ouvinte);
        }
        if (ouvintes.isEmpty()) {
            desligarDaquiAPouco();
        }
    }

    private void largar(String topico, List<Ouvinte> lista, Ouvinte ouvinte) {
        lista.remove(ouvinte);
        if (lista.isEmpty()) {
            ouvintes.remove(topico);
            cancelarSubscricao(topico);
        }
    }

    /**
     * Ao passar de um ecrã para outro (lista -> conversa e volta), um deixa de ouvir antes de
     * o outro começar. Esperar um pouco evita fechar e voltar a abrir a ligação.
     * Com a app em segundo plano, fecha passados estes segundos.
     */
    private void desligarDaquiAPouco() {
        principal.removeCallbacks(desligarSemOuvintes);
        principal.postDelayed(desligarSemOuvintes, ESPERA_DESLIGAR_MS);
    }

    // ------------------------------------------------------------------ ligação

    /** O Mosquitto está na mesma máquina que a API (ApiClient.BASE_URL), na porta 1883. */
    private static String endereco() {
        String host = Uri.parse(ApiClient.BASE_URL).getHost();
        return "tcp://" + host + ":" + PORTA;
    }

    private void ligar() {
        principal.removeCallbacks(repetirLigacao);
        if (cliente != null || ouvintes.isEmpty()) {
            return;
        }
        try {
            // id aleatório: dois telemóveis com a mesma conta não se podem expulsar um ao outro
            cliente = new MqttAsyncClient(endereco(), "petgest-android-" + UUID.randomUUID(), new MemoryPersistence());
        } catch (MqttException e) {
            Log.w(TAG, "Endereço do Mosquitto inválido", e);
            cliente = null;
            return;
        }
        MqttAsyncClient este = cliente;
        este.setCallback(new MqttCallbackExtended() {
            @Override
            public void connectComplete(boolean reconnect, String serverURI) {
                principal.post(() -> {
                    if (cliente != este) {
                        return;
                    }
                    ligado = true;
                    subscritos.clear();
                    for (String topico : ouvintes.keySet()) {
                        subscrever(topico);
                    }
                    for (Ouvinte o : todosOsOuvintes()) {
                        o.onLigado();
                    }
                });
            }

            @Override
            public void connectionLost(Throwable causa) {
                // o Paho volta a ligar sozinho (setAutomaticReconnect); entretanto os ecrãs perguntam à API
                principal.post(() -> {
                    if (cliente == este) {
                        ligado = false;
                    }
                });
            }

            @Override
            public void messageArrived(String topico, MqttMessage mensagem) {
                String aviso = new String(mensagem.getPayload(), java.nio.charset.StandardCharsets.UTF_8);
                principal.post(() -> {
                    if (cliente != este) {
                        return;
                    }
                    List<Ouvinte> lista = ouvintes.get(topico);
                    if (lista != null) {
                        for (Ouvinte o : new ArrayList<>(lista)) {
                            o.onAviso(topico, aviso);
                        }
                    }
                });
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                // a app não publica nada
            }
        });

        MqttConnectOptions opcoes = new MqttConnectOptions();
        opcoes.setCleanSession(true);
        opcoes.setAutomaticReconnect(true);
        opcoes.setConnectionTimeout(5);
        opcoes.setKeepAliveInterval(30);
        try {
            este.connect(opcoes, null, new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken token) {
                    // o connectComplete trata do resto
                }

                @Override
                public void onFailure(IMqttToken token, Throwable erro) {
                    // a primeira ligação não é repetida pelo Paho: tenta outra vez daqui a pouco
                    Log.i(TAG, "Sem ligação ao Mosquitto (" + endereco() + "): " + erro);
                    principal.post(() -> {
                        if (cliente == este) {
                            fechar(este);
                            cliente = null;
                            ligado = false;
                            if (!ouvintes.isEmpty()) {
                                principal.postDelayed(repetirLigacao, REPETIR_MS);
                            }
                        }
                    });
                }
            });
        } catch (MqttException e) {
            Log.w(TAG, "Não foi possível ligar ao Mosquitto", e);
            fechar(este);
            cliente = null;
            principal.postDelayed(repetirLigacao, REPETIR_MS);
        }
    }

    private void desligar() {
        principal.removeCallbacks(repetirLigacao);
        MqttAsyncClient antigo = cliente;
        cliente = null;
        ligado = false;
        subscritos.clear();
        if (antigo != null) {
            fechar(antigo);
        }
    }

    /** Fecha a ligação sem esperar (fechar bloqueia, por isso vai para outra thread). */
    private static void fechar(MqttAsyncClient c) {
        new Thread(() -> {
            try {
                if (c.isConnected()) {
                    c.disconnectForcibly(500, 500);
                }
            } catch (MqttException ignorado) {
                // já estava em baixo
            }
            try {
                c.close(true);
            } catch (MqttException ignorado) {
                // nada a fazer
            }
        }, "mqtt-fechar").start();
    }

    private void subscrever(String topico) {
        if (cliente == null || !ligado || subscritos.contains(topico)) {
            return;
        }
        try {
            cliente.subscribe(topico, 0);
            subscritos.add(topico);
        } catch (MqttException e) {
            Log.w(TAG, "Não foi possível subscrever " + topico, e);
        }
    }

    private void cancelarSubscricao(String topico) {
        if (cliente == null || !subscritos.remove(topico)) {
            return;
        }
        try {
            cliente.unsubscribe(topico);
        } catch (MqttException e) {
            // se a ligação caiu, a subscrição foi com ela
        }
    }

    private List<Ouvinte> todosOsOuvintes() {
        Set<Ouvinte> todos = new HashSet<>();
        for (List<Ouvinte> lista : ouvintes.values()) {
            todos.addAll(lista);
        }
        return new ArrayList<>(todos);
    }
}
