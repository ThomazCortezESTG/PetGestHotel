package com.example.petgesthotel.adaptadores;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.petgesthotel.Avatar;
import com.example.petgesthotel.R;
import com.example.petgesthotel.databinding.ItemConversaBinding;
import com.example.petgesthotel.modelo.Conversa;
import com.example.petgesthotel.modelo.Datas;

import java.util.ArrayList;
import java.util.List;

/** Lista da aba "Mensagens" (um item_conversa por conversa). */
public class ConversaRecyclerAdaptador extends RecyclerView.Adapter<ConversaRecyclerAdaptador.ConversaViewHolder> {

    public interface OnConversaClick {
        void onClick(Conversa conversa);
    }

    private final List<Conversa> conversas = new ArrayList<>();
    private final OnConversaClick onClick;

    public ConversaRecyclerAdaptador(OnConversaClick onClick) {
        this.onClick = onClick;
    }

    public void setConversas(List<Conversa> novas) {
        conversas.clear();
        conversas.addAll(novas);
        notifyDataSetChanged();
    }

    public List<Conversa> getConversas() {
        return conversas;
    }

    @NonNull
    @Override
    public ConversaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ConversaViewHolder(ItemConversaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ConversaViewHolder holder, int position) {
        holder.mostrar(conversas.get(position), onClick);
    }

    @Override
    public int getItemCount() {
        return conversas.size();
    }

    static class ConversaViewHolder extends RecyclerView.ViewHolder {

        private final ItemConversaBinding binding;

        ConversaViewHolder(ItemConversaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void mostrar(Conversa conversa, OnConversaClick onClick) {
            binding.tvTitulo.setText(conversa.getTitulo());
            binding.tvQuando.setText(Datas.quando(conversa.getUltimaData()));

            // "Ana Silva · 12 dez. – 15 dez."
            String quem = conversa.getResponsavel() != null
                    ? conversa.getResponsavel().getNome()
                    : "A aguardar colaborador";
            String detalhe = quem + " · " + Datas.diaCurto(conversa.getEntrada()) + " – " + Datas.diaCurto(conversa.getSaida());
            binding.tvDetalhe.setText(detalhe);

            String ultima = conversa.getUltimaTexto() == null ? "" : conversa.getUltimaTexto();
            if (conversa.isUltimaMinha()) {
                ultima = "Você: " + ultima;
            }
            binding.tvUltima.setText(ultima);

            // por ler: o contador laranja e a última mensagem a negrito, como no site
            int naoLidas = conversa.getNaoLidas();
            boolean temNovas = naoLidas > 0;
            binding.tvNaoLidas.setVisibility(temNovas ? View.VISIBLE : View.GONE);
            binding.tvNaoLidas.setText(naoLidas > 99 ? "99+" : String.valueOf(naoLidas));
            binding.tvUltima.setTypeface(null, temNovas ? Typeface.BOLD : Typeface.NORMAL);
            binding.tvUltima.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(),
                    temNovas ? R.color.pg_navy : R.color.pg_ink_2));
            binding.tvQuando.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(),
                    temNovas ? R.color.pg_teal_dark : R.color.pg_ink_2));

            Avatar.mostrar(conversa.getResponsavel(), binding.tvIniciais, binding.ivFoto);

            String descricao = conversa.getTitulo() + ", " + detalhe
                    + (temNovas ? ", " + naoLidas + (naoLidas == 1 ? " mensagem nova" : " mensagens novas") : "")
                    + ". " + ultima;
            binding.getRoot().setContentDescription(descricao);
            binding.getRoot().setOnClickListener(v -> onClick.onClick(conversa));
        }
    }
}
