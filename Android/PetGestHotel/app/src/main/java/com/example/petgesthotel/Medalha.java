package com.example.petgesthotel;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

/**
 * Medalha de coleira dos animais, como no site: a inicial do nome com a cor da espécie
 * (cão laranja com letra azul-escura, gato teal, outros azul-escuro). Usada na lista e na ficha.
 */
public final class Medalha {

    private Medalha() {
    }

    public static void pintar(TextView inicial, String nome, String especie) {
        int fundo;
        int texto;
        if ("Gato".equals(especie)) {
            fundo = R.color.pg_teal;
            texto = R.color.white;
        } else if ("Cão".equals(especie)) {
            fundo = R.color.pg_orange;
            texto = R.color.pg_navy;
        } else {
            fundo = R.color.pg_navy;
            texto = R.color.white;
        }
        String limpo = nome == null ? "" : nome.trim();
        inicial.setText(limpo.isEmpty() ? "?" : limpo.substring(0, 1).toUpperCase());
        inicial.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(inicial.getContext(), fundo)));
        inicial.setTextColor(ContextCompat.getColor(inicial.getContext(), texto));
    }
}
