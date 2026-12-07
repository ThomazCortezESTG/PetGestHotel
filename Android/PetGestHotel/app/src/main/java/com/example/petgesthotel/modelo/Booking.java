package com.example.petgesthotel.modelo;

import java.util.Date;

public class Booking {
    public static int autoincrementId = 1;
    private Date datainicio,datafim;
    private int id,id_user;
    private String status,motivo_rejeicao;
    private float preco;

    public int getId_user() {
        return id_user;
    }

    public void setId_user(int id_user) {
        this.id_user = id_user;
    }

    public Date getDatainicio() {
        return datainicio;
    }

    public void setDatainicio(Date datainicio) {
        this.datainicio = datainicio;
    }

    public Date getDatafim() {
        return datafim;
    }

    public void setDatafim(Date datafim) {
        this.datafim = datafim;
    }

    public float getPreco() {
        return preco;
    }

    public void setPreco(float preco) {
        this.preco = preco;
    }

    public String getStatus() {
        return status;
    }

    public String getMotivo_rejeicao() {
        return motivo_rejeicao;
    }
}
