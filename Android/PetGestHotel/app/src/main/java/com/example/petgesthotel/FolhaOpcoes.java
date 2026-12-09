package com.example.petgesthotel;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;

/**
 * Folha que sobe de baixo com algumas opções (ex.: "Tirar fotografia", "Escolher da galeria").
 * Uso: new FolhaOpcoes(ctx, "Fotografia").opcao(...).opcao(...).mostrar();
 */
final class FolhaOpcoes {

    private final Context context;
    private final BottomSheetDialog folha;
    private final LinearLayout lista;

    FolhaOpcoes(Context context, String titulo) {
        this.context = context;
        folha = new BottomSheetDialog(context);
        lista = new LinearLayout(context);
        lista.setOrientation(LinearLayout.VERTICAL);
        int espaco = Math.round(12 * context.getResources().getDisplayMetrics().density);
        lista.setPadding(0, espaco, 0, espaco * 2);

        TextView tvTitulo = new TextView(context);
        tvTitulo.setText(titulo);
        TextViewCompat.setTextAppearance(tvTitulo, R.style.TextAppearance_PetGest_Section);
        tvTitulo.setPadding(espaco * 2, espaco / 2, espaco * 2, espaco);
        lista.addView(tvTitulo);
        folha.setContentView(lista);
    }

    FolhaOpcoes opcao(@DrawableRes int icone, String texto, Runnable acao) {
        return opcao(icone, texto, R.color.pg_navy, acao);
    }

    /** Opção destrutiva (ex.: "Remover fotografia"), a vermelho como no site. */
    FolhaOpcoes opcaoPerigo(@DrawableRes int icone, String texto, Runnable acao) {
        return opcao(icone, texto, R.color.pg_perigo, acao);
    }

    private FolhaOpcoes opcao(@DrawableRes int icone, String texto, @ColorRes int cor, Runnable acao) {
        TextView item = (TextView) LayoutInflater.from(context).inflate(R.layout.item_opcao, lista, false);
        item.setText(texto);
        int corTexto = ContextCompat.getColor(context, cor);
        item.setTextColor(corTexto);
        Drawable desenho = ContextCompat.getDrawable(context, icone);
        item.setCompoundDrawablesRelativeWithIntrinsicBounds(desenho, null, null, null);
        TextViewCompat.setCompoundDrawableTintList(item, ColorStateList.valueOf(
                cor == R.color.pg_perigo ? corTexto : ContextCompat.getColor(context, R.color.pg_teal_dark)));
        item.setOnClickListener(v -> {
            folha.dismiss();
            acao.run();
        });
        lista.addView(item);
        return this;
    }

    void mostrar() {
        folha.show();
    }
}
