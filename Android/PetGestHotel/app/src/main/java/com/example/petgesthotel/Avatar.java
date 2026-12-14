package com.example.petgesthotel;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.modelo.Pessoa;

/**
 * Avatar de uma pessoa, como no site: as iniciais num círculo e, se tiver fotografia,
 * a fotografia por cima quando chegar. Usado na lista de conversas e nas mensagens.
 */
public final class Avatar {

    private Avatar() {
    }

    public static void mostrar(Pessoa pessoa, TextView iniciais, ImageView foto) {
        iniciais.setText(pessoa == null ? "PG" : pessoa.getIniciais());
        // as listas reaproveitam as Views: sem isto ficava a foto de outra pessoa
        foto.setImageDrawable(null);
        String url = pessoa == null ? null : pessoa.getFotoUrl();
        if (url != null) {
            foto.setVisibility(View.VISIBLE);
            ApiClient.getInstance(foto.getContext()).carregarImagem(url, foto);
        } else {
            foto.setVisibility(View.GONE);
            foto.setTag(null);
        }
    }
}
