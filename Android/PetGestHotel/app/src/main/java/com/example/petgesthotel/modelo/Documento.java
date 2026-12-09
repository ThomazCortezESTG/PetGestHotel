package com.example.petgesthotel.modelo;

import org.json.JSONObject;

/**
 * Documento de vacinas de um animal (PDF ou imagem), como vem de GET api/animais/{id}/documentos:
 * {"id", "nome", "mime", "tamanho", "created_at", "url"}. O "url" precisa do token.
 */
public class Documento {

    private int id;
    private String nome;
    private String mime;
    private long tamanho;
    private String url;

    public static Documento fromJson(JSONObject json) {
        Documento d = new Documento();
        d.id = json.optInt("id");
        d.nome = Json.texto(json, "nome");
        d.mime = Json.texto(json, "mime");
        d.tamanho = json.optLong("tamanho");
        d.url = Json.texto(json, "url");
        return d;
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome == null ? "documento" : nome;
    }

    public String getMime() {
        return mime;
    }

    public String getUrl() {
        return url;
    }

    public boolean isPdf() {
        return "application/pdf".equals(mime);
    }

    /** "PDF · 120 KB", como no site. */
    public String getDescricao() {
        return (isPdf() ? "PDF" : "Imagem") + " · " + tamanhoTexto(tamanho);
    }

    public static String tamanhoTexto(long bytes) {
        if (bytes >= 1024 * 1024) {
            return String.format(java.util.Locale.ROOT, "%.1f", bytes / 1024.0 / 1024.0).replace('.', ',') + " MB";
        }
        return Math.max(1, Math.round(bytes / 1024.0)) + " KB";
    }
}
