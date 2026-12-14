package com.example.petgesthotel;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.databinding.ActivityReservaFormBinding;

import java.util.Calendar;
import java.util.Locale;

public class ReservaFormActivity extends AppCompatActivity {

    private ActivityReservaFormBinding binding;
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

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.setTitle("Nova reserva");

        binding.etInicio.setOnClickListener(v -> abrirDatePickerInicio());
        binding.tilInicio.setEndIconOnClickListener(v -> abrirDatePickerInicio());

        binding.etFim.setOnClickListener(v -> abrirDatePickerFim());
        binding.tilFim.setEndIconOnClickListener(v -> abrirDatePickerFim());

        binding.bGuardar.setOnClickListener(v -> validarEGuardar());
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

        // Limite mínimo: hoje
        dialog.getDatePicker().setMinDate(hoje.getTimeInMillis());

        // Limite máximo: data de check-out (se já tiver sido escolhida)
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
        if (dataInicioApi == null) {
            binding.tilInicio.setError("Obrigatório");
            return;
        }
        if (dataFimApi == null) {
            binding.tilFim.setError("Obrigatório");
            return;
        }
        Toast.makeText(this, "Reserva: " + dataInicioApi + " até " + dataFimApi, Toast.LENGTH_SHORT).show();
    }
}