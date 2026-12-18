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
import com.example.petgesthotel.modelo.Quarto;
import com.example.petgesthotel.modelo.ServicoExtra;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class ReservaFormActivity extends AppCompatActivity {

    public static final String EXTRA_ENTRADA = "entrada";
    public static final String EXTRA_SAIDA = "saida";
    public static final String EXTRA_BOOKING_ID = "extra_booking_id";
    public static final String EXTRA_ANIMAL_ID = "extra_animal_id";
    public static final String EXTRA_QUARTO_ID = "extra_quarto_id";
    public static final String EXTRA_DATA_INICIO = "extra_data_inicio";
    public static final String EXTRA_DATA_FIM = "extra_data_fim";
    public static final String EXTRA_SERVICOS_IDS = "extra_servicos_ids";

    private int bookingIdEdicao = -1;
    private int animalIdInicial = -1;
    private int quartoIdInicial = -1;
    private List<Integer> servicosIdsIniciais = new ArrayList<>();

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

            animalIdInicial = getIntent().getIntExtra(EXTRA_ANIMAL_ID, -1);
            quartoIdInicial = getIntent().getIntExtra(EXTRA_QUARTO_ID, -1);

            ArrayList<Integer> sIds = getIntent().getIntegerArrayListExtra(EXTRA_SERVICOS_IDS);
            if (sIds != null) {
                servicosIdsIniciais = sIds;
            }

            String inicio = getIntent().getStringExtra(EXTRA_DATA_INICIO);
            String fim = getIntent().getStringExtra(EXTRA_DATA_FIM);
            if (inicio != null) {
                dataInicioApi = inicio;
                calendarioInicio = parseDataApi(inicio);
                binding.etInicio.setText(formatarDataEcra(inicio));
            }
            if (fim != null) {
                dataFimApi = fim;
                calendarioFim = parseDataApi(fim);
                binding.etFim.setText(formatarDataEcra(fim));
            }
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

        // 3. Carregar dados da API
        carregarServicos();
        carregarMeusAnimais();
        carregarQuartos();

        atualizarPrecoTotal();
    }
    

    /** Põe no formulário as datas que vieram da apresentação (ver EXTRA_ENTRADA). */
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
                servicosAdapter.setServicos(servicos);
                if (!servicosIdsIniciais.isEmpty()) {
                    servicosAdapter.setServicosSelecionados(servicosIdsIniciais);
                }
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

                if (quartoIdInicial != -1) {
                    for (Quarto q : listaQuartos) {
                        if (q.getId() == quartoIdInicial) {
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
                listaAnimais = animais != null ? animais : new ArrayList<>();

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

                if (animalIdInicial != -1) {
                    for (Animal a : listaAnimais) {
                        if (a.getId() == animalIdInicial) {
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
                    atualizarPrecoTotal();
                },
                base.get(Calendar.YEAR),
                base.get(Calendar.MONTH),
                base.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(hoje.getTimeInMillis());

        if (calendarioFim != null) {
            Calendar maxFim = (Calendar) calendarioFim.clone();
            maxFim.set(Calendar.HOUR_OF_DAY, 23);
            maxFim.set(Calendar.MINUTE, 59);
            maxFim.set(Calendar.SECOND, 59);
            dialog.getDatePicker().setMaxDate(maxFim.getTimeInMillis());
        }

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
                    atualizarPrecoTotal();
                },
                base.get(Calendar.YEAR),
                base.get(Calendar.MONTH),
                base.get(Calendar.DAY_OF_MONTH)
        );

        long minData = calendarioInicio != null
                ? calendarioInicio.getTimeInMillis()
                : hoje.getTimeInMillis();
        dialog.getDatePicker().setMinDate(minData);

        dialog.show();
    }

    private void atualizarPrecoTotal() {
        float precoServicos = servicosAdapter.getTotalServicosSelecionados();
        float precoQuarto = 0f;

        if (quartoSelecionado != null) {
            long noites = calcularNoites(dataInicioApi, dataFimApi);
            precoQuarto = quartoSelecionado.getPreco() * noites;
        }

        total_preco = precoQuarto + precoServicos;
        binding.tvPrecoTotal.setText(String.format(
                Locale.forLanguageTag("pt-PT"),
                "Total estimado: %.2f €",
                total_preco
        ));
    }

    private long calcularNoites(String inicio, String fim) {
        if (inicio == null || fim == null) return 0;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date d1 = sdf.parse(inicio);
            Date d2 = sdf.parse(fim);
            if (d1 == null || d2 == null) return 0;
            long diffMs = d2.getTime() - d1.getTime();
            long dias = TimeUnit.MILLISECONDS.toDays(diffMs);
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

    private Calendar parseDataApi(String dataApi) {
        try {
            String[] p = dataApi.split("-");
            Calendar c = getHojeZerado();
            c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    private String formatarDataEcra(String dataApi) {
        try {
            String[] p = dataApi.split("-");
            return p[2] + "/" + p[1] + "/" + p[0];
        } catch (Exception e) {
            return dataApi;
        }
    }

    private void confirmarCancelamento() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Cancelar reserva")
                .setMessage("Tens a certeza que queres cancelar esta reserva?")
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

        List<Integer> servicosSelecionados = servicosAdapter.getServicosSelecionados();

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
            apiClient.atualizarReserva(
                    bookingIdEdicao,
                    animalSelecionado.getId(),
                    quartoSelecionado.getId(),
                    dataInicioApi,
                    dataFimApi,
                    servicosSelecionados,
                    callback
            );
        } else {
            apiClient.criarReserva(
                    animalSelecionado.getId(),
                    quartoSelecionado.getId(),
                    dataInicioApi,
                    dataFimApi,
                    servicosSelecionados,
                    callback
            );
        }
    }
}