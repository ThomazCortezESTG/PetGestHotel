package com.example.petgesthotel.modelo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * Conversa de uma reserva entre o cliente e o colaborador que a acompanha
 * (GET api/conversas e GET api/conversas/{id}). Abre quando a reserva é confirmada.
 */
public class Conversa {

    private int id;
    private int idReserva;
    private String entrada;
    private String saida;
    private String estadoTexto;
    private List<String> animais = new ArrayList<>();
    /** Colaborador responsável, ou null enquanto ninguém a acompanha. */
    private Pessoa responsavel;
    private boolean podeEscrever;
    /** Porque é que não se pode escrever (ex.: reserva terminada), ou null se pode. */
    private String motivoSemEscrita;
    private int naoLidas;
    private String ultimaTexto;
    private String ultimaTipo;
    private Date ultimaData;
    private boolean ultimaMinha;
    /** Tópico do Mosquitto onde chegam os avisos de mensagens novas (ex.: "petgest/conversa/3"). */
    private String mqttTopic;

    public static Conversa fromJson(JSONObject json) {
        Conversa c = new Conversa();
        c.id = json.optInt("id");
        JSONObject reserva = json.optJSONObject("reserva");
        if (reserva != null) {
            c.idReserva = reserva.optInt("id");
            c.entrada = Json.texto(reserva, "entrada");
            c.saida = Json.texto(reserva, "saida");
            c.estadoTexto = Json.texto(reserva, "estado_texto");
            JSONArray lista = reserva.optJSONArray("animais");
            if (lista != null) {
                for (int i = 0; i < lista.length(); i++) {
                    JSONObject animal = lista.optJSONObject(i);
                    if (animal != null && Json.texto(animal, "nome") != null) {
                        c.animais.add(Json.texto(animal, "nome"));
                    }
                }
            }
        }
        c.responsavel = json.isNull("responsavel") ? null : Pessoa.fromJson(json.optJSONObject("responsavel"));
        c.podeEscrever = json.optBoolean("pode_escrever");
        c.motivoSemEscrita = Json.texto(json, "motivo_sem_escrita");
        c.naoLidas = json.optInt("nao_lidas");
        JSONObject ultima = json.isNull("ultima_mensagem") ? null : json.optJSONObject("ultima_mensagem");
        if (ultima != null) {
            c.ultimaTexto = Json.texto(ultima, "texto");
            c.ultimaTipo = Json.texto(ultima, "tipo");
            c.ultimaData = Datas.lerIso(Json.texto(ultima, "created_at"));
            c.ultimaMinha = ultima.optBoolean("minha");
        }
        c.mqttTopic = Json.texto(json, "mqtt_topic");
        return c;
    }

    public int getId() {
        return id;
    }

    public int getIdReserva() {
        return idReserva;
    }

    public String getEntrada() {
        return entrada;
    }

    public String getSaida() {
        return saida;
    }

    public String getEstadoTexto() {
        return estadoTexto;
    }

    public List<String> getAnimais() {
        return Collections.unmodifiableList(animais);
    }

    /** "Tobias", "Tobias e Mia", "Tobias, Mia e Bolinhas" (como o título do chat no site). */
    public String getTitulo() {
        if (animais.isEmpty()) {
            return "Reserva #" + idReserva;
        }
        if (animais.size() == 1) {
            return animais.get(0);
        }
        return String.join(", ", animais.subList(0, animais.size() - 1)) + " e " + animais.get(animais.size() - 1);
    }

    public Pessoa getResponsavel() {
        return responsavel;
    }

    public boolean isPodeEscrever() {
        return podeEscrever;
    }

    public String getMotivoSemEscrita() {
        return motivoSemEscrita;
    }

    public int getNaoLidas() {
        return naoLidas;
    }

    public String getUltimaTexto() {
        return ultimaTexto;
    }

    public boolean isUltimaSistema() {
        return Mensagem.TIPO_SISTEMA.equals(ultimaTipo);
    }

    public Date getUltimaData() {
        return ultimaData;
    }

    public boolean isUltimaMinha() {
        return ultimaMinha;
    }

    public String getMqttTopic() {
        return mqttTopic;
    }
}
