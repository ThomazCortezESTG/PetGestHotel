package com.example.petgesthotel.modelo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Booking {
    private int id, id_user;
    private int animalId = -1;
    private int quartoId = -1;
    private Date datainicio, datafim;
    private String dataInicioApi, dataFimApi;
    private String status, statusLabel, motivo_rejeicao;
    private float preco;
    private List<String> animais = new ArrayList<>();
    private List<Integer> servicosIds = new ArrayList<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getId_user() { return id_user; }
    public void setId_user(int id_user) { this.id_user = id_user; }

    public int getAnimalId() { return animalId; }
    public void setAnimalId(int animalId) { this.animalId = animalId; }

    public int getQuartoId() { return quartoId; }
    public void setQuartoId(int quartoId) { this.quartoId = quartoId; }

    public Date getDatainicio() { return datainicio; }
    public void setDatainicio(Date datainicio) { this.datainicio = datainicio; }

    public Date getDatafim() { return datafim; }
    public void setDatafim(Date datafim) { this.datafim = datafim; }

    /** Datas no formato "yyyy-MM-dd" para enviar no Intent da ReservaFormActivity. */
    public String getDataInicio() { return dataInicioApi; }
    public String getDataFim() { return dataFimApi; }

    public float getPreco() { return preco; }
    public void setPreco(float preco) { this.preco = preco; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    /** Texto para mostrar ("Em curso"). A API ainda não o envia: traduz-se aqui, como em Booking::statusLabels(). */
    public String getStatusLabel() {
        if (statusLabel != null || status == null) return statusLabel;
        switch (status) {
            case "pendente": return "Pendente";
            case "confirmada": return "Confirmada";
            case "em_curso": return "Em curso";
            case "concluida": return "Concluída";
            case "rejeitada": return "Rejeitada";
            case "cancelada": return "Cancelada";
            default: return status;
        }
    }

    public String getMotivo_rejeicao() { return motivo_rejeicao; }
    public void setMotivo_rejeicao(String motivo) { this.motivo_rejeicao = motivo; }

    public List<String> getAnimais() { return animais; }

    public String getNomes() {
        int n = animais.size();
        if (n == 0) return "";
        if (n == 1) return animais.get(0);
        return String.join(", ", animais.subList(0, n - 1)) + " e " + animais.get(n - 1);
    }

    /** Noites da estadia, no mínimo 1 (como Booking::getNoites() no site). */
    public int getNoites() {
        if (datainicio == null || datafim == null) return 0;
        // arredondado: na mudança da hora um dos dias tem 23 ou 25 horas
        return (int) Math.max(1, Math.round((datafim.getTime() - datainicio.getTime()) / 86_400_000.0));
    }

    /** O check-in está feito: os animais estão no hotel. */
    public boolean isEmCurso() { return "em_curso".equalsIgnoreCase(status); }

    public boolean isPendente() { return "pendente".equalsIgnoreCase(status); }

    public List<Integer> getServicosIds() { return servicosIds; }

    public boolean isAtiva() {
        return "pendente".equalsIgnoreCase(status)
                || "confirmada".equalsIgnoreCase(status)
                || "em_curso".equalsIgnoreCase(status);
    }

    public boolean isPassada() {
        return !isAtiva();
    }

    public static Booking fromJson(JSONObject json) throws JSONException {
        Booking b = new Booking();
        b.id = json.getInt("id");
        b.id_user = json.optInt("id_user");
        b.dataInicioApi = Json.texto(json, "datainicio");
        b.dataFimApi = Json.texto(json, "datafim");
        b.datainicio = lerData(b.dataInicioApi);
        b.datafim = lerData(b.dataFimApi);
        b.preco = (float) json.optDouble("preco", 0);
        b.status = Json.texto(json, "status");
        b.statusLabel = Json.texto(json, "status_label");
        b.motivo_rejeicao = Json.texto(json, "motivo_rejeicao");

        JSONArray lista = json.optJSONArray("animais");
        if (lista != null) {
            for (int i = 0; i < lista.length(); i++) {
                JSONObject obj = lista.optJSONObject(i);
                if (obj != null) {
                    // Formato completo (com id_animal, id_quarto, servicos e nome opcional)
                    if (i == 0) {
                        b.animalId = obj.optInt("id_animal", -1);
                        b.quartoId = obj.optInt("id_quarto", -1);
                        JSONArray arrServicos = obj.optJSONArray("servicos");
                        if (arrServicos != null) {
                            for (int j = 0; j < arrServicos.length(); j++) {
                                b.servicosIds.add(arrServicos.optInt(j));
                            }
                        }
                    }
                    String nome = Json.texto(obj, "nome");
                    if (nome != null) {
                        b.animais.add(nome);
                    }
                } else {
                    String nome = lista.optString(i, null);
                    if (nome != null) {
                        b.animais.add(nome);
                    }
                }
            }
        }
        return b;
    }

    private static Date lerData(String texto) {
        if (texto == null) return null;
        try {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(texto);
        } catch (ParseException e) {
            return null;
        }
    }


}