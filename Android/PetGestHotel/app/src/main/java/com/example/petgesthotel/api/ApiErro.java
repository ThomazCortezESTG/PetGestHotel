package com.example.petgesthotel.api;

import com.android.volley.NetworkResponse;
import com.android.volley.VolleyError;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Erro devolvido pela API, já traduzido para mostrar ao utilizador.
 *
 * A API responde sempre em JSON:
 * - 422 (dados inválidos): [{"field": "email", "message": "..."}, ...]
 * - outros erros (401, 404, ...): {"message": "...", "status": 401, ...}
 */
public class ApiErro {

    /** Código HTTP, ou 0 se nem chegou a haver resposta (sem rede, servidor desligado). */
    public final int status;
    /** Mensagem geral para mostrar (num 422 é a do primeiro campo com erro). */
    public final String mensagem;
    /** Só nos 422: nome do campo -> mensagem de erro desse campo. */
    public final Map<String, String> errosCampos;

    private ApiErro(int status, String mensagem, Map<String, String> errosCampos) {
        this.status = status;
        this.mensagem = mensagem;
        this.errosCampos = errosCampos;
    }

    public boolean isValidacao() {
        return status == 422;
    }

    /** O servidor respondeu 200, mas com algo que a app não percebe (ex.: uma página HTML). */
    static ApiErro respostaInvalida() {
        return new ApiErro(200, "O servidor deu uma resposta inesperada. Tente novamente.",
                Collections.emptyMap());
    }

    static ApiErro de(VolleyError erro) {
        NetworkResponse resposta = erro.networkResponse;
        if (resposta == null) {
            return new ApiErro(0, "Não foi possível ligar ao servidor. Verifique a ligação à internet.",
                    Collections.emptyMap());
        }

        String corpo = resposta.data == null ? "" : new String(resposta.data, StandardCharsets.UTF_8);
        String mensagemPadrao = "Ocorreu um erro no servidor (" + resposta.statusCode + "). Tente novamente.";

        try {
            if (resposta.statusCode == 422) {
                Map<String, String> erros = new HashMap<>();
                JSONArray lista = new JSONArray(corpo);
                String primeira = null;
                for (int i = 0; i < lista.length(); i++) {
                    JSONObject item = lista.getJSONObject(i);
                    String campo = item.optString("field");
                    String msg = item.optString("message");
                    // o Yii pode dar vários erros no mesmo campo: fica o primeiro
                    if (!erros.containsKey(campo)) {
                        erros.put(campo, msg);
                    }
                    if (primeira == null) {
                        primeira = msg;
                    }
                }
                return new ApiErro(422, primeira != null ? primeira : mensagemPadrao, erros);
            }

            JSONObject json = new JSONObject(corpo);
            return new ApiErro(resposta.statusCode, json.optString("message", mensagemPadrao),
                    Collections.emptyMap());
        } catch (JSONException e) {
            // resposta que não é JSON (ex.: página de erro do Apache)
            return new ApiErro(resposta.statusCode, mensagemPadrao, Collections.emptyMap());
        }
    }
}
