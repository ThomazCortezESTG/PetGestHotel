package com.example.petgesthotel.modelo;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Animal tal como vem da API (GET api/animais):
 * {"id", "nome", "data", "idade", "especie", "id_raca_principal", "id_raca_secundaria",
 *  "raca", "vacinas", "observacoes", "foto_url"}.
 *
 * "idade", "especie", "raca" e "foto_url" são calculados pelo servidor (só leitura).
 * As datas andam em texto no formato da API, "aaaa-mm-dd".
 */
public class Animal {

    private int id;
    private String nome;
    private String data;
    private Integer idRacaPrincipal;
    private Integer idRacaSecundaria;
    private String vacinas;
    private String observacoes;
    private String idade;
    private String especie;
    private String raca;
    private String fotoUrl;

    public Animal() {

    }

    public static Animal fromJson(JSONObject json) {
        Animal a = new Animal();
        a.id = json.optInt("id");
        a.nome = Json.texto(json, "nome");
        a.data = Json.texto(json, "data");
        a.idRacaPrincipal = Json.inteiro(json, "id_raca_principal");
        a.idRacaSecundaria = Json.inteiro(json, "id_raca_secundaria");
        a.vacinas = Json.texto(json, "vacinas");
        a.observacoes = Json.texto(json, "observacoes");
        a.idade = Json.texto(json, "idade");
        a.especie = Json.texto(json, "especie");
        a.raca = Json.texto(json, "raca");
        a.fotoUrl = Json.texto(json, "foto_url");
        return a;
    }

    /** Corpo do POST/PUT: só os campos que a API deixa alterar (null = campo vazio). */
    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        try {
            json.put("nome", nome);
            json.put("data", Json.valor(data));
            json.put("id_raca_principal", Json.valor(idRacaPrincipal));
            json.put("id_raca_secundaria", Json.valor(idRacaSecundaria));
            json.put("vacinas", Json.valor(vacinas));
            json.put("observacoes", Json.valor(observacoes));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return json;
    }

    /** Todos os campos, incluindo os só de leitura: para passar o animal entre ecrãs. */
    public JSONObject toJsonCompleto() {
        JSONObject json = toJson();
        try {
            json.put("id", id);
            json.put("idade", Json.valor(idade));
            json.put("especie", Json.valor(especie));
            json.put("raca", Json.valor(raca));
            json.put("foto_url", Json.valor(fotoUrl));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return json;
    }

    public int getId() {
        return id;
    }

    public boolean isNovo() {
        return id == 0;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public Integer getIdRacaPrincipal() {
        return idRacaPrincipal;
    }

    public void setIdRacaPrincipal(Integer idRacaPrincipal) {
        this.idRacaPrincipal = idRacaPrincipal;
    }

    public Integer getIdRacaSecundaria() {
        return idRacaSecundaria;
    }

    public void setIdRacaSecundaria(Integer idRacaSecundaria) {
        this.idRacaSecundaria = idRacaSecundaria;
    }

    public String getVacinas() {
        return vacinas;
    }

    public void setVacinas(String vacinas) {
        this.vacinas = vacinas;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public String getIdade() {
        return idade;
    }

    public String getEspecie() {
        return especie;
    }

    public String getRaca() {
        return raca;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }
    /** Reconstrói um Animal completo a partir da cache local (SQLite). */
    public static Animal deCache(
            int id, String nome, String data,
            Integer idRacaPrincipal, Integer idRacaSecundaria,
            String vacinas, String observacoes,
            String idade, String especie, String raca, String fotoUrl) {
        Animal a = new Animal();
        a.id = id;
        a.nome = nome;
        a.data = data;
        a.idRacaPrincipal = idRacaPrincipal;
        a.idRacaSecundaria = idRacaSecundaria;
        a.vacinas = vacinas;
        a.observacoes = observacoes;
        a.idade = idade;
        a.especie = especie;
        a.raca = raca;
        a.fotoUrl = fotoUrl;
        return a;
    }
}

