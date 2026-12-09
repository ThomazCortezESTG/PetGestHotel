package com.example.petgesthotel.modelo;

import org.json.JSONObject;

/** Raça (GET api/racas). O "tipo" é a espécie: "Cão", "Gato" ou "Outros". */
public class Raca {

    public static final String[] TIPOS = {"Cão", "Gato", "Outros"};

    private final int id;
    private final String nome;
    private final String tipo;

    public Raca(int id, String nome, String tipo) {
        this.id = id;
        this.nome = nome;
        this.tipo = tipo;
    }

    public static Raca fromJson(JSONObject json) {
        return new Raca(json.optInt("id"), Json.texto(json, "nome"), Json.texto(json, "tipo"));
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getTipo() {
        return tipo;
    }

    @Override
    public String toString() {
        return nome;
    }
}
