package com.example.petgesthotel.modelo;

import org.json.JSONObject;

/** Ajudas para ler e escrever os campos opcionais (null) do JSON da API. */
final class Json {

    private Json() {
    }

    /**
     * Texto de um campo, ou null se faltar ou estiver vazio. O optString do Android
     * devolve "null" em texto para um null do JSON, por isso isNull vem primeiro.
     */
    static String texto(JSONObject json, String campo) {
        if (json.isNull(campo)) {
            return null;
        }
        String valor = json.optString(campo, null);
        return valor == null || valor.isEmpty() ? null : valor;
    }

    static Integer inteiro(JSONObject json, String campo) {
        return json.isNull(campo) ? null : json.optInt(campo);
    }

    /** Para o put(): um null do Java tem de ir como JSONObject.NULL, senão o campo nem é enviado. */
    static Object valor(Object o) {
        return o == null ? JSONObject.NULL : o;
    }
}
