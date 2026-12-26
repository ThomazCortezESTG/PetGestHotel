package com.example.petgesthotel;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.petgesthotel.adaptadores.ServicosRecyclerAdaptador;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.ActivityReservaFormBinding;
import com.example.petgesthotel.modelo.Animal;
import com.example.petgesthotel.modelo.Booking;
import com.example.petgesthotel.modelo.BookingAnimal;
import com.example.petgesthotel.modelo.Quarto;
import com.example.petgesthotel.modelo.ServicoExtra;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Nova reserva, ou edição de uma que o hotel ainda não aceitou (com EXTRA_BOOKING_ID).
 *
 * O formulário trata de um animal. Se a reserva tiver mais (feitas no site), os outros ficam
 * guardados em outrosAnimais e vão no pedido tal como estavam, para não saírem da reserva.
 */
public class ReservaFormActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRADA = "entrada";
    public static final String EXTRA_SAIDA = "saida";
    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private int bookingIdEdicao = -1;
    /** Edição: o animal que está no formulário, como veio da API. */
    private BookingAnimal linhaInicial = null;
    /** Edição: os outros animais da reserva, que se mantêm como estão. */
    private final List<BookingAnimal> outrosAnimais = new ArrayList<>();
    private boolean datasMudaram = false;

    private ServicosRecyclerAdaptador servicosAdapter;
    private ActivityReservaFormBinding binding;
    private ApiClient apiClient;

    private List<Animal> listaAnimais = new ArrayList<>();
    private Animal animalSelecionado = null;

    private List<Quarto> listaQuartos = new ArrayList<>();
    private Quarto quartoSelecionado = null;
    private String dataInicioApi = null;
    private String dataFimApi = null;
    private Calendar calendarioInicio = null;
    private Calendar calendarioFim = null;
    private List<ServicoExtra> listaServicos = new ArrayList<>();

    private float total_preco = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityReservaFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 1. Inicializar o ApiClient
        apiClient = ApiClient.getInstance(this);

        // 2. Instanciar o adaptador ANTES de o passar ao RecyclerView
        servicosAdapter = new ServicosRecyclerAdaptador();
        binding.rvServicos.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvServicos.setAdapter(servicosAdapter);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        servicosAdapter.setOnSelecaoMudou(this::atualizarPrecoTotal);

        // Verificar se é para criar ou editar uma reserva pendente
        bookingIdEdicao = getIntent().getIntExtra(EXTRA_BOOKING_ID, -1);
        if (bookingIdEdicao != -1) {
            binding.bCancelarReserva.setVisibility(android.view.View.VISIBLE);
            binding.bCancelarReserva.setOnClickListener(v -> confirmarCancelamento());
            binding.toolbar.setTitle("Editar reserva");
            binding.bGuardar.setText("Guardar alterações");

        } else {
            binding.toolbar.setTitle("Nova reserva");
        }

        binding.etInicio.setOnClickListener(v -> abrirDatePickerInicio());
        binding.tilInicio.setEndIconOnClickListener(v -> abrirDatePickerInicio());

        binding.etFim.setOnClickListener(v -> abrirDatePickerFim());
        binding.tilFim.setEndIconOnClickListener(v -> abrirDatePickerFim());

        binding.bGuardar.setOnClickListener(v -> validarEGuardar());

        binding.acSeuAnimal.setOnItemClickListener((parent, view, position, id) -> {
            animalSelecionado = listaAnimais.get(position);
            binding.tilSeuAnimal.setError(null);
        });
        if (savedInstanceState == null) {
            preencherDatas(getIntent().getStringExtra(EXTRA_ENTRADA), getIntent().getStringExtra(EXTRA_SAIDA));
        }
        binding.acQuarto.setOnItemClickListener((parent, view, position, id) -> {
            quartoSelecionado = listaQuartos.get(position);
            binding.tilQuarto.setError(null);
            atualizarPrecoTotal();
        });

        // 3. Carregar dados da API (ao editar, primeiro a reserva: diz o que fica escolhido)
        if (bookingIdEdicao != -1) {
            carregarReserva();
        } else {
            carregarListas();
        }

        atualizarPrecoTotal();
    }

    private void carregarListas() {
        carregarServicos();
        carregarMeusAnimais();
        carregarQuartos();
    }

    /** Pede a reserva à API em vez de confiar na lista, que pode já estar desatualizada. */
    private void carregarReserva() {
        binding.bGuardar.setEnabled(false);
        apiClient.obterReserva(bookingIdEdicao, new ApiClient.Callback<Booking>() {
            @Override
            public void onSucesso(Booking reserva) {
                List<BookingAnimal> linhas = reserva.getLinhas();
                if (!linhas.isEmpty()) {
                    linhaInicial = linhas.get(0);
                    outrosAnimais.clear();
                    outrosAnimais.addAll(linhas.subList(1, linhas.size()));
                    // já aqui: se a lista de serviços falhar, guardar não perde os que estavam escolhidos
                    servicosAdapter.setServicosSelecionados(linhaInicial.getServicos());
                }
                preencherDatas(reserva.getDataInicio(), reserva.getDataFim());
                mostrarOutrosAnimais();
                binding.bGuardar.setEnabled(true);
                carregarListas();
            }

            @Override
            public void onErro(ApiErro erro) {
                Toast.makeText(ReservaFormActivity.this, erro.mensagem, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void mostrarOutrosAnimais() {
        if (outrosAnimais.isEmpty()) {
            return;
        }
        List<String> nomes = new ArrayList<>();
        for (BookingAnimal a : outrosAnimais) {
            nomes.add(a.getNome() == null ? "outro animal" : a.getNome());
        }
        binding.tvOutros.setText("Esta reserva também inclui: " + String.join(", ", nomes)
                + ". O quarto e os serviços mantêm-se; para os mudar, use o site.");
        binding.tvOutros.setVisibility(android.view.View.VISIBLE);
    }

    /** Põe no formulário as datas que vieram da apresentação (ver EXTRA_ENTRADA) ou da reserva a editar. */
    private void preencherDatas(String entrada, String saida) {
        if (entrada == null || saida == null) {
            return;
        }
        try {
            SimpleDateFormat api = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            SimpleDateFormat ecra = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Calendar inicio = Calendar.getInstance();
            inicio.setTime(api.parse(entrada));
            Calendar fim = Calendar.getInstance();
            fim.setTime(api.parse(saida));

            calendarioInicio = inicio;
            calendarioFim = fim;
            dataInicioApi = entrada;
            dataFimApi = saida;
            binding.etInicio.setText(ecra.format(inicio.getTime()));
            binding.etFim.setText(ecra.format(fim.getTime()));
        } catch (ParseException e) {
            // datas estragadas: o formulário abre vazio, como sempre
        }
    }

    private void carregarServicos() {
        apiClient.listarServicosExtras(new ApiClient.Callback<List<ServicoExtra>>() {
            @Override
            public void onSucesso(List<ServicoExtra> servicos) {
                listaServicos = servicos;
                servicosAdapter.setServicos(servicos);
                atualizarPrecoTotal();
            }

            @Override
            public void onErro(ApiErro erro) {
                Toast.makeText(ReservaFormActivity.this, erro.mensagem, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void carregarQuartos() {
        apiClient.listarQuartos(new ApiClient.Callback<List<Quarto>>() {
            @Override
            public void onSucesso(List<Quarto> quartos) {
                listaQuartos = quartos != null ? quartos : new ArrayList<>();

                ArrayAdapter<Quarto> adapter = new ArrayAdapter<>(
                        ReservaFormActivity.this,
                        android.R.layout.simple_dropdown_item_1line,
                        listaQuartos
                );
                binding.acQuarto.setAdapter(adapter);

                if (linhaInicial != null) {
                    for (Quarto q : listaQuartos) {
                        if (q.getId() == linhaInicial.getIdQuarto()) {
                            quartoSelecionado = q;
                            binding.acQuarto.setText(q.toString(), false);
                            break;
                        }
                    }
                    atualizarPrecoTotal();
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                Toast.makeText(ReservaFormActivity.this, erro.mensagem, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void carregarMeusAnimais() {
        apiClient.listarAnimais(new ApiClient.Callback<List<Animal>>() {
            @Override
            public void onSucesso(List<Animal> animais) {
                listaAnimais = new ArrayList<>(animais);
                // os outros animais da reserva já lá estão: não se podem escolher outra vez
                for (BookingAnimal outro : outrosAnimais) {
                    listaAnimais.removeIf(a -> a.getId() == outro.getIdAnimal());
                }

                List<String> nomes = new ArrayList<>();
                for (Animal a : listaAnimais) {
                    nomes.add(a.getNome());
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<>(
                        ReservaFormActivity.this,
                        android.R.layout.simple_dropdown_item_1line,
                        nomes
                );
                binding.acSeuAnimal.setAdapter(adapter);

                if (linhaInicial != null) {
                    for (Animal a : listaAnimais) {
                        if (a.getId() == linhaInicial.getIdAnimal()) {
                            animalSelecionado = a;
                            binding.acSeuAnimal.setText(a.getNome(), false);
                            break;
                        }
                    }
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                Toast.makeText(ReservaFormActivity.this, erro.mensagem, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void abrirDatePickerInicio() {
        Calendar hoje = getHojeZerado();
        Calendar base = calendarioInicio != null ? calendarioInicio : hoje;

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, ano, mes, dia) -> {
                    calendarioInicio = Calendar.getInstance();
                    calendarioInicio.set(ano, mes, dia, 0, 0, 0);
                    calendarioInicio.set(Calendar.MILLISECOND, 0);

                    dataInicioApi = String.format(Locale.US, "%04d-%02d-%02d", ano, mes + 1, dia);
                    String dataEcra = String.format(Locale.getDefault(), "%02d/%02d/%04d", dia, mes + 1, ano);
                    binding.etInicio.setText(dataEcra);
                    binding.tilInicio.setError(null);
                    datasMudaram = true;
                    // a saída tem de ser depois da entrada: se deixou de ser, escolhe-se outra vez
                    if (dataFimApi != null && dataFimApi.compareTo(dataInicioApi) <= 0) {
                        calendarioFim = null;
                        dataFimApi = null;
                        binding.etFim.setText("");
                    }
                    atualizarPrecoTotal();
                },
                base.get(Calendar.YEAR),
                base.get(Calendar.MONTH),
                base.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(hoje.getTimeInMillis());

        dialog.show();
    }

    private void abrirDatePickerFim() {
        Calendar hoje = getHojeZerado();
        Calendar base = calendarioFim != null ? calendarioFim
                : (calendarioInicio != null ? calendarioInicio : hoje);

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, ano, mes, dia) -> {
                    calendarioFim = Calendar.getInstance();
                    calendarioFim.set(ano, mes, dia, 0, 0, 0);
                    calendarioFim.set(Calendar.MILLISECOND, 0);

                    dataFimApi = String.format(Locale.US, "%04d-%02d-%02d", ano, mes + 1, dia);
                    String dataEcra = String.format(Locale.getDefault(), "%02d/%02d/%04d", dia, mes + 1, ano);
                    binding.etFim.setText(dataEcra);
                    binding.tilFim.setError(null);
                    datasMudaram = true;
                    atualizarPrecoTotal();
                },
                base.get(Calendar.YEAR),
                base.get(Calendar.MONTH),
                base.get(Calendar.DAY_OF_MONTH)
        );

        // no mínimo uma noite: a API não aceita a saída no dia da entrada
        Calendar minimo = (Calendar) (calendarioInicio != null ? calendarioInicio : hoje).clone();
        minimo.add(Calendar.DAY_OF_MONTH, 1);
        dialog.getDatePicker().setMinDate(minimo.getTimeInMillis());

        dialog.show();
    }

    private void atualizarPrecoTotal() {
        float precoServicos = servicosAdapter.getTotalServicosSelecionados();
        float precoQuarto = 0f;

        if (quartoSelecionado != null) {
            long noites = calcularNoites(dataInicioApi, dataFimApi);
            precoQuarto = quartoSelecionado.getPreco() * noites;
        }

        total_preco = precoQuarto + precoServicos + precoOutrosAnimais();
        binding.tvPrecoTotal.setText(String.format(
                Locale.forLanguageTag("pt-PT"),
                "%.2f €",
                total_preco
        ));
    }

    /** Os outros animais da reserva também contam para o total. */
    private float precoOutrosAnimais() {
        float total = 0f;
        for (BookingAnimal a : outrosAnimais) {
            long noites = a.getDataInicio() != null
                    ? calcularNoites(a.getDataInicio(), a.getDataFim())
                    : calcularNoites(dataInicioApi, dataFimApi);
            for (Quarto q : listaQuartos) {
                if (q.getId() == a.getIdQuarto()) {
                    total += q.getPreco() * noites;
                }
            }
            for (ServicoExtra s : listaServicos) {
                if (a.getServicos().contains(s.getId())) {
                    total += s.getPreco();
                }
            }
        }
        return total;
    }

    private long calcularNoites(String inicio, String fim) {
        if (inicio == null || fim == null) return 0;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date d1 = sdf.parse(inicio);
            Date d2 = sdf.parse(fim);
            if (d1 == null || d2 == null) return 0;
            long diffMs = d2.getTime() - d1.getTime();
            // arredondado: na mudança da hora um dos dias só tem 23 horas
            long dias = Math.round(diffMs / 86_400_000.0);
            return Math.max(1, dias);
        } catch (ParseException e) {
            return 0;
        }
    }

    private Calendar getHojeZerado() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private void confirmarCancelamento() {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Cancelar reserva?")
                .setMessage("O pedido deixa de ficar à espera do hotel. Não dá para voltar atrás.")
                .setNegativeButton("Não", null)
                .setPositiveButton("Sim, cancelar", (dialog, which) -> cancelarReserva())
                .show();
    }

    private void cancelarReserva() {
        binding.bGuardar.setEnabled(false);
        binding.bCancelarReserva.setEnabled(false);

        apiClient.cancelarReserva(bookingIdEdicao, new ApiClient.Callback<Booking>() {
            @Override
            public void onSucesso(Booking reserva) {
                Toast.makeText(ReservaFormActivity.this, "Reserva cancelada.", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onErro(ApiErro erro) {
                binding.bGuardar.setEnabled(true);
                binding.bCancelarReserva.setEnabled(true);
                Toast.makeText(ReservaFormActivity.this, erro.mensagem, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void validarEGuardar() {
        if (animalSelecionado == null) {
            binding.tilSeuAnimal.setError("Selecione um animal");
            return;
        }
        if (quartoSelecionado == null) {
            binding.tilQuarto.setError("Selecione um quarto");
            return;
        }
        if (dataInicioApi == null) {
            binding.tilInicio.setError("Obrigatório");
            return;
        }
        if (dataFimApi == null) {
            binding.tilFim.setError("Obrigatório");
            return;
        }

        BookingAnimal escolhido = new BookingAnimal(animalSelecionado.getId(), quartoSelecionado.getId(),
                servicosAdapter.getServicosSelecionados());
        // se o animal tinha datas só dele, mantêm-se enquanto as da reserva não mudarem
        if (linhaInicial != null && !datasMudaram && linhaInicial.getIdAnimal() == animalSelecionado.getId()) {
            escolhido.setDatas(linhaInicial.getDataInicio(), linhaInicial.getDataFim());
        }
        List<BookingAnimal> animais = new ArrayList<>();
        animais.add(escolhido);
        animais.addAll(outrosAnimais);

        binding.bGuardar.setEnabled(false);

        ApiClient.Callback<Booking> callback = new ApiClient.Callback<Booking>() {
            @Override
            public void onSucesso(Booking reserva) {
                String msg = bookingIdEdicao != -1
                        ? "Reserva atualizada com sucesso!"
                        : "Reserva criada com sucesso!";
                Toast.makeText(ReservaFormActivity.this, msg, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }

            @Override
            public void onErro(ApiErro erro) {
                binding.bGuardar.setEnabled(true);
                Toast.makeText(ReservaFormActivity.this, erro.mensagem, Toast.LENGTH_LONG).show();
            }
        };

        if (bookingIdEdicao != -1) {
            apiClient.atualizarReserva(bookingIdEdicao, dataInicioApi, dataFimApi, animais, callback);
        } else {
            apiClient.criarReserva(dataInicioApi, dataFimApi, animais, callback);
        }
    }
}
