package com.example.petgesthotel.modelo;

import org.json.JSONException;
import org.json.JSONObject;

public class Quarto {
    private int id, capacidade;
    private String nome, categoria, tier;
    private float preco;

    public Quarto(int id, String categoria, String tier, int capacidade, float preco) {
        this.id = id;
        this.categoria = categoria;
        this.tier = tier;
        this.capacidade = capacidade;
        this.preco = preco;
    }

    public Quarto(int id, String categoria, String tier, float preco) {
        this(id, categoria, tier, 0, preco);
    }

    public static Quarto fromJson(JSONObject json) throws JSONException {
        Quarto q = new Quarto(
                json.getInt("id"),
                Json.texto(json, "categoria"),
                Json.texto(json, "tier"),
                json.optInt("capacidade", 0),
                (float) json.optDouble("preco", 0)
        );
        q.nome = Json.texto(json, "nome");
        return q;
    }

    @Override
    public String toString() {
        return getNome() + " · " + String.format(java.util.Locale.forLanguageTag("pt-PT"), "%.2f €/noite", preco);
    }

    /** "Standard", como no site. Uma API mais antiga não manda o nome: fica a categoria. */
    public String getNome() { return nome != null ? nome : categoria; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCapacidade() { return capacidade; }
    public void setCapacidade(int capacidade) { this.capacidade = capacidade; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }

    public float getPreco() { return preco; }
    public void setPreco(float preco) { this.preco = preco; }
}