package com.example.petgesthotel.modelo;

public class UserProfile {
    private String nome;
    private String dataNascimento;
    private String morada;
    private String telefone;
    private String nContribuinte;
    private String avatar;

    public UserProfile() { }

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
