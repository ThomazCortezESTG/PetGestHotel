package com.example.petgesthotel.adaptadores;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.petgesthotel.EtiquetaEstado;
import com.example.petgesthotel.databinding.ItemReservaBinding;
import com.example.petgesthotel.modelo.Booking;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookingRecyclerAdaptador
        extends RecyclerView.Adapter<BookingRecyclerAdaptador.BookingViewHolder> {

    public interface OnBookingClick {
        void onClick(Booking booking);
    }

    private final List<Booking> bookings = new ArrayList<>();
    private final OnBookingClick onClick;

    public BookingRecyclerAdaptador(OnBookingClick onClick) {
        this.onClick = onClick;
    }

    public void setBookings(List<Booking> novos) {
        bookings.clear();
        bookings.addAll(novos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemReservaBinding binding = ItemReservaBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new BookingViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
        holder.mostrar(bookings.get(position), onClick);
    }

    @Override
    public int getItemCount() {
        return bookings.size();
    }

    static class BookingViewHolder extends RecyclerView.ViewHolder {

        private final ItemReservaBinding binding;

        BookingViewHolder(ItemReservaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void mostrar(Booking booking, OnBookingClick onClick) {
            Locale pt = new Locale("pt", "PT");
            SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy", pt);

            String inicio = booking.getDatainicio() == null ? "-" : fmt.format(booking.getDatainicio());
            String fim = booking.getDatafim() == null ? "-" : fmt.format(booking.getDatafim());
            String estado = booking.getStatusLabel() == null ? "" : booking.getStatusLabel();

            StringBuilder sb = new StringBuilder();
            for (String nome : booking.getAnimais()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(nome);
            }
            // sem animais (dados antigos), o número da reserva, como no Início
            binding.tvAnimais.setText(sb.length() == 0 ? "Reserva #" + booking.getId() : sb.toString());

            binding.tvDatas.setText(inicio + " → " + fim);
            EtiquetaEstado.pintar(binding.tvEstado, booking);
            binding.tvPreco.setText(String.format(pt, "%.2f €", booking.getPreco()));

            String motivo = booking.getMotivo_rejeicao();
            binding.tvMotivo.setVisibility(motivo == null ? View.GONE : View.VISIBLE);
            if (motivo != null) {
                binding.tvMotivo.setText("Motivo: " + motivo);
            }

            binding.getRoot().setContentDescription("Reserva de " + inicio + " a " + fim + ", " + estado);
            binding.getRoot().setOnClickListener(v -> onClick.onClick(booking));
        }
    }
}