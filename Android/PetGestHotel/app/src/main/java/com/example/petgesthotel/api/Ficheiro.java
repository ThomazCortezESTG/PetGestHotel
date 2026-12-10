package com.example.petgesthotel.api;

/** Um ficheiro pronto a enviar num pedido multipart (já lido para memória). */
public final class Ficheiro {

    public final String nome;
    public final String mime;
    public final byte[] dados;

    public Ficheiro(String nome, String mime, byte[] dados) {
        this.nome = nome;
        this.mime = mime;
        this.dados = dados;
    }
}
