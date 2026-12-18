package com.example.petgesthotel;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.api.Sessao;
import com.example.petgesthotel.databinding.ActivityLandingBinding;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Apresentação do hotel, como a página inicial do site para visitantes. É o primeiro ecrã da app
 * para quem não tem sessão; quem já entrou passa logo para a MainActivity.
 *
 * O cliente com sessão também a pode abrir, em "Conhecer o hotel" no Início (EXTRA_CONHECER):
 * aí tem o botão de voltar em vez de "Entrar" e "Criar conta", e reserva diretamente.
 */
public class LandingActivity extends AppCompatActivity {

    /** Posto pelo Início: mostra a apresentação mesmo havendo sessão. */
    public static final String EXTRA_CONHECER = "conhecer";

    private ActivityLandingBinding binding;

    private final Calendar calEntrada = Calendar.getInstance();
    private final Calendar calSaida = Calendar.getInstance();
    private boolean entradaSelecionada = false;

    //Define o formato da data de acordo com a regiao
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    /** Formato em que as datas passam para a reserva (o da API). */
    private final SimpleDateFormat formatoApi = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        boolean cliente = Sessao.temSessao(this);
        if (cliente && !getIntent().getBooleanExtra(EXTRA_CONHECER, false)) {
            // Já entrou antes (token guardado): vai direto para a app
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityLandingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        int fundoRodape = binding.rodape.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barras.left, barras.top, barras.right, 0);
            // em baixo afasta-se o conteúdo do rodapé, para o azul ir até ao fim do ecrã
            binding.rodape.setPadding(binding.rodape.getPaddingLeft(), binding.rodape.getPaddingTop(),
                    binding.rodape.getPaddingRight(), fundoRodape + barras.bottom);
            return insets;
        });

        configurarSeletoresData();
        binding.btnVerDisponibilidade.setOnClickListener(v -> verificarDisponibilidade());

        if (cliente) {
            prepararParaCliente();
        } else {
            prepararParaVisitante();
        }
    }

    private void prepararParaVisitante() {
        // Navegação para Login
        View.OnClickListener abrirLogin = v -> startActivity(new Intent(this, LoginActivity.class));
        binding.btnEntrar.setOnClickListener(abrirLogin);
        binding.btnCtaJaTenhoConta.setOnClickListener(abrirLogin);

        // Navegação para Criar Conta, com o login por baixo: é para lá que o registo
        // volta quando se toca em "Já tenho conta"
        View.OnClickListener abrirRegisto = v -> startActivities(new Intent[]{
                new Intent(this, LoginActivity.class),
                new Intent(this, CreateAccountActivity.class)
        });
        binding.btnCriarConta.setOnClickListener(abrirRegisto);
        binding.btnCtaCriarConta.setOnClickListener(abrirRegisto);
    }

    private void prepararParaCliente() {
        binding.btnVoltar.setVisibility(View.VISIBLE);
        binding.btnVoltar.setOnClickListener(v -> finish());
        binding.btnEntrar.setVisibility(View.GONE);
        binding.btnCriarConta.setVisibility(View.GONE);

        binding.tvCtaTexto.setText("Escolha as datas e o animal. O hotel confirma o pedido.");
        binding.btnCtaCriarConta.setText("Fazer reserva");
        binding.btnCtaCriarConta.setOnClickListener(v ->
                startActivity(new Intent(this, ReservaFormActivity.class)));
        // fica sozinho na linha: sem a folga que o separava do "Já tenho conta"
        binding.btnCtaJaTenhoConta.setVisibility(View.GONE);
        LinearLayout.LayoutParams linha = (LinearLayout.LayoutParams) binding.btnCtaCriarConta.getLayoutParams();
        linha.setMarginEnd(0);
        binding.btnCtaCriarConta.setLayoutParams(linha);
    }

    private void configurarSeletoresData() {
        binding.etDataEntrada.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    (datePicker, year, month, dayOfMonth) -> {
                        calEntrada.set(year, month, dayOfMonth, 0, 0, 0);
                        entradaSelecionada = true;
                        binding.etDataEntrada.setText(dateFormat.format(calEntrada.getTime()));

                        // Se a data de saída já estava preenchida e for anterior à nova entrada, limpa-a
                        if (!TextUtils.isEmpty(binding.etDataSaida.getText()) && !calSaida.after(calEntrada)) {
                            binding.etDataSaida.setText("");
                        }
                    },
                    calEntrada.get(Calendar.YEAR),
                    calEntrada.get(Calendar.MONTH),
                    calEntrada.get(Calendar.DAY_OF_MONTH)
            );
            // Impede escolher datas anteriores a hoje
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });

        binding.etDataSaida.setOnClickListener(v -> {
            Calendar base = entradaSelecionada ? (Calendar) calEntrada.clone() : Calendar.getInstance();
            base.add(Calendar.DAY_OF_MONTH, 1);

            DatePickerDialog dialog = new DatePickerDialog(
                    this,
                    (datePicker, year, month, dayOfMonth) -> {
                        calSaida.set(year, month, dayOfMonth, 0, 0, 0);
                        binding.etDataSaida.setText(dateFormat.format(calSaida.getTime()));
                    },
                    base.get(Calendar.YEAR),
                    base.get(Calendar.MONTH),
                    base.get(Calendar.DAY_OF_MONTH)
            );
            // A saída tem de ser pelo menos 1 dia depois da entrada (ou de hoje)
            dialog.getDatePicker().setMinDate(base.getTimeInMillis());
            dialog.show();
        });
    }

    private void verificarDisponibilidade() {
        if (TextUtils.isEmpty(binding.etDataEntrada.getText())) {
            Toast.makeText(this, "Selecione a data de entrada.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(binding.etDataSaida.getText())) {
            Toast.makeText(this, "Selecione a data de saída.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Com sessão vai logo para a reserva; sem sessão passa pelo login, que segue para
        // a reserva com estas datas depois de entrar
        Class<?> destino = Sessao.temSessao(this) ? ReservaFormActivity.class : LoginActivity.class;
        Intent intent = new Intent(this, destino);
        intent.putExtra(ReservaFormActivity.EXTRA_ENTRADA, formatoApi.format(calEntrada.getTime()));
        intent.putExtra(ReservaFormActivity.EXTRA_SAIDA, formatoApi.format(calSaida.getTime()));
        startActivity(intent);
    }
}
