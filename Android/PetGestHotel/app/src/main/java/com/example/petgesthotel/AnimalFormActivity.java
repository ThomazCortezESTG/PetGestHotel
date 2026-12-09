package com.example.petgesthotel;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.os.BundleCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.Ficheiro;
import com.example.petgesthotel.databinding.ActivityAnimalFormBinding;
import com.example.petgesthotel.databinding.ItemDocumentoBinding;
import com.example.petgesthotel.modelo.Animal;
import com.example.petgesthotel.modelo.Documento;
import com.example.petgesthotel.modelo.Raca;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Ficha de um animal: cria (POST api/animais) ou edita (PUT api/animais/{id}) e remove
 * (DELETE api/animais/{id}).
 *
 * As raças vêm de api/racas. Primeiro escolhe-se a espécie e as listas de raças só mostram
 * as dessa espécie (a API não aceita um cruzamento de cão com gato).
 *
 * Fotografia e boletim de vacinas: como no formulário do site, as mudanças ficam pendentes
 * e só vão para o servidor ao carregar em "Guardar", depois dos dados (o animal novo
 * precisa de existir primeiro). Vão um pedido de cada vez (ver proximoFicheiro).
 *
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
    private static final String ESTADO_ANIMAL = "animal";
    private static final String ESTADO_FOTO_NOVA = "foto_nova";
    private static final String ESTADO_REMOVER_FOTO = "remover_foto";
    private static final String ESTADO_CAMERA = "camera";
    private static final String ESTADO_CAMERA_DOCUMENTO = "camera_documento";
    private static final String ESTADO_DOCS_NOVOS = "docs_novos";
    private static final String ESTADO_DOCS_REMOVER = "docs_remover";
    private static final String ESTADO_MENSAGEM = "mensagem";

    /** Igual ao site (PetStorage::MAX_DOCS). */
    private static final int MAX_DOCUMENTOS = 5;

    private ActivityAnimalFormBinding binding;
    private Animal animal;
    private CampoData data;

    // ---- Ficheiros pendentes (vão para o servidor ao guardar) ----
    /** Fotografia escolhida, ainda por enviar. */
    private Uri fotoNova;
    /** Tirar a fotografia atual ao guardar. */
    private boolean removerFoto;
    /** Onde a câmara está a gravar (sobrevive se o Android fechar a app durante a fotografia). */
    private Uri fotoCamera;
    private boolean cameraParaDocumento;
    /** Documentos escolhidos, ainda por enviar. */
    private final ArrayList<Uri> docsNovos = new ArrayList<>();
    /** Documentos do servidor que saem ao guardar. */
    private final ArrayList<Integer> docsRemover = new ArrayList<>();
    /** Documentos que já estão no servidor. */
    private List<Documento> documentos = new ArrayList<>();
    private boolean documentosCarregados;
    /** Depois de os dados ficarem gravados: a mensagem para a lista (mesmo que um ficheiro falhe). */
    private String mensagemFinal;
    private boolean ocupado;

    private final ActivityResultLauncher<PickVisualMediaRequest> escolherFoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    usarFoto(uri);
                }
            });

    private final ActivityResultLauncher<String[]> escolherDocumento =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    juntarDocumento(uri);
                }
            });

    private final ActivityResultLauncher<Uri> tirarFotografia =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), tirada -> {
                Uri foto = fotoCamera;
                fotoCamera = null;
                if (!Boolean.TRUE.equals(tirada) || foto == null) {
                    return;
                }
                if (cameraParaDocumento) {
                    juntarDocumento(foto);
                } else {
                    usarFoto(foto);
                }
            });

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

        animal = savedInstanceState == null ? null : lerAnimal(savedInstanceState.getString(ESTADO_ANIMAL));
        if (animal == null) {
            animal = lerAnimal(getIntent().getStringExtra(EXTRA_ANIMAL));
        }
        data = new CampoData(binding.tilData, getSupportFragmentManager(), 0);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        mostrarTitulo();

        if (savedInstanceState != null) {
            fotoNova = BundleCompat.getParcelable(savedInstanceState, ESTADO_FOTO_NOVA, Uri.class);
            removerFoto = savedInstanceState.getBoolean(ESTADO_REMOVER_FOTO);
            fotoCamera = BundleCompat.getParcelable(savedInstanceState, ESTADO_CAMERA, Uri.class);
            cameraParaDocumento = savedInstanceState.getBoolean(ESTADO_CAMERA_DOCUMENTO);
            ArrayList<Uri> novos = BundleCompat.getParcelableArrayList(savedInstanceState, ESTADO_DOCS_NOVOS, Uri.class);
            if (novos != null) {
                docsNovos.addAll(novos);
            }
            ArrayList<Integer> remover = savedInstanceState.getIntegerArrayList(ESTADO_DOCS_REMOVER);
            if (remover != null) {
                docsRemover.addAll(remover);
            }
            mensagemFinal = savedInstanceState.getString(ESTADO_MENSAGEM);
            if (mensagemFinal != null) {
                devolverMensagem(mensagemFinal);
            }
        }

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

        // a medalha mostra a inicial do nome que se está a escrever
        Formulario.aoEscrever(binding.etNome, this::mostrarFoto);
        binding.fotoAnimal.setOnClickListener(v -> opcoesFoto());
        binding.bFoto.setOnClickListener(v -> opcoesFoto());
        binding.bJuntarDocumento.setOnClickListener(v -> opcoesDocumento());
        mostrarFoto();

        documentosCarregados = animal.isNovo();
        mostrarDocumentos();

        carregarRacas();
        if (!animal.isNovo()) {
            carregarDocumentos();
        }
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
        // o animal pode já ter sido criado (um ficheiro falhou depois): não voltar a criá-lo
        estado.putString(ESTADO_ANIMAL, animal.toJsonCompleto().toString());
        estado.putParcelable(ESTADO_FOTO_NOVA, fotoNova);
        estado.putBoolean(ESTADO_REMOVER_FOTO, removerFoto);
        estado.putParcelable(ESTADO_CAMERA, fotoCamera);
        estado.putBoolean(ESTADO_CAMERA_DOCUMENTO, cameraParaDocumento);
        estado.putParcelableArrayList(ESTADO_DOCS_NOVOS, docsNovos);
        estado.putIntegerArrayList(ESTADO_DOCS_REMOVER, docsRemover);
        estado.putString(ESTADO_MENSAGEM, mensagemFinal);
    }

    private static Integer lerId(Bundle estado, String chave) {
        return estado.containsKey(chave) ? estado.getInt(chave) : null;
    }

    private static Animal lerAnimal(String json) {
        if (json == null) {
            return new Animal();
        }
        try {
            return Animal.fromJson(new JSONObject(json));
        } catch (JSONException e) {
            return new Animal();
        }
    }

    private void mostrarTitulo() {
        binding.toolbar.setTitle(animal.isNovo() ? "Novo animal" : animal.getNome());
        binding.bRemover.setVisibility(animal.isNovo() ? View.GONE : View.VISIBLE);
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
                mostrarFoto(); // a cor da medalha é a da espécie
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
                    mostrarFoto();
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
                // a partir daqui o animal existe: se um ficheiro falhar, "Guardar" outra vez faz PUT
                animal = gravado;
                mostrarTitulo();
                if (mensagemFinal == null) {
                    mensagemFinal = gravado.getNome() + (novo ? " foi adicionado." : " foi guardado.");
                }
                devolverMensagem(mensagemFinal);
                proximoFicheiro();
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

    // ---- Fotografia ----

    private boolean temFotografia() {
        return fotoNova != null || (!removerFoto && animal.getFotoUrl() != null);
    }

    /** Medalha com a inicial e a cor da espécie; por cima, a fotografia (nova ou a do servidor). */
    private void mostrarFoto() {
        String nome = Formulario.texto(binding.etNome);
        Medalha.pintar(binding.tvInicial, nome != null ? nome : animal.getNome(), especie);

        if (fotoNova != null) {
            Uri pedida = fotoNova;
            binding.ivFoto.setVisibility(View.VISIBLE);
            binding.ivFoto.setTag(null);
            binding.ivFoto.setImageDrawable(null);
            Ficheiros.miniatura(this, pedida, 300, imagem -> {
                if (pedida.equals(fotoNova)) {
                    binding.ivFoto.setImageBitmap(imagem);
                }
            });
            binding.tvFotoEstado.setText("Fotografia nova: fica gravada quando carregar em Guardar.");
        } else if (!removerFoto && animal.getFotoUrl() != null) {
            binding.ivFoto.setVisibility(View.VISIBLE);
            ApiClient.getInstance(this).carregarImagem(animal.getFotoUrl(), binding.ivFoto);
            binding.tvFotoEstado.setText("Ajuda a equipa a reconhecê-lo à chegada.");
        } else {
            binding.ivFoto.setVisibility(View.GONE);
            binding.ivFoto.setTag(null);
            binding.tvFotoEstado.setText(removerFoto
                    ? "A fotografia sai quando carregar em Guardar."
                    : "Ajuda a equipa a reconhecê-lo à chegada.");
        }
        binding.bFoto.setText(temFotografia() ? "Alterar fotografia" : "Escolher fotografia");
    }

    private void opcoesFoto() {
        if (ocupado) {
            return;
        }
        FolhaOpcoes folha = new FolhaOpcoes(this, "Fotografia")
                .opcao(R.drawable.ic_photo_camera, "Tirar fotografia", () -> abrirCamera(false))
                .opcao(R.drawable.ic_photo_library, "Escolher da galeria", () -> escolherFoto.launch(
                        new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build()));
        if (temFotografia()) {
            folha.opcaoPerigo(R.drawable.ic_delete, "Remover fotografia", () -> {
                fotoNova = null;
                removerFoto = animal.getFotoUrl() != null;
                mostrarFoto();
            });
        }
        folha.mostrar();
    }

    private void usarFoto(Uri uri) {
        fotoNova = uri;
        removerFoto = false;
        mostrarFoto();
    }

    private void abrirCamera(boolean paraDocumento) {
        cameraParaDocumento = paraDocumento;
        fotoCamera = Ficheiros.novaFotoCamera(this, paraDocumento ? "boletim" : "foto");
        try {
            tirarFotografia.launch(fotoCamera);
        } catch (ActivityNotFoundException e) {
            fotoCamera = null;
            aviso("Não encontrámos nenhuma app de câmara neste telemóvel.");
        }
    }

    // ---- Boletim de vacinas ----

    private void carregarDocumentos() {
        documentosCarregados = false;
        mostrarDocumentos();
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).listarDocumentos(animal.getId(),
                new ApiClient.Callback<List<Documento>>() {
                    @Override
                    public void onSucesso(List<Documento> lista) {
                        documentos = lista;
                        documentosCarregados = true;
                        mostrarDocumentos();
                    }

                    @Override
                    public void onErro(ApiErro erro) {
                        binding.tvDocsAjuda.setText("Não foi possível carregar os documentos. Toque para tentar outra vez.");
                        binding.tvDocsAjuda.setOnClickListener(v -> carregarDocumentos());
                    }
                }));
    }

    private int totalDocumentos() {
        int total = docsNovos.size();
        for (Documento d : documentos) {
            if (!docsRemover.contains(d.getId())) {
                total++;
            }
        }
        return total;
    }

    private void mostrarDocumentos() {
        binding.listaDocumentos.removeAllViews();
        for (Documento doc : documentos) {
            if (docsRemover.contains(doc.getId())) {
                continue;
            }
            ItemDocumentoBinding item = novoItem(doc.getNome(), doc.getDescricao(), doc.isPdf());
            item.getRoot().setOnClickListener(v -> abrirDocumento(doc));
            item.bTirar.setOnClickListener(v -> tirarDocumento(doc));
        }
        for (Uri uri : docsNovos) {
            boolean pdf = Ficheiros.PDF.equals(Ficheiros.mime(this, uri));
            ItemDocumentoBinding item = novoItem(Ficheiros.nome(this, uri), "Por enviar: vai ao guardar", pdf);
            item.getRoot().setOnClickListener(v -> {
                if (!ocupado && !Ficheiros.abrirNoutraApp(this, uri, Ficheiros.mime(this, uri))) {
                    aviso("Não há nenhuma app para abrir este ficheiro.");
                }
            });
            item.bTirar.setOnClickListener(v -> {
                if (!ocupado) {
                    docsNovos.remove(uri);
                    mostrarDocumentos();
                }
            });
        }

        int total = totalDocumentos();
        if (!documentosCarregados) {
            binding.tvDocsAjuda.setText("A carregar os documentos…");
        } else {
            binding.tvDocsAjuda.setText(total == 0
                    ? "Fotografe o boletim ou junte um PDF (até " + MAX_DOCUMENTOS + ")."
                    : total + " de " + MAX_DOCUMENTOS + " documentos. Toque num para o abrir.");
        }
        binding.tvDocsAjuda.setOnClickListener(null);
        binding.tvDocsAjuda.setClickable(false);
        binding.bJuntarDocumento.setEnabled(!ocupado && documentosCarregados && total < MAX_DOCUMENTOS);
    }

    private ItemDocumentoBinding novoItem(String nome, String detalhe, boolean pdf) {
        ItemDocumentoBinding item = ItemDocumentoBinding.inflate(getLayoutInflater(), binding.listaDocumentos, true);
        item.tvNome.setText(nome);
        item.tvDetalhe.setText(detalhe);
        item.ivTipo.setImageResource(pdf ? R.drawable.ic_picture_as_pdf : R.drawable.ic_image);
        item.bTirar.setContentDescription("Tirar " + nome);
        return item;
    }

    private void opcoesDocumento() {
        if (ocupado) {
            return;
        }
        new FolhaOpcoes(this, "Juntar ao boletim de vacinas")
                .opcao(R.drawable.ic_photo_camera, "Fotografar o boletim", () -> abrirCamera(true))
                .opcao(R.drawable.ic_attach_file, "Escolher ficheiro (PDF ou imagem)",
                        () -> escolherDocumento.launch(new String[]{Ficheiros.PDF, "image/*"}))
                .mostrar();
    }

    private void juntarDocumento(Uri uri) {
        String mime = Ficheiros.mime(this, uri);
        if (mime == null || !(Ficheiros.PDF.equals(mime) || mime.startsWith("image/"))) {
            aviso("Use um PDF ou uma imagem.");
            return;
        }
        if (totalDocumentos() >= MAX_DOCUMENTOS) {
            aviso("Pode ter no máximo " + MAX_DOCUMENTOS + " documentos. Tire algum antes de juntar mais.");
            return;
        }
        docsNovos.add(uri);
        mostrarDocumentos();
    }

    /** Um documento do servidor só sai ao guardar, e dá para voltar atrás. */
    private void tirarDocumento(Documento doc) {
        if (ocupado) {
            return;
        }
        docsRemover.add(doc.getId());
        mostrarDocumentos();
        Snackbar.make(binding.main, "«" + doc.getNome() + "» sai quando carregar em Guardar.", Snackbar.LENGTH_LONG)
                .setAction("Anular", v -> {
                    docsRemover.remove(Integer.valueOf(doc.getId()));
                    mostrarDocumentos();
                })
                .show();
    }

    /** Descarrega o documento (precisa do token) e abre-o no visualizador do telemóvel. */
    private void abrirDocumento(Documento doc) {
        if (ocupado) {
            return;
        }
        aviso("A abrir «" + doc.getNome() + "»…");
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).descarregar(doc.getUrl(), new ApiClient.Callback<byte[]>() {
            @Override
            public void onSucesso(byte[] dados) {
                try {
                    Uri uri = Ficheiros.guardarDescarregado(AnimalFormActivity.this, doc.getId() + "_" + doc.getNome(), dados);
                    if (!Ficheiros.abrirNoutraApp(AnimalFormActivity.this, uri, doc.getMime())) {
                        aviso("Não há nenhuma app para abrir este ficheiro.");
                    }
                } catch (IOException e) {
                    aviso("Não foi possível abrir o documento.");
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                aviso(mensagemDeErro(erro));
            }
        }));
    }

    // ---- Enviar os ficheiros, depois de os dados ficarem gravados ----

    /**
     * Faz a próxima mudança pendente (remover a foto, enviar a foto nova, remover documentos,
     * enviar documentos) e volta a chamar-se quando ela acaba. Sem nada pendente, volta à lista.
     * Cada passo só sai da lista de pendentes quando corre bem: se um falhar, "Guardar" retoma daí.
     */
    private void proximoFicheiro() {
        int id = animal.getId();
        ApiClient api = ApiClient.getInstance(this);

        if (removerFoto && fotoNova == null) {
            aTrabalhar(true, "A remover a fotografia…");
            api.removerFotoAnimal(id, depois(atualizado -> {
                animal = atualizado;
                removerFoto = false;
            }));
        } else if (fotoNova != null) {
            aTrabalhar(true, "A enviar a fotografia…");
            Ficheiros.preparar(this, fotoNova, Ficheiros.LADO_FOTO, new Ficheiros.Pronto() {
                @Override
                public void onPronto(Ficheiro foto) {
                    api.enviarFotoAnimal(id, foto, depois(atualizado -> {
                        animal = atualizado;
                        fotoNova = null;
                        removerFoto = false;
                    }));
                }

                @Override
                public void onErro(String mensagem) {
                    falhouFicheiro(mensagem);
                }
            });
        } else if (!docsRemover.isEmpty()) {
            Integer doc = docsRemover.get(0);
            aTrabalhar(true, "A atualizar o boletim…");
            api.removerDocumento(id, doc, new ApiClient.Callback<Void>() {
                @Override
                public void onSucesso(Void nada) {
                    documentoRemovido(doc);
                }

                @Override
                public void onErro(ApiErro erro) {
                    if (erro.status == 404) {
                        documentoRemovido(doc); // já não existia: o objetivo está cumprido
                    } else {
                        falhouFicheiro(mensagemDeErro(erro));
                    }
                }
            });
        } else if (!docsNovos.isEmpty()) {
            Uri uri = docsNovos.get(0);
            aTrabalhar(true, "A enviar o boletim (falta" + (docsNovos.size() == 1 ? " 1)…" : "m " + docsNovos.size() + ")…"));
            Ficheiros.preparar(this, uri, Ficheiros.LADO_DOCUMENTO, new Ficheiros.Pronto() {
                @Override
                public void onPronto(Ficheiro documento) {
                    api.enviarDocumento(id, documento, depois(lista -> {
                        documentos = lista;
                        docsNovos.remove(uri);
                    }));
                }

                @Override
                public void onErro(String mensagem) {
                    falhouFicheiro("«" + Ficheiros.nome(AnimalFormActivity.this, uri) + "»: " + mensagem);
                }
            });
        } else {
            terminar(mensagemFinal);
        }
    }

    private interface Passo<T> {
        void feito(T resultado);
    }

    /** Callback de um passo: regista o que mudou e segue para o próximo. */
    private <T> ApiClient.Callback<T> depois(Passo<T> passo) {
        return new ApiClient.Callback<T>() {
            @Override
            public void onSucesso(T resultado) {
                passo.feito(resultado);
                proximoFicheiro();
            }

            @Override
            public void onErro(ApiErro erro) {
                falhouFicheiro(mensagemDeErro(erro));
            }
        };
    }

    private void documentoRemovido(Integer doc) {
        docsRemover.remove(doc);
        List<Documento> restantes = new ArrayList<>();
        for (Documento d : documentos) {
            if (d.getId() != doc) {
                restantes.add(d);
            }
        }
        documentos = restantes;
        proximoFicheiro();
    }

    /** Os dados já estão gravados; o que ficou por fazer continua pendente para "Guardar" outra vez. */
    private void falhouFicheiro(String mensagem) {
        aTrabalhar(false, null);
        mostrarFoto();
        mostrarDocumentos();
        Snackbar.make(binding.main, "Os dados ficaram guardados, mas: " + mensagem, Snackbar.LENGTH_INDEFINITE)
                .setAction("Tentar outra vez", v -> guardar())
                .show();
    }

    // ---- Ajudas ----

    /** Enquanto espera pela API, os botões ficam desligados para não enviar o pedido duas vezes. */
    private void aTrabalhar(boolean aTrabalhar, String textoGuardar) {
        ocupado = aTrabalhar;
        binding.bGuardar.setEnabled(!aTrabalhar);
        binding.bRemover.setEnabled(!aTrabalhar);
        binding.bFoto.setEnabled(!aTrabalhar);
        binding.fotoAnimal.setEnabled(!aTrabalhar);
        binding.bJuntarDocumento.setEnabled(!aTrabalhar && documentosCarregados
                && totalDocumentos() < MAX_DOCUMENTOS);
        binding.bGuardar.setText(aTrabalhar && textoGuardar != null ? textoGuardar : "Guardar");
    }

    private void aviso(String mensagem) {
        Snackbar.make(binding.main, mensagem, Snackbar.LENGTH_LONG).show();
    }

    /** A lista recarrega e mostra a mensagem, mesmo que se saia com a seta depois de uma falha. */
    private void devolverMensagem(String mensagem) {
        Intent resultado = new Intent();
        resultado.putExtra(EXTRA_MENSAGEM, mensagem);
        setResult(RESULT_OK, resultado);
    }

    /** Volta à lista, que recarrega e mostra a mensagem. */
    private void terminar(String mensagem) {
        devolverMensagem(mensagem);
        finish();
    }
}
