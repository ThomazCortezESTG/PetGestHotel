package com.example.petgesthotel;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.petgesthotel.adaptadores.MensagemRecyclerAdaptador;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.TempoReal;
import com.example.petgesthotel.databinding.ActivityConversaBinding;
import com.example.petgesthotel.modelo.Conversa;
import com.example.petgesthotel.modelo.Datas;
import com.example.petgesthotel.modelo.Mensagem;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * Uma conversa do chat (GET api/conversas/{id}) e a caixa para escrever
 * (POST api/conversas/{id}/mensagens).
 *
 * Tempo real: enquanto o ecrã está à vista, ouve o tópico da conversa no Mosquitto. Cada aviso
 * só diz "há uma mensagem nova", e a app pede à API as que tem depois da última (…/mensagens?depois=).
 * Se o Mosquitto não estiver ligado, pergunta à API de 15 em 15 segundos, como o site.
 */
public class ConversaActivity extends ApiActivity implements TempoReal.Ouvinte {

    /** Id da conversa a abrir. */
    public static final String EXTRA_ID = "id";
    /** Título para mostrar logo, antes de a conversa chegar (os nomes dos animais). */
    public static final String EXTRA_TITULO = "titulo";

    /** Sem Mosquitto, de quanto em quanto tempo se pergunta à API se há mensagens novas. */
    private static final long INTERVALO_MS = 15_000;

    private ActivityConversaBinding binding;
    private MensagemRecyclerAdaptador adaptador;
    private LinearLayoutManager gestor;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int idConversa;
    private Conversa conversa;
    /** Já há um pedido de mensagens novas a caminho: outro aviso só marca que é preciso repetir. */
    private boolean aBuscar;
    private boolean buscarOutraVez;
    private boolean aVista;

    private final Runnable perguntar = new Runnable() {
        @Override
        public void run() {
            if (!TempoReal.getInstance().isLigado()) {
                buscarNovas();
            }
            handler.postDelayed(this, INTERVALO_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityConversaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // o teclado (ime) empurra a caixa de texto para cima em vez de a tapar
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        idConversa = getIntent().getIntExtra(EXTRA_ID, 0);
        binding.toolbar.setTitle(getIntent().getStringExtra(EXTRA_TITULO));
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adaptador = new MensagemRecyclerAdaptador(this::abrirAnexo);
        gestor = new LinearLayoutManager(this);
        gestor.setStackFromEnd(true);
        binding.lista.setLayoutManager(gestor);
        binding.lista.setAdapter(adaptador);
        // quando o teclado abre a lista encolhe: manter a última mensagem à vista
        binding.lista.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (b < ob && adaptador.getItemCount() > 0) {
                binding.lista.post(() -> binding.lista.scrollToPosition(adaptador.getItemCount() - 1));
            }
        });

        // o Enter muda de linha (como no WhatsApp); envia-se com o botão
        binding.bEnviar.setOnClickListener(v -> enviar());
        binding.erro.bTentar.setOnClickListener(v -> carregar());

        comAcessoRedeLocal(this::carregar);
    }

    @Override
    protected void onStart() {
        super.onStart();
        aVista = true;
        if (conversa != null) {
            comecarAOuvir();
            // enquanto esteve noutra app podem ter chegado mensagens
            buscarNovas();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        aVista = false;
        TempoReal.getInstance().deixarDeOuvir(this);
        handler.removeCallbacks(perguntar);
    }

    // ------------------------------------------------------------------ carregar

    private void carregar() {
        binding.carregar.setVisibility(View.VISIBLE);
        binding.erro.getRoot().setVisibility(View.GONE);
        ApiClient.getInstance(this).abrirConversa(idConversa, new ApiClient.Callback<ApiClient.ConversaCompleta>() {
            @Override
            public void onSucesso(ApiClient.ConversaCompleta resultado) {
                if (isDestroyed()) {
                    return;
                }
                binding.carregar.setVisibility(View.GONE);
                binding.lista.setVisibility(View.VISIBLE);
                mostrarCabecalho(resultado.conversa);
                adaptador.setMensagens(resultado.mensagens);
                irParaOFim();
                ApiClient.getInstance(ConversaActivity.this).marcarConversaLida(idConversa);
                if (aVista) {
                    comecarAOuvir();
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                if (isDestroyed()) {
                    return;
                }
                binding.carregar.setVisibility(View.GONE);
                binding.lista.setVisibility(View.GONE);
                binding.erro.tvErro.setText(mensagemDeErro(erro));
                binding.erro.getRoot().setVisibility(View.VISIBLE);
            }
        });
    }

    /** Título, com quem se fala e, em baixo, a caixa de texto ou o motivo de não se poder escrever. */
    private void mostrarCabecalho(Conversa c) {
        conversa = c;
        binding.toolbar.setTitle(c.getTitulo());
        String datas = Datas.diaCurto(c.getEntrada()) + " – " + Datas.diaCurto(c.getSaida());
        binding.toolbar.setSubtitle(c.getResponsavel() != null
                ? "Com " + c.getResponsavel().getNome() + " · " + datas
                : datas);

        binding.escrever.setVisibility(c.isPodeEscrever() ? View.VISIBLE : View.GONE);
        binding.tvSemEscrita.setVisibility(c.isPodeEscrever() ? View.GONE : View.VISIBLE);
        binding.tvSemEscrita.setText(c.getMotivoSemEscrita());
    }

    private void comecarAOuvir() {
        TempoReal.getInstance().ouvir(conversa.getMqttTopic(), this);
        handler.removeCallbacks(perguntar);
        handler.postDelayed(perguntar, INTERVALO_MS);
    }

    // ------------------------------------------------------------------ tempo real

    @Override
    public void onAviso(String topico, String aviso) {
        buscarNovas();
    }

    @Override
    public void onLigado() {
        // os avisos de enquanto esteve desligado perderam-se
        buscarNovas();
    }

    /** Pede à API as mensagens depois da última que está no ecrã. */
    private void buscarNovas() {
        if (conversa == null) {
            return;
        }
        if (aBuscar) {
            buscarOutraVez = true;
            return;
        }
        aBuscar = true;
        ApiClient.getInstance(this).mensagensDepois(idConversa, adaptador.getUltimoId(), new ApiClient.Callback<List<Mensagem>>() {
            @Override
            public void onSucesso(List<Mensagem> novas) {
                aBuscar = false;
                if (isDestroyed()) {
                    return;
                }
                mostrarNovas(novas);
                if (buscarOutraVez) {
                    buscarOutraVez = false;
                    buscarNovas();
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                // sem rede: tenta-se outra vez no próximo aviso ou passados 15 segundos
                aBuscar = false;
                buscarOutraVez = false;
            }
        });
    }

    private void mostrarNovas(List<Mensagem> novas) {
        boolean estavaNoFim = estaNoFim();
        if (adaptador.acrescentar(novas) == 0) {
            return;
        }
        if (estavaNoFim) {
            irParaOFim();
        }
        boolean doHotel = false;
        boolean sistema = false;
        for (Mensagem m : novas) {
            doHotel |= !m.isMinha();
            sistema |= m.isSistema();
        }
        // estou a ver a conversa: o que chegou já conta como lido
        if (doHotel && aVista) {
            ApiClient.getInstance(this).marcarConversaLida(idConversa);
        }
        // avisos do hotel podem mudar o cabeçalho (outro colaborador, reserva terminada)
        if (sistema) {
            atualizarCabecalho();
        }
    }

    private void atualizarCabecalho() {
        ApiClient.getInstance(this).abrirConversa(idConversa, new ApiClient.Callback<ApiClient.ConversaCompleta>() {
            @Override
            public void onSucesso(ApiClient.ConversaCompleta resultado) {
                if (!isDestroyed()) {
                    mostrarCabecalho(resultado.conversa);
                    adaptador.acrescentar(resultado.mensagens);
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                // fica o cabeçalho que já estava
            }
        });
    }

    // ------------------------------------------------------------------ enviar

    private void enviar() {
        String texto = binding.etTexto.getText() == null ? "" : binding.etTexto.getText().toString().trim();
        if (texto.isEmpty() || conversa == null || binding.pEnviar.getVisibility() == View.VISIBLE) {
            return;
        }
        aEnviar(true);
        ApiClient.getInstance(this).enviarMensagem(idConversa, texto, new ApiClient.Callback<Mensagem>() {
            @Override
            public void onSucesso(Mensagem mensagem) {
                if (isDestroyed()) {
                    return;
                }
                aEnviar(false);
                binding.etTexto.setText("");
                adaptador.acrescentar(Collections.singletonList(mensagem));
                irParaOFim();
            }

            @Override
            public void onErro(ApiErro erro) {
                if (isDestroyed()) {
                    return;
                }
                // o texto fica na caixa, para poder tentar outra vez
                aEnviar(false);
                aviso(mensagemDeErro(erro));
                if (erro.isValidacao()) {
                    // ex.: a reserva terminou entretanto e a conversa ficou só de leitura
                    atualizarCabecalho();
                }
            }
        });
    }

    private void aEnviar(boolean sim) {
        binding.pEnviar.setVisibility(sim ? View.VISIBLE : View.GONE);
        binding.bEnviar.setVisibility(sim ? View.INVISIBLE : View.VISIBLE);
    }

    // ------------------------------------------------------------------ fotografias e vídeos

    /**
     * Descarrega a fotografia ou o vídeo (o endereço precisa do token) e abre-o no
     * visualizador do telemóvel, como os documentos de vacinas.
     */
    private void abrirAnexo(Mensagem m) {
        if (adaptador.isAAbrir(m)) {
            return;
        }
        adaptador.setAAbrir(m, true);
        ApiClient.getInstance(this).descarregar(m.getAnexoUrl(), new ApiClient.Callback<byte[]>() {
            @Override
            public void onSucesso(byte[] dados) {
                if (isDestroyed()) {
                    return;
                }
                adaptador.setAAbrir(m, false);
                String mime = m.getAnexoMime() != null ? m.getAnexoMime() : (m.isVideo() ? "video/mp4" : "image/jpeg");
                String nome = "chat_" + m.getId() + extensao(mime);
                try {
                    Uri uri = Ficheiros.guardarDescarregado(ConversaActivity.this, nome, dados);
                    if (!Ficheiros.abrirNoutraApp(ConversaActivity.this, uri, mime)) {
                        aviso(m.isVideo()
                                ? "Não há nenhuma app para ver vídeos neste telemóvel."
                                : "Não há nenhuma app para ver fotografias neste telemóvel.");
                    }
                } catch (IOException e) {
                    aviso("Não foi possível abrir o ficheiro.");
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                if (isDestroyed()) {
                    return;
                }
                adaptador.setAAbrir(m, false);
                aviso(mensagemDeErro(erro));
            }
        });
    }

    private static String extensao(String mime) {
        switch (mime) {
            case "image/png":
                return ".png";
            case "image/webp":
                return ".webp";
            case "image/gif":
                return ".gif";
            case "video/webm":
                return ".webm";
            case "video/quicktime":
                return ".mov";
            case "video/mp4":
                return ".mp4";
            default:
                return mime.startsWith("video/") ? ".mp4" : ".jpg";
        }
    }

    // ------------------------------------------------------------------ ajudas

    private boolean estaNoFim() {
        int total = adaptador.getItemCount();
        return total == 0 || gestor.findLastVisibleItemPosition() >= total - 2;
    }

    private void irParaOFim() {
        if (adaptador.getItemCount() > 0) {
            binding.lista.scrollToPosition(adaptador.getItemCount() - 1);
        }
    }

    private void aviso(String mensagem) {
        Snackbar.make(binding.getRoot(), mensagem, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.escrever.getVisibility() == View.VISIBLE ? binding.escrever : null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        TempoReal.getInstance().deixarDeOuvir(this);
    }
}
