package com.example.petgesthotel;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.petgesthotel.modelo.Booking;

/**
 * Etiqueta com o estado de uma reserva, com as mesmas cores em toda a app: laranja se está
 * pendente, vermelha se foi rejeitada ou cancelada, teal nos outros casos.
 * A TextView tem de ter o fundo bg_etiqueta.
 */
public final class EtiquetaEstado {

    private EtiquetaEstado() {
    }

    public static void pintar(TextView etiqueta, Booking reserva) {
        int fundo = R.color.pg_teal_soft;
        int texto = R.color.pg_teal_dark;
        String estado = reserva.getStatus() == null ? "" : reserva.getStatus();
        switch (estado) {
            case "pendente":
                fundo = R.color.pg_aviso_fundo;
                texto = R.color.pg_aviso;
                break;
            case "rejeitada":
            case "cancelada":
                fundo = R.color.pg_perigo_fundo;
                texto = R.color.pg_perigo;
                break;
            default:
                break;
        }
        etiqueta.setText(reserva.getStatusLabel());
        etiqueta.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(etiqueta.getContext(), fundo)));
        etiqueta.setTextColor(ContextCompat.getColor(etiqueta.getContext(), texto));
    }
}
