package com.example.petgesthotel.modelo;

import java.util.Date;

public class Animal {
    public static int autoincrementId = 1;
    private int id,id_user,id_raca_principal,id_raca_secundaria;
    private String nome,vacina,observacoes,foto;
    private Date data,deleted_at;

    public Animal(int id,String nome,int id_user,int id_raca_principal){
        this.id = autoincrementId;
        this.id_user = id_user;
        this.id_raca_principal = id_raca_principal;
        this.nome = nome;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getId_user() {
        return id_user;
    }

    public void setId_user(int id_user) {
        this.id_user = id_user;
    }

    public int getId_raca_principal() {
        return id_raca_principal;
    }

    public void setId_raca_principal(int id_raca_principal) {
        this.id_raca_principal = id_raca_principal;
    }

    public int getId_raca_secundaria() {
        return id_raca_secundaria;
    }

    public void setId_raca_secundaria(int id_raca_secundaria) {
        this.id_raca_secundaria = id_raca_secundaria;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getVacina() {
        return vacina;
    }

    public void setVacina(String vacina) {
        this.vacina = vacina;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public Date getData() {
        return data;
    }

    public void setData(Date data) {
        this.data = data;
    }

    public Date getDeleted_at() {
        return deleted_at;
    }

    public void setDeleted_at(Date deleted_at) {
        this.deleted_at = deleted_at;
    }
}
