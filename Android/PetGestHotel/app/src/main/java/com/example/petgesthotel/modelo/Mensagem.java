package com.example.petgesthotel.modelo;

import org.json.JSONObject;

import java.util.Date;

/**
 * Uma mensagem do chat (Mensagem::dados no PHP).
 *
 * Tipos: "texto" (escrita pelo cliente ou pelo colaborador) e "sistema" (avisos do hotel,
 * ex.: "Reserva confirmada!", sem autor). As do colaborador podem trazer uma fotografia
 * ou um vídeo do animal no "anexo"; nesse caso o texto é a legenda e pode vir vazio.
 */
public class Mensagem {

    public static final String TIPO_TEXTO = "texto";
    public static final String TIPO_SISTEMA = "sistema";

    private int id;
    private String tipo;
    private String texto;
    private Date data;
    /** Fui eu que escrevi (fica à direita, a teal). */
    private boolean minha;
    /** null nas mensagens de sistema. */
    private Pessoa autor;

    // anexo (fotografia ou vídeo), null se não tiver
    private String anexoTipo;
    private String anexoMime;
    private long anexoTamanho;
    private String anexoUrl;

    public static Mensagem fromJson(JSONObject json) {
        Mensagem m = new Mensagem();
        m.id = json.optInt("id");
        m.tipo = json.optString("tipo", TIPO_TEXTO);
        String texto = Json.texto(json, "texto");
        m.texto = texto == null ? "" : texto;
        m.data = Datas.lerIso(Json.texto(json, "created_at"));
        m.minha = json.optBoolean("minha");
        m.autor = json.isNull("autor") ? null : Pessoa.fromJson(json.optJSONObject("autor"));
        JSONObject anexo = json.isNull("anexo") ? null : json.optJSONObject("anexo");
        if (anexo != null) {
            m.anexoTipo = Json.texto(anexo, "tipo");
            m.anexoMime = Json.texto(anexo, "mime");
            m.anexoTamanho = anexo.optLong("tamanho");
            m.anexoUrl = Json.texto(anexo, "url");
        }
        return m;
    }

    public int getId() {
        return id;
    }

    public boolean isSistema() {
        return TIPO_SISTEMA.equals(tipo);
    }

    public String getTexto() {
        return texto;
    }

    public Date getData() {
        return data;
    }

    public boolean isMinha() {
        return minha;
    }

    public Pessoa getAutor() {
        return autor;
    }

    public boolean temAnexo() {
        return anexoUrl != null;
    }

    public boolean isVideo() {
        return "video".equals(anexoTipo);
    }

    public String getAnexoMime() {
        return anexoMime;
    }

    public long getAnexoTamanho() {
        return anexoTamanho;
    }

    public String getAnexoUrl() {
        return anexoUrl;
    }
}
