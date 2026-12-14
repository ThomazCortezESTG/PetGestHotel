package com.example.petgesthotel.modelo;

import org.json.JSONException;
import org.json.JSONObject;

public class ServicoExtra {
    private int id;
    private String nome,descricao;
    private float preco;

    public ServicoExtra(int id, String nome, String descricao, float preco) {
        this.id = id;
        this.nome = nome;
        this.descricao = descricao;
        this.preco = preco;
    }

    public static ServicoExtra fromJson(JSONObject json) throws JSONException {
        return new ServicoExtra(
                json.getInt("id"),
                Json.texto(json, "nome"),
                Json.texto(json, "descricao"),
                (float) json.optDouble("preco", 0)
        );
    }

    @Override
    public String toString() {
        return nome + " · " + String.format(java.util.Locale.forLanguageTag("pt-PT"), "%.2f €", preco);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public float getPreco() {
        return preco;
    }

    public void setPreco(float preco) {
        this.preco = preco;
    }
}
