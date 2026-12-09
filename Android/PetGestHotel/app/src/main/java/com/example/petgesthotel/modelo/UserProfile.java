package com.example.petgesthotel.modelo;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Dados pessoais do cliente (tabela user_profile). Vêm de GET api/auth/me
 * e são gravados com PUT api/auth/me. A data de nascimento anda em texto, "aaaa-mm-dd".
 */
public class UserProfile {
    private String nome;
    private String dataNascimento;
    private String morada;
    private String telefone;
    private String nContribuinte;
    private String avatar;

    public UserProfile() { }

    public static UserProfile fromJson(JSONObject json) {
        UserProfile p = new UserProfile();
        p.nome = Json.texto(json, "nome");
        p.dataNascimento = Json.texto(json, "data_nascimento");
        p.morada = Json.texto(json, "morada");
        p.telefone = Json.texto(json, "telefone");
        p.nContribuinte = Json.texto(json, "n_contribuinte");
        return p;
    }

    /** Corpo do PUT api/auth/me. */
    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        try {
            json.put("nome", Json.valor(nome));
            json.put("data_nascimento", Json.valor(dataNascimento));
            json.put("morada", Json.valor(morada));
            json.put("telefone", Json.valor(telefone));
            json.put("n_contribuinte", Json.valor(nContribuinte));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return json;
    }

    /** Igual ao site: sem nome e telefone o cliente ainda não pode reservar. */
    public boolean isCompleto() {
        return nome != null && !nome.trim().isEmpty() && telefone != null && !telefone.trim().isEmpty();
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(String dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public String getMorada() {
        return morada;
    }

    public void setMorada(String morada) {
        this.morada = morada;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getnContribuinte() {
        return nContribuinte;
    }

    public void setnContribuinte(String nContribuinte) {
        this.nContribuinte = nContribuinte;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }
}
