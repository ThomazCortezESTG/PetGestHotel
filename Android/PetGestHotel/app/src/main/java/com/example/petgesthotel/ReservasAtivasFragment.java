package com.example.petgesthotel;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.petgesthotel.adaptadores.BookingRecyclerAdaptador;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.FragmentReservasAtivasBinding;
import com.example.petgesthotel.modelo.Booking;

import java.util.ArrayList;
import java.util.List;

public class ReservasAtivasFragment extends Fragment {

    private BookingRecyclerAdaptador adaptador;
    private FragmentReservasAtivasBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReservasAtivasBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adaptador = new BookingRecyclerAdaptador(this::abrir);
        binding.lista.setAdapter(adaptador);
        binding.bTentar.setOnClickListener(v -> carregar());

        carregar();
    }

    private void carregar() {
        binding.carregar.setVisibility(View.VISIBLE);
        binding.erro.setVisibility(View.GONE);

        ApiClient.getInstance(requireContext()).listarReservasAtivas(new ApiClient.Callback<List<Booking>>() {
            @Override
            public void onSucesso(List<Booking> ativas) {
                if (binding == null) return;

                binding.carregar.setVisibility(View.GONE);
                adaptador.setBookings(ativas);
                binding.lista.setVisibility(View.VISIBLE);
                binding.vazio.setVisibility(ativas.isEmpty() ? View.VISIBLE : View.GONE);

                Bundle resultado = new Bundle();
                resultado.putInt(ReservasFragment.KEY_NUMERO, ativas.size());
                getParentFragmentManager().setFragmentResult(ReservasFragment.RESULT_ATIVAS, resultado);
            }

            @Override
            public void onErro(ApiErro erro) {
                if (binding == null) return;
                binding.carregar.setVisibility(View.GONE);
                binding.lista.setVisibility(View.GONE);
                binding.vazio.setVisibility(View.GONE);
                binding.tvErro.setText(erro.mensagem);
                binding.erro.setVisibility(View.VISIBLE);
            }
        });
    }

    /** Abre o detalhe da reserva. */
    private void abrir(Booking booking) {
        if ("pendente".equalsIgnoreCase(booking.getStatus())) {
            Intent intent = new Intent(requireContext(), ReservaFormActivity.class);
            intent.putExtra(ReservaFormActivity.EXTRA_BOOKING_ID, booking.getId());
            intent.putExtra(ReservaFormActivity.EXTRA_ANIMAL_ID, booking.getAnimalId());
            intent.putExtra(ReservaFormActivity.EXTRA_QUARTO_ID, booking.getQuartoId());
            intent.putExtra(ReservaFormActivity.EXTRA_DATA_INICIO, booking.getDataInicio());
            intent.putExtra(ReservaFormActivity.EXTRA_DATA_FIM, booking.getDataFim());
            intent.putIntegerArrayListExtra(
                    ReservaFormActivity.EXTRA_SERVICOS_IDS,
                    new ArrayList<>(booking.getServicosIds())
            );
            startActivity(intent);
        } else {
            android.widget.Toast.makeText(
                    requireContext(),
                    "Apenas reservas pendentes podem ser editadas.",
                    android.widget.Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onResume() {
        super.onResume();
        carregar();
    }
}