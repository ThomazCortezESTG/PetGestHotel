package com.example.petgesthotel;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import com.google.android.material.textfield.TextInputLayout;

/** Ajudas partilhadas pelos formulários do perfil e da ficha do animal. */
final class Formulario {

    private Formulario() {
    }

    /** Texto do campo sem espaços à volta, ou null se estiver vazio (a API grava NULL). */
    static String texto(EditText campo) {
        String valor = String.valueOf(campo.getText()).trim();
        return valor.isEmpty() ? null : valor;
    }

    /** Assim que o utilizador mexe num campo com erro, o erro desaparece. */
    static void limparErroAoEscrever(TextInputLayout... campos) {
        for (TextInputLayout til : campos) {
            EditText campo = til.getEditText();
            if (campo == null) {
                continue;
            }
            campo.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    til.setError(null);
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }
    }
}
