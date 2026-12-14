package com.example.petgesthotel;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private EditText etDataEntrada;
    private EditText etDataSaida;
    private Spinner spinnerAnimal;

    private final Calendar calEntrada = Calendar.getInstance();
    private final Calendar calSaida = Calendar.getInstance();
    private boolean entradaSelecionada = false;

    //Define o formato da data de acordo com a regiao
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    public HomeFragment() {
        // Construtor público vazio obrigatório
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Referências aos componentes do layout
        Button btnEntrar = view.findViewById(R.id.btnEntrar);
        Button btnCriarConta = view.findViewById(R.id.btnCriarConta);
        Button btnCtaCriarConta = view.findViewById(R.id.btnCtaCriarConta);
        Button btnCtaJaTenhoConta = view.findViewById(R.id.btnCtaJaTenhoConta);
        Button btnVerDisponibilidade = view.findViewById(R.id.btnVerDisponibilidade);

        etDataEntrada = view.findViewById(R.id.etDataEntrada);
        etDataSaida = view.findViewById(R.id.etDataSaida);
        spinnerAnimal = view.findViewById(R.id.spinnerAnimal);

        configurarSpinnerAnimal();
        configurarSeletoresData();

        // Navegação para Login
        View.OnClickListener abrirLogin = v -> {
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            startActivity(intent);
        };
        btnEntrar.setOnClickListener(abrirLogin);
        btnCtaJaTenhoConta.setOnClickListener(abrirLogin);

        // Navegação para Criar Conta
        View.OnClickListener abrirRegisto = v -> {
            Intent intent = new Intent(requireContext(), CreateAccountActivity.class);
            startActivity(intent);
        };
        btnCriarConta.setOnClickListener(abrirRegisto);
        btnCtaCriarConta.setOnClickListener(abrirRegisto);

        // Botão "Ver disponibilidade"
        btnVerDisponibilidade.setOnClickListener(v -> verificarDisponibilidade());
    }

    private void configurarSpinnerAnimal() {
        String[] tiposAnimal = {"Cão", "Gato"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                tiposAnimal
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAnimal.setAdapter(adapter);
    }

    private void configurarSeletoresData() {
        etDataEntrada.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(
                    requireContext(),
                    (datePicker, year, month, dayOfMonth) -> {
                        calEntrada.set(year, month, dayOfMonth, 0, 0, 0);
                        entradaSelecionada = true;
                        etDataEntrada.setText(dateFormat.format(calEntrada.getTime()));

                        // Se a data de saída já estava preenchida e for anterior à nova entrada, limpa-a
                        if (!TextUtils.isEmpty(etDataSaida.getText()) && !calSaida.after(calEntrada)) {
                            etDataSaida.setText("");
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

        etDataSaida.setOnClickListener(v -> {
            Calendar base = entradaSelecionada ? (Calendar) calEntrada.clone() : Calendar.getInstance();
            base.add(Calendar.DAY_OF_MONTH, 1);

            DatePickerDialog dialog = new DatePickerDialog(
                    requireContext(),
                    (datePicker, year, month, dayOfMonth) -> {
                        calSaida.set(year, month, dayOfMonth, 0, 0, 0);
                        etDataSaida.setText(dateFormat.format(calSaida.getTime()));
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
        String dataEntrada = etDataEntrada.getText().toString().trim();
        String dataSaida = etDataSaida.getText().toString().trim();
        String animal = spinnerAnimal.getSelectedItem().toString();

        if (TextUtils.isEmpty(dataEntrada)) {
            Toast.makeText(requireContext(), "Selecione a data de entrada.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(dataSaida)) {
            Toast.makeText(requireContext(), "Selecione a data de saída.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Encaminha para o Login (ou ecrã de reserva) levando as datas e o animal selecionados
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.putExtra("data_entrada", dataEntrada);
        intent.putExtra("data_saida", dataSaida);
        intent.putExtra("tipo_animal", animal);
        startActivity(intent);
    }
}