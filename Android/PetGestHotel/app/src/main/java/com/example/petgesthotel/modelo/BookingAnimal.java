package com.example.petgesthotel.modelo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Um animal dentro de uma reserva: o quarto e os serviços são de cada animal, não da reserva.
 * Uma reserva feita no site pode ter vários.
 *
 * "nome", "especie" e "quarto" (nome do quarto) são só de leitura.
 */
public class BookingAnimal {

    private final int idAnimal;
    private final int idQuarto;
    private final List<Integer> servicos;
    private String nome;
    private String especie;
    private String quarto;
    /** Só quando este animal não fica a estadia toda (null = as datas da reserva). */
    private String dataInicio;
    private String dataFim;

    public BookingAnimal(int idAnimal, int idQuarto, List<Integer> servicos) {
        this.idAnimal = idAnimal;
        this.idQuarto = idQuarto;
        this.servicos = servicos;
    }

    static BookingAnimal fromJson(JSONObject json) {
        List<Integer> servicos = new ArrayList<>();
        JSONArray lista = json.optJSONArray("servicos");
        for (int i = 0; lista != null && i < lista.length(); i++) {
            servicos.add(lista.optInt(i));
        }
        BookingAnimal a = new BookingAnimal(json.optInt("id_animal", -1), json.optInt("id_quarto", -1), servicos);
        a.nome = Json.texto(json, "nome");
        a.especie = Json.texto(json, "especie");
        a.quarto = Json.texto(json, "quarto");
        a.dataInicio = Json.texto(json, "datainicio");
        a.dataFim = Json.texto(json, "datafim");
        return a;
    }

    /** Como a API o recebe no POST e no PUT. */
    public JSONObject toJson() throws JSONException {
        return new JSONObject()
                .put("id_animal", idAnimal)
                .put("id_quarto", idQuarto)
                .put("servicos", new JSONArray(servicos))
                .put("datainicio", Json.valor(dataInicio))
                .put("datafim", Json.valor(dataFim));
    }

    /** Mantém as datas próprias que o animal já tinha na reserva. */
    public void setDatas(String inicio, String fim) {
        dataInicio = inicio;
        dataFim = fim;
    }

    public int getIdAnimal() { return idAnimal; }

    public int getIdQuarto() { return idQuarto; }

    public List<Integer> getServicos() { return servicos; }

    public String getNome() { return nome; }

    public String getEspecie() { return especie; }

    public String getQuarto() { return quarto; }

    public String getDataInicio() { return dataInicio; }

    public String getDataFim() { return dataFim; }
}
