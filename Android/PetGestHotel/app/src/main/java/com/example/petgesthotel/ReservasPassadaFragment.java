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
import com.example.petgesthotel.databinding.FragmentReservasPassadaBinding;
import com.example.petgesthotel.modelo.Booking;

import java.util.ArrayList;
import java.util.List;

public class ReservasPassadaFragment extends Fragment {

    private BookingRecyclerAdaptador adaptador;
    private FragmentReservasPassadaBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReservasPassadaBinding.inflate(inflater, container, false);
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

        ApiClient.getInstance(requireContext()).listarReservasPassadas(new ApiClient.Callback<List<Booking>>() {
            @Override
            public void onSucesso(List<Booking> passadas) {
                if (binding == null) return;
                binding.carregar.setVisibility(View.GONE);
                adaptador.setBookings(passadas);
                binding.lista.setVisibility(View.VISIBLE);
                binding.vazio.setVisibility(passadas.isEmpty() ? View.VISIBLE : View.GONE);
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

    private void abrir(Booking booking) {
        Intent intent = new Intent(requireContext(), MostrarReservaActivity.class);
        intent.putExtra(MostrarReservaActivity.EXTRA_BOOKING_ID, booking.getId());
        startActivity(intent);
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}