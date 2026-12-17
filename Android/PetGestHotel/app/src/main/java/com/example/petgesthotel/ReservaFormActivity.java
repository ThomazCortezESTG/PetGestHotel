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

import com.example.petgesthotel.adaptadores.AnimalRecyclerAdaptador;
import com.example.petgesthotel.adaptadores.ServicosRecyclerAdaptador;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.ActivityReservaFormBinding;
import com.example.petgesthotel.modelo.Animal;
import com.example.petgesthotel.modelo.ServicoExtra;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ReservaFormActivity extends AppCompatActivity {

    /** Datas já escolhidas noutro ecrã ("aaaa-mm-dd", opcionais): o formulário abre com elas. */
    public static final String EXTRA_ENTRADA = "entrada";
    public static final String EXTRA_SAIDA = "saida";

    private ServicosRecyclerAdaptador servicosAdapter;
    private AnimalRecyclerAdaptador animaisAdapter;
    private ActivityReservaFormBinding binding;
    private ApiClient apiClient;

    private List<Animal> listaAnimais = new ArrayList<>();
    private Animal animalSelecionado = null;
    private String dataInicioApi = null;
    private String dataFimApi = null;
    private Calendar calendarioInicio = null;
    private Calendar calendarioFim = null;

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

        // 1. Inicializar o ApiClient (usa new ApiClient(this) se não for Singleton)
        apiClient = ApiClient.getInstance(this);

        // 2. Instanciar o adaptador ANTES de o passar ao RecyclerView
        servicosAdapter = new ServicosRecyclerAdaptador();
        binding.rvServicos.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvServicos.setAdapter(servicosAdapter);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setTitle("Nova reserva");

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

        // 3. Carregar os serviços da API
        carregarServicos();
        carregarMeusAnimais();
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

    private Calendar getHojeZerado() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    private void validarEGuardar() {
        if (animalSelecionado == null) {
            binding.tilSeuAnimal.setError("Selecione um animal");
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

        Toast.makeText(
                this,
                "Animal ID: " + animalSelecionado.getId()
                        + " | " + dataInicioApi + " até " + dataFimApi
                        + " | Serviços: " + servicosSelecionados,
                Toast.LENGTH_SHORT
        ).show();
    }
}