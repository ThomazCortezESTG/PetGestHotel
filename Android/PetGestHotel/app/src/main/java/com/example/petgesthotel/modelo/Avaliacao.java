package com.example.petgesthotel.modelo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Avaliação que o cliente fez a uma estadia concluída (api/avaliacoes). */
public class Avaliacao {

    private int id, idBooking, classificacao;
    private String comentario;
    private boolean visivel;

    public int getId() { return id; }

    public int getIdBooking() { return idBooking; }

    /** De 1 a 5 estrelas. */
    public int getClassificacao() { return classificacao; }

    /** null se o cliente só deu estrelas. */
    public String getComentario() { return comentario; }

    /** false quando o hotel a ocultou do site (nesse caso também não se pode apagar). */
    public boolean isVisivel() { return visivel; }

    public static Avaliacao fromJson(JSONObject json) throws JSONException {
        Avaliacao a = new Avaliacao();
        a.id = json.getInt("id");
        a.idBooking = json.getInt("id_booking");
        a.classificacao = json.getInt("classificacao");
        a.comentario = Json.texto(json, "comentario");
        // conforme o servidor, vem como 1/0 ou true/false
        String v = json.optString("visivel", "1");
        a.visivel = !v.equals("0") && !v.equals("false");
        return a;
    }

    public static List<Avaliacao> lista(String corpo) throws JSONException {
        JSONArray arr = new JSONArray(corpo);
        List<Avaliacao> lista = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            lista.add(fromJson(arr.getJSONObject(i)));
        }
        return lista;
    }
}
