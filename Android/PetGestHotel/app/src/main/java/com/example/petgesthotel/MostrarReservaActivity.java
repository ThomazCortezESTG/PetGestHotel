package com.example.petgesthotel;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.ActivityMostrarReservaBinding;
import com.example.petgesthotel.databinding.ItemReservaLinhaBinding;
import com.example.petgesthotel.modelo.Avaliacao;
import com.example.petgesthotel.modelo.Booking;
import com.example.petgesthotel.modelo.BookingAnimal;
import com.example.petgesthotel.modelo.Datas;
import com.example.petgesthotel.modelo.ServicoExtra;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Locale;

/**
 * Detalhe de uma reserva que já não se pode editar (GET api/bookings/{id}).
 * Os dados são só de leitura. Conforme o estado, o cliente ainda pode:
 * - cancelar, enquanto a API o permitir ("pode_cancelar");
 * - avaliar a estadia, depois de concluída (api/avaliacoes).
 */
public class MostrarReservaActivity extends AppCompatActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private static final Locale PT = Locale.forLanguageTag("pt-PT");

    private int bookingId = -1;
    private ActivityMostrarReservaBinding binding;
    private ApiClient apiClient;
    /** A avaliação desta reserva, ou null se ainda não foi feita. */
    private Avaliacao avaliacao;
    /** Depois de rodar o ecrã: não trocar o que o cliente estava a escrever pelo que está no servidor. */
    private boolean manterEscrito;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMostrarReservaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(
                    // o teclado também conta, para não tapar a caixa do comentário
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        apiClient = ApiClient.getInstance(this);
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.bCancelarReserva.setOnClickListener(v -> confirmarCancelamento());
        binding.bGuardarAvaliacao.setOnClickListener(v -> guardarAvaliacao());
        binding.bApagarAvaliacao.setOnClickListener(v -> confirmarApagarAvaliacao());
        manterEscrito = savedInstanceState != null;
        binding.erro.bTentar.setOnClickListener(v -> carregarReserva());

        bookingId = getIntent().getIntExtra(EXTRA_BOOKING_ID, -1);
        if (bookingId == -1) {
            Toast.makeText(this, "Reserva inválida.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        binding.toolbar.setTitle("Reserva #" + bookingId);

        carregarReserva();
    }

    private void carregarReserva() {
        binding.carregar.setVisibility(View.VISIBLE);
        binding.erro.getRoot().setVisibility(View.GONE);
        apiClient.obterReserva(bookingId, new ApiClient.Callback<Booking>() {
            @Override
            public void onSucesso(Booking b) {
                binding.carregar.setVisibility(View.GONE);
                mostrar(b);
                binding.conteudo.setVisibility(View.VISIBLE);
            }

            @Override
            public void onErro(ApiErro erro) {
                binding.carregar.setVisibility(View.GONE);
                binding.erro.tvErro.setText(erro.mensagem);
                binding.erro.getRoot().setVisibility(View.VISIBLE);
            }
        });
    }

    private void mostrar(Booking b) {
        EtiquetaEstado.pintar(binding.tvEstado, b);

        String motivo = b.getMotivo_rejeicao();
        binding.tvMotivo.setText("Motivo: " + motivo);
        binding.tvMotivo.setVisibility(motivo == null ? View.GONE : View.VISIBLE);

        List<BookingAnimal> linhas = b.getLinhas();
        boolean varios = linhas.size() > 1;
        binding.tvTituloAnimal.setText(varios ? "Animais da reserva" : "Animal da reserva");

        binding.listaAnimais.removeAllViews();
        binding.listaQuartos.removeAllViews();
        for (BookingAnimal a : linhas) {
            ItemReservaLinhaBinding animal = linha(binding.listaAnimais, nome(a), datasProprias(a), null);
            Medalha.pintar(animal.tvInicial, a.getNome(), a.getEspecie());
            animal.tvInicial.setVisibility(View.VISIBLE);

            // com vários animais, cada quarto diz de quem é
            linha(binding.listaQuartos, a.getQuarto() == null ? "-" : a.getQuarto(), varios ? nome(a) : null, null);
        }

        binding.tvEntrada.setText(Datas.dataCompleta(b.getDatainicio()));
        binding.tvSaida.setText(Datas.dataCompleta(b.getDatafim()));
        int noites = b.getNoites();
        binding.tvNoites.setText(noites + (noites == 1 ? " noite" : " noites"));

        binding.tvPrecoTotal.setText(String.format(PT, "%.2f €", b.getPreco()));
        binding.bCancelarReserva.setVisibility(b.podeCancelar() ? View.VISIBLE : View.GONE);

        carregarServicos(linhas, varios);
        if (b.isConcluida()) {
            carregarAvaliacao();
        }
    }

    /** A reserva só traz os ids dos serviços: os nomes e os preços vêm de api/servicos-extras. */
    private void carregarServicos(List<BookingAnimal> linhas, boolean varios) {
        boolean tem = false;
        for (BookingAnimal a : linhas) {
            tem |= !a.getServicos().isEmpty();
        }
        binding.listaServicos.removeAllViews();
        if (!tem) {
            linha(binding.listaServicos, "Sem serviços extra", null, null);
            return;
        }
        linha(binding.listaServicos, "A carregar…", null, null);
        apiClient.listarServicosExtras(new ApiClient.Callback<List<ServicoExtra>>() {
            @Override
            public void onSucesso(List<ServicoExtra> servicos) {
                binding.listaServicos.removeAllViews();
                for (BookingAnimal a : linhas) {
                    for (ServicoExtra s : servicos) {
                        if (a.getServicos().contains(s.getId())) {
                            linha(binding.listaServicos, s.getNome(), varios ? nome(a) : null,
                                    String.format(PT, "%.2f €", s.getPreco()));
                        }
                    }
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                binding.listaServicos.removeAllViews();
                linha(binding.listaServicos, "Não foi possível carregar os serviços", erro.mensagem, null);
            }
        });
    }

    /** Acrescenta uma linha a um dos cartões. O detalhe e o valor são opcionais (null). */
    private ItemReservaLinhaBinding linha(ViewGroup lista, String titulo, String detalhe, String valor) {
        ItemReservaLinhaBinding item = ItemReservaLinhaBinding.inflate(getLayoutInflater(), lista, true);
        item.tvTitulo.setText(titulo);
        item.tvDetalhe.setText(detalhe);
        item.tvDetalhe.setVisibility(detalhe == null ? View.GONE : View.VISIBLE);
        item.tvValor.setText(valor);
        item.tvValor.setVisibility(valor == null ? View.GONE : View.VISIBLE);
        return item;
    }

    private static String nome(BookingAnimal a) {
        return a.getNome() == null ? "Animal" : a.getNome();
    }

    /** "20 dez. a 22 dez." se este animal não fica a estadia toda; senão null. */
    private static String datasProprias(BookingAnimal a) {
        return a.getDataInicio() == null ? null
                : Datas.diaCurto(a.getDataInicio()) + " a " + Datas.diaCurto(a.getDataFim());
    }

    // ---- Avaliação da estadia ----

    /** Procura a avaliação desta reserva entre as que o cliente já fez. */
    private void carregarAvaliacao() {
        apiClient.listarAvaliacoes(new ApiClient.Callback<List<Avaliacao>>() {
            @Override
            public void onSucesso(List<Avaliacao> lista) {
                Avaliacao desta = null;
                for (Avaliacao a : lista) {
                    if (a.getIdBooking() == bookingId) {
                        desta = a;
                    }
                }
                mostrarAvaliacao(desta, !manterEscrito);
                manterEscrito = false;
                binding.seccaoAvaliacao.setVisibility(View.VISIBLE);
            }

            @Override
            public void onErro(ApiErro erro) {
                binding.formAvaliacao.setVisibility(View.GONE);
                binding.tvAvisoAvaliacao.setText("Não foi possível carregar a avaliação. " + erro.mensagem);
                binding.tvAvisoAvaliacao.setVisibility(View.VISIBLE);
                binding.seccaoAvaliacao.setVisibility(View.VISIBLE);
            }
        });
    }

    /** a == null: formulário para avaliar pela primeira vez. */
    private void mostrarAvaliacao(Avaliacao a, boolean preencher) {
        avaliacao = a;
        boolean feita = a != null;
        boolean ocultada = feita && !a.isVisivel();

        binding.tvTituloAvaliacao.setText(feita ? "A sua avaliação" : "Avaliar a estadia");
        binding.bGuardarAvaliacao.setText(feita ? "Guardar alterações" : "Enviar avaliação");
        binding.bApagarAvaliacao.setVisibility(feita && !ocultada ? View.VISIBLE : View.GONE);
        binding.tvAvisoAvaliacao.setText("O hotel ocultou esta avaliação do site.");
        binding.tvAvisoAvaliacao.setVisibility(ocultada ? View.VISIBLE : View.GONE);

        if (preencher) {
            binding.estrelas.setRating(feita ? a.getClassificacao() : 0);
            binding.etComentario.setText(feita ? a.getComentario() : null);
        }
    }

    private void guardarAvaliacao() {
        int estrelas = Math.round(binding.estrelas.getRating());
        if (estrelas == 0) {
            Toast.makeText(this, "Escolha entre 1 e 5 estrelas.", Toast.LENGTH_SHORT).show();
            return;
        }
        String comentario = String.valueOf(binding.etComentario.getText()).trim();

        ocuparAvaliacao(true);
        ApiClient.Callback<Avaliacao> callback = new ApiClient.Callback<Avaliacao>() {
            @Override
            public void onSucesso(Avaliacao guardada) {
                ocuparAvaliacao(false);
                Toast.makeText(MostrarReservaActivity.this,
                        avaliacao == null ? "Obrigado pela sua avaliação!" : "Avaliação atualizada.",
                        Toast.LENGTH_SHORT).show();
                mostrarAvaliacao(guardada, true);
            }

            @Override
            public void onErro(ApiErro erro) {
                erroAvaliacao(erro);
            }
        };
        if (avaliacao == null) {
            apiClient.criarAvaliacao(bookingId, estrelas, comentario, callback);
        } else {
            apiClient.atualizarAvaliacao(avaliacao.getId(), estrelas, comentario, callback);
        }
    }

    private void confirmarApagarAvaliacao() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Apagar avaliação?")
                .setMessage("Deixa de aparecer no site. Pode voltar a avaliar esta estadia mais tarde.")
                .setNegativeButton("Não", null)
                .setPositiveButton("Sim, apagar", (dialogo, qual) -> apagarAvaliacao())
                .show();
    }

    private void apagarAvaliacao() {
        ocuparAvaliacao(true);
        apiClient.apagarAvaliacao(avaliacao.getId(), new ApiClient.Callback<Void>() {
            @Override
            public void onSucesso(Void nada) {
                ocuparAvaliacao(false);
                Toast.makeText(MostrarReservaActivity.this, "Avaliação apagada.", Toast.LENGTH_SHORT).show();
                mostrarAvaliacao(null, true);
            }

            @Override
            public void onErro(ApiErro erro) {
                erroAvaliacao(erro);
            }
        });
    }

    private void erroAvaliacao(ApiErro erro) {
        ocuparAvaliacao(false);
        Toast.makeText(this, erro.mensagem, Toast.LENGTH_LONG).show();
    }

    /** Durante um pedido os botões ficam desligados, para não o enviar duas vezes. */
    private void ocuparAvaliacao(boolean ocupado) {
        binding.bGuardarAvaliacao.setEnabled(!ocupado);
        binding.bApagarAvaliacao.setEnabled(!ocupado);
    }

    private void confirmarCancelamento() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancelar reserva?")
                .setMessage("O hotel deixa de contar com esta estadia. Não dá para voltar atrás.")
                .setNegativeButton("Não", null)
                .setPositiveButton("Sim, cancelar", (dialogo, qual) -> cancelar())
                .show();
    }

    private void cancelar() {
        binding.bCancelarReserva.setEnabled(false);
        apiClient.cancelarReserva(bookingId, new ApiClient.Callback<Booking>() {
            @Override
            public void onSucesso(Booking reserva) {
                Toast.makeText(MostrarReservaActivity.this, "Reserva cancelada.", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onErro(ApiErro erro) {
                binding.bCancelarReserva.setEnabled(true);
                Toast.makeText(MostrarReservaActivity.this, erro.mensagem, Toast.LENGTH_LONG).show();
            }
        });
    }
}
