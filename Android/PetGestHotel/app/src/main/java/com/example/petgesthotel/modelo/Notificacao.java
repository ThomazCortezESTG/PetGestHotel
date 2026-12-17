package com.example.petgesthotel.modelo;

import org.json.JSONObject;

import java.util.Date;

/**
 * Notificação do cliente (GET api/notificacoes), a mesma do sino do site:
 * {"id", "tipo", "ref_id", "titulo", "texto", "quantidade", "lida", "created_at", "updated_at"}.
 */
public class Notificacao {

    private static final String TIPO_MENSAGEM = "mensagem";

    private int id;
    private String tipo;
    /** O que abre: a conversa no tipo "mensagem", a reserva nos outros ("reserva", "atividade"). */
    private int refId;
    private String titulo;
    private String texto;
    private boolean lida;
    private Date data;

    public static Notificacao fromJson(JSONObject json) {
        Notificacao n = new Notificacao();
        n.id = json.optInt("id");
        n.tipo = Json.texto(json, "tipo");
        n.refId = json.optInt("ref_id");
        n.titulo = Json.texto(json, "titulo");
        n.texto = Json.texto(json, "texto");
        n.lida = json.optBoolean("lida");
        n.data = Datas.lerIso(Json.texto(json, "updated_at"));
        return n;
    }

    public int getId() {
        return id;
    }

    public boolean isMensagem() {
        return TIPO_MENSAGEM.equals(tipo);
    }

    public int getRefId() {
        return refId;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getTexto() {
        return texto;
    }

    public boolean isLida() {
        return lida;
    }

    public Date getData() {
        return data;
    }
}
