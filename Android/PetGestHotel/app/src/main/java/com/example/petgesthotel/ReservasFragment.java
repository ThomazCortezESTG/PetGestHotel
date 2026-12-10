package com.example.petgesthotel;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.petgesthotel.databinding.FragmentReservasBinding;

/**
 * Aba "Reservas": cabeçalho, abas Ativas/Passadas e, por baixo (conteudo2), o fragment da aba escolhida.
 */
public class ReservasFragment extends Fragment {

    private FragmentReservasBinding binding;

    public ReservasFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentReservasBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.abas.addOnButtonCheckedListener((grupo, id, marcado) -> {
            if (marcado) {
                mostrarAba(id);
            }
        });

        // Na primeira vez abre "Ativas"; ao rodar o ecrã o FragmentManager já repõe a aba que estava aberta
        if (savedInstanceState == null) {
            mostrarAba(binding.abas.getCheckedButtonId());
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
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
