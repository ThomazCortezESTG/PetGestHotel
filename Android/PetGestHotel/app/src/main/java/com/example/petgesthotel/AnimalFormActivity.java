package com.example.petgesthotel;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.ActivityAnimalFormBinding;
import com.example.petgesthotel.modelo.Animal;
import com.example.petgesthotel.modelo.Raca;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Ficha de um animal: cria (POST api/animais) ou edita (PUT api/animais/{id}) e remove
 * (DELETE api/animais/{id}).
 *
 * As raças vêm de api/racas. Primeiro escolhe-se a espécie e as listas de raças só mostram
 * as dessa espécie (a API não aceita um cruzamento de cão com gato).
 * Devolve RESULT_OK com uma mensagem quando algo mudou, para a lista recarregar.
 */
public class AnimalFormActivity extends ApiActivity {

    /** O animal a editar, em JSON (Animal.toJsonCompleto). Sem ele, a ficha é de um animal novo. */
    public static final String EXTRA_ANIMAL = "animal";
    /** Na resposta: o que aconteceu ("Tobias guardado."), para a lista mostrar. */
    public static final String EXTRA_MENSAGEM = "mensagem";

    private static final String ESTADO_ESPECIE = "especie";
    private static final String ESTADO_PRINCIPAL = "id_raca_principal";
    private static final String ESTADO_SECUNDARIA = "id_raca_secundaria";
    private static final String ESTADO_DATA = "data";

    private ActivityAnimalFormBinding binding;
    private Animal animal;
    private CampoData data;

    private List<Raca> todasRacas;
    /** Raças da espécie escolhida (lista da raça principal). */
    private final List<Raca> racasDaEspecie = new ArrayList<>();
    /** Opções da raça secundária: as da espécie menos a principal (a 1.ª opção do ecrã é "Nenhuma"). */
    private final List<Raca> opcoesSecundaria = new ArrayList<>();

    private String especie;
    private Integer idPrincipal;
    private Integer idSecundaria;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityAnimalFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // barras do sistema + teclado (ver LoginActivity)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        animal = lerAnimal();
        data = new CampoData(binding.tilData, getSupportFragmentManager(), 0);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setTitle(animal.isNovo() ? "Novo animal" : animal.getNome());
        binding.bRemover.setVisibility(animal.isNovo() ? View.GONE : View.VISIBLE);

        if (savedInstanceState == null) {
            binding.etNome.setText(animal.getNome());
            binding.etVacinas.setText(animal.getVacinas());
            binding.etObservacoes.setText(animal.getObservacoes());
            data.setValor(animal.getData());
            especie = animal.getEspecie();
            idPrincipal = animal.getIdRacaPrincipal();
            idSecundaria = animal.getIdRacaSecundaria();
        } else {
            // rodou o telemóvel: os textos voltam sozinhos, as escolhas não
            data.setValor(savedInstanceState.getString(ESTADO_DATA));
            especie = savedInstanceState.getString(ESTADO_ESPECIE);
            idPrincipal = lerId(savedInstanceState, ESTADO_PRINCIPAL);
            idSecundaria = lerId(savedInstanceState, ESTADO_SECUNDARIA);
        }

        ligarListas();
        Formulario.limparErroAoEscrever(binding.tilNome, binding.tilVacinas, binding.tilObservacoes);
        binding.bGuardar.setOnClickListener(v -> guardar());
        binding.bRemover.setOnClickListener(v -> confirmarRemover());

        carregarRacas();
    }

    @Override
    protected void onSaveInstanceState(Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putString(ESTADO_DATA, data.getValor());
        estado.putString(ESTADO_ESPECIE, especie);
        if (idPrincipal != null) {
            estado.putInt(ESTADO_PRINCIPAL, idPrincipal);
        }
        if (idSecundaria != null) {
            estado.putInt(ESTADO_SECUNDARIA, idSecundaria);
        }
    }

    private static Integer lerId(Bundle estado, String chave) {
        return estado.containsKey(chave) ? estado.getInt(chave) : null;
    }

    private Animal lerAnimal() {
        String json = getIntent().getStringExtra(EXTRA_ANIMAL);
        if (json == null) {
            return new Animal();
        }
        try {
            return Animal.fromJson(new JSONObject(json));
        } catch (JSONException e) {
            return new Animal();
        }
    }

    // ---- Espécie e raças ----

    private void ligarListas() {
        binding.acEspecie.setSimpleItems(Raca.TIPOS);
        binding.acEspecie.setOnItemClickListener((pai, v, posicao, id) -> {
            String escolhida = Raca.TIPOS[posicao];
            if (!escolhida.equals(especie)) {
                especie = escolhida;
                // as raças da outra espécie deixam de servir
                idPrincipal = null;
                idSecundaria = null;
                binding.tilEspecie.setError(null);
                mostrarRacas();
            }
        });

        binding.acRacaPrincipal.setOnItemClickListener((pai, v, posicao, id) -> {
            idPrincipal = racasDaEspecie.get(posicao).getId();
            if (idPrincipal.equals(idSecundaria)) {
                idSecundaria = null; // a secundária tem de ser diferente da principal
            }
            binding.tilRacaPrincipal.setError(null);
            mostrarRacaSecundaria();
        });

        binding.acRacaSecundaria.setOnItemClickListener((pai, v, posicao, id) -> {
            idSecundaria = posicao == 0 ? null : opcoesSecundaria.get(posicao - 1).getId();
            binding.tilRacaSecundaria.setError(null);
        });
    }

    private void carregarRacas() {
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).listarRacas(new ApiClient.Callback<List<Raca>>() {
            @Override
            public void onSucesso(List<Raca> racas) {
                todasRacas = racas;
                // um animal antigo sem espécie conhecida: descobre-a pela raça principal
                if (especie == null && idPrincipal != null) {
                    Raca principal = procurar(idPrincipal);
                    especie = principal == null ? null : principal.getTipo();
                }
                mostrarRacas();
            }

            @Override
            public void onErro(ApiErro erro) {
                Snackbar.make(binding.main, "Não foi possível carregar as raças. " + mensagemDeErro(erro),
                                Snackbar.LENGTH_INDEFINITE)
                        .setAction("Tentar outra vez", v -> carregarRacas())
                        .show();
            }
        }));
    }

    /** Preenche a lista da raça principal com as raças da espécie escolhida. */
    private void mostrarRacas() {
        binding.acEspecie.setText(especie == null ? "" : especie, false);
        racasDaEspecie.clear();
        if (todasRacas != null && especie != null) {
            for (Raca raca : todasRacas) {
                if (especie.equals(raca.getTipo())) {
                    racasDaEspecie.add(raca);
                }
            }
        }
        String[] nomes = new String[racasDaEspecie.size()];
        for (int i = 0; i < nomes.length; i++) {
            nomes[i] = racasDaEspecie.get(i).getNome();
        }
        binding.acRacaPrincipal.setSimpleItems(nomes);
        binding.tilRacaPrincipal.setEnabled(especie != null && todasRacas != null);

        Raca principal = idPrincipal == null ? null : procurar(idPrincipal);
        binding.acRacaPrincipal.setText(principal == null ? "" : principal.getNome(), false);
        mostrarRacaSecundaria();
    }

    private void mostrarRacaSecundaria() {
        opcoesSecundaria.clear();
        for (Raca raca : racasDaEspecie) {
            if (!Integer.valueOf(raca.getId()).equals(idPrincipal)) {
                opcoesSecundaria.add(raca);
            }
        }
        String[] nomes = new String[opcoesSecundaria.size() + 1];
        nomes[0] = "Nenhuma (raça pura)";
        for (int i = 0; i < opcoesSecundaria.size(); i++) {
            nomes[i + 1] = opcoesSecundaria.get(i).getNome();
        }
        binding.acRacaSecundaria.setSimpleItems(nomes);
        binding.tilRacaSecundaria.setEnabled(idPrincipal != null);

        Raca secundaria = idSecundaria == null ? null : procurar(idSecundaria);
        binding.acRacaSecundaria.setText(secundaria == null ? "" : secundaria.getNome(), false);
    }

    private Raca procurar(int id) {
        if (todasRacas != null) {
            for (Raca raca : todasRacas) {
                if (raca.getId() == id) {
                    return raca;
                }
            }
        }
        return null;
    }

    // ---- Guardar ----

    private void guardar() {
        limparErros();
        String nome = Formulario.texto(binding.etNome);

        boolean valido = true;
        if (nome == null) {
            binding.tilNome.setError("Indique o nome do animal.");
            valido = false;
        }
        if (especie == null) {
            binding.tilEspecie.setError("Escolha a espécie.");
            valido = false;
        } else if (idPrincipal == null) {
            binding.tilRacaPrincipal.setError("Escolha a raça.");
            valido = false;
        }
        if (!valido) {
            return;
        }

        animal.setNome(nome);
        animal.setData(data.getValor());
        animal.setIdRacaPrincipal(idPrincipal);
        animal.setIdRacaSecundaria(idSecundaria);
        animal.setVacinas(Formulario.texto(binding.etVacinas));
        animal.setObservacoes(Formulario.texto(binding.etObservacoes));

        boolean novo = animal.isNovo();
        aTrabalhar(true, "A guardar…");
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).guardarAnimal(animal, new ApiClient.Callback<Animal>() {
            @Override
            public void onSucesso(Animal gravado) {
                terminar(gravado.getNome() + (novo ? " foi adicionado." : " foi guardado."));
            }

            @Override
            public void onErro(ApiErro erro) {
                aTrabalhar(false, null);
                if (!(erro.isValidacao() && mostrarErrosCampos(erro.errosCampos))) {
                    Snackbar.make(binding.main, mensagemDeErro(erro), Snackbar.LENGTH_LONG).show();
                }
            }
        }));
    }

    private boolean mostrarErrosCampos(Map<String, String> erros) {
        boolean algum = false;
        for (Map.Entry<String, String> erro : erros.entrySet()) {
            TextInputLayout campo = campoDaApi(erro.getKey());
            if (campo != null) {
                campo.setError(erro.getValue());
                algum = true;
            }
        }
        return algum;
    }

    private TextInputLayout campoDaApi(String nome) {
        switch (nome) {
            case "nome":
                return binding.tilNome;
            case "data":
                return binding.tilData;
            case "id_raca_principal":
                return binding.tilRacaPrincipal;
            case "id_raca_secundaria":
                return binding.tilRacaSecundaria;
            case "vacinas":
                return binding.tilVacinas;
            case "observacoes":
                return binding.tilObservacoes;
            default:
                return null;
        }
    }

    private void limparErros() {
        binding.tilNome.setError(null);
        binding.tilData.setError(null);
        binding.tilEspecie.setError(null);
        binding.tilRacaPrincipal.setError(null);
        binding.tilRacaSecundaria.setError(null);
        binding.tilVacinas.setError(null);
        binding.tilObservacoes.setError(null);
    }

    // ---- Remover ----

    private void confirmarRemover() {
        String nome = animal.getNome();
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remover " + nome + "?")
                .setMessage(nome + " deixa de aparecer na sua lista. Se já esteve no hotel, "
                        + "as reservas e as faturas antigas continuam guardadas.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Remover", (dialogo, qual) -> remover())
                .show();
    }

    private void remover() {
        aTrabalhar(true, null);
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).apagarAnimal(animal.getId(), new ApiClient.Callback<Void>() {
            @Override
            public void onSucesso(Void nada) {
                terminar(animal.getNome() + " foi removido.");
            }

            @Override
            public void onErro(ApiErro erro) {
                aTrabalhar(false, null);
                Snackbar.make(binding.main, mensagemDeErro(erro), Snackbar.LENGTH_LONG).show();
            }
        }));
    }

    // ---- Ajudas ----

    /** Enquanto espera pela API, os botões ficam desligados para não enviar o pedido duas vezes. */
    private void aTrabalhar(boolean aTrabalhar, String textoGuardar) {
        binding.bGuardar.setEnabled(!aTrabalhar);
        binding.bRemover.setEnabled(!aTrabalhar);
        binding.bGuardar.setText(aTrabalhar && textoGuardar != null ? textoGuardar : "Guardar");
    }

    /** Volta à lista, que recarrega e mostra a mensagem. */
    private void terminar(String mensagem) {
        Intent resultado = new Intent();
        resultado.putExtra(EXTRA_MENSAGEM, mensagem);
        setResult(RESULT_OK, resultado);
        finish();
    }
}
