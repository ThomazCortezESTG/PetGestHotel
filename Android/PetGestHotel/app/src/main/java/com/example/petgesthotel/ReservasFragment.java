package com.example.petgesthotel;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.petgesthotel.databinding.FragmentReservasBinding;
import com.google.android.material.snackbar.Snackbar;

/**
 * Aba "Reservas": cabeçalho, abas Ativas/Passadas e, por baixo (conteudo2), o fragment da aba escolhida.
 */
public class ReservasFragment extends Fragment {

    /** Pedido de outro ecrã (o Início) para abrir já na aba "Passadas". */
    static final String PEDIDO_PASSADAS = "reservas_passadas";

    public static final String RESULT_ATIVAS = "resultado_reservas_ativas";
    public static final String KEY_NUMERO = "numero";
    private FragmentReservasBinding binding;
    private int numeroAtivas = 0;

    public ReservasFragment() {
        // Required empty public constructor
    }

    private final ActivityResultLauncher<Intent> abrirNovaReserva =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == Activity.RESULT_OK && binding != null) {
                    Intent dados = resultado.getData();
                    String mensagem = dados == null ? null : dados.getStringExtra("mensagem");
                    if (mensagem != null) {
                        Snackbar.make(binding.getRoot(), mensagem, Snackbar.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentReservasBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (savedInstanceState != null) {
            numeroAtivas = savedInstanceState.getInt(KEY_NUMERO, 0);
        }
        atualizarNumeroAtivas(numeroAtivas);

        getChildFragmentManager().setFragmentResultListener(
                RESULT_ATIVAS, getViewLifecycleOwner(),
                (chave, bundle) -> atualizarNumeroAtivas(bundle.getInt(KEY_NUMERO, 0)));

        binding.bAdicionar.setOnClickListener(v ->
                abrirNovaReserva.launch(new Intent(requireContext(), ReservaFormActivity.class)));

        binding.abas.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) {
                mostrarAba(id);
            }
        });

        // O Início pediu o histórico ("Ver tudo")
        getParentFragmentManager().setFragmentResultListener(
                PEDIDO_PASSADAS, getViewLifecycleOwner(),
                (chave, bundle) -> binding.abas.check(R.id.bAbaPassadas));

        // Na primeira vez abre "Ativas"; ao rodar o ecrã o FragmentManager já repõe a aba que estava aberta
        if (savedInstanceState == null) {
            mostrarAba(binding.abas.getCheckedButtonId());
        }
    }

    /** Atualiza o texto "N reservas ativas" por baixo do título. */
    public void atualizarNumeroAtivas(int numero) {
        numeroAtivas = numero;
        if (binding != null) {
            binding.tvSubtitulo.setText(getString(R.string.n_mero_de_reservas_ativas, numero));
        }
    }

    private void mostrarAba(int idBotao) {
        Fragment aba = idBotao == R.id.bAbaPassadas
                ? new ReservasPassadaFragment()
                : new ReservasAtivasFragment();

        getChildFragmentManager()
                .beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.conteudo2, aba)
                .commit();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_NUMERO, numeroAtivas);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}