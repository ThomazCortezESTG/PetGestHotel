package com.example.petgesthotel;

import android.os.Bundle;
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
import com.example.petgesthotel.databinding.ActivityMostrarReservaBinding;
import com.example.petgesthotel.modelo.Booking;
import com.example.petgesthotel.modelo.Quarto;
import com.example.petgesthotel.modelo.ServicoExtra;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MostrarReservaActivity extends AppCompatActivity {

    public static final String EXTRA_BOOKING_ID = "extra_booking_id";

    private int bookingId = -1;
    private int animalId = -1;
    private int quartoId = -1;
    private String dataInicioApi = null;
    private String dataFimApi = null;
    private ArrayList<Integer> servicosIds = new ArrayList<>();

    private ServicosRecyclerAdaptador servicosAdapter;
    private ActivityMostrarReservaBinding binding;
    private ApiClient apiClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMostrarReservaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        apiClient = ApiClient.getInstance(this);

        servicosAdapter = new ServicosRecyclerAdaptador();
        binding.rvServicos.setLayoutManager(new GridLayoutManager(this, 2));
        binding.rvServicos.setAdapter(servicosAdapter);

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        bookingId = getIntent().getIntExtra(EXTRA_BOOKING_ID, -1);
        if (bookingId == -1) {
            Toast.makeText(this, "Reserva inválida.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        carregarReserva();
    }

    private void carregarReserva() {
        apiClient.obterReserva(bookingId, new ApiClient.Callback<Booking>() {
            @Override
            public void onSucesso(Booking b) {
                animalId = b.getAnimalId();
                quartoId = b.getQuartoId();
                dataInicioApi = b.getDataInicio();
                dataFimApi = b.getDataFim();

                servicosIds.clear();
                if (b.getServicosIds() != null) {
                    servicosIds.addAll(b.getServicosIds());
                }

                // Toolbar
                binding.toolbar.setTitle("Reserva #" + b.getId());

                // Animal
                String nomes = b.getNomes();
                binding.tvAnimal.setText(nomes.isEmpty() ? "-" : nomes);

                // Datas
                String inicio = dataInicioApi != null ? formatarDataEcra(dataInicioApi) : "-";
                String fim = dataFimApi != null ? formatarDataEcra(dataFimApi) : "-";
                binding.tvDatas.setText(inicio + " → " + fim);

                // Preço
                binding.tvPrecoTotal.setText(String.format(
                        Locale.forLanguageTag("pt-PT"),
                        "Total: %.2f €",
                        b.getPreco()
                ));

                // Quarto e serviços extra
                carregarNomeQuarto();
                carregarServicos();
            }

            @Override
            public void onErro(ApiErro erro) {
                Toast.makeText(MostrarReservaActivity.this, erro.mensagem, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void carregarNomeQuarto() {
        if (quartoId == -1) {
            binding.tvTier.setText("-");
            return;
        }
        apiClient.listarQuartos(new ApiClient.Callback<List<Quarto>>() {
            @Override
            public void onSucesso(List<Quarto> quartos) {
                String nome = "-";
                for (Quarto q : quartos) {
                    if (q.getId() == quartoId) {
                        nome = q.toString();
                        break;
                    }
                }
                binding.tvTier.setText(nome);
            }

            @Override
            public void onErro(ApiErro erro) {
                binding.tvTier.setText("-");
            }
        });
    }

    private void carregarServicos() {
        apiClient.listarServicosExtras(new ApiClient.Callback<List<ServicoExtra>>() {
            @Override
            public void onSucesso(List<ServicoExtra> servicos) {
                servicosAdapter.setServicos(servicos);
                if (!servicosIds.isEmpty()) {
                    servicosAdapter.setServicosSelecionados(servicosIds);
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                Toast.makeText(MostrarReservaActivity.this, erro.mensagem, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String formatarDataEcra(String dataApi) {
        try {
            String[] p = dataApi.split("-");
            return p[2] + "/" + p[1] + "/" + p[0];
        } catch (Exception e) {
            return dataApi;
        }
    }
}