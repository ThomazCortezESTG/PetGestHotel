package com.example.petgesthotel.modelo;

import org.json.JSONObject;

/**
 * Quem aparece no chat (o colaborador responsável ou o autor de uma mensagem):
 * o nome, as iniciais e a fotografia, como a API os devolve (Conversa::pessoa no PHP).
 */
public class Pessoa {

    private int id;
    private String nome;
    private String iniciais;
    /** Endereço da fotografia (precisa do token), ou null para mostrar as iniciais. */
    private String fotoUrl;
    /** "cliente" ou "colaborador" (só vem no autor das mensagens). */
    private String papel;

    public static Pessoa fromJson(JSONObject json) {
        Pessoa p = new Pessoa();
        if (json == null) {
            p.nome = "Utilizador removido";
            p.iniciais = "?";
            return p;
        }
        p.id = json.optInt("id");
        p.nome = Json.texto(json, "nome");
        p.iniciais = Json.texto(json, "iniciais");
        p.fotoUrl = Json.texto(json, "foto_url");
        p.papel = Json.texto(json, "papel");
        if (p.nome == null) {
            p.nome = "PetGestHotel";
        }
        if (p.iniciais == null) {
            p.iniciais = p.nome.substring(0, 1).toUpperCase();
        }
        return p;
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getIniciais() {
        return iniciais;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public String getPapel() {
        return papel;
    }
}
