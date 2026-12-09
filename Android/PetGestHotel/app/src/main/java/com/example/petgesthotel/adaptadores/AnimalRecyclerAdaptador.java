package com.example.petgesthotel.adaptadores;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.petgesthotel.R;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.databinding.ItemAnimalBinding;
import com.example.petgesthotel.modelo.Animal;

import java.util.ArrayList;
import java.util.List;

/** Lista de animais da aba "Animais" (um item_animal por animal). */
public class AnimalRecyclerAdaptador extends RecyclerView.Adapter<AnimalRecyclerAdaptador.AnimalViewHolder> {

    public interface OnAnimalClick {
        void onClick(Animal animal);
    }

    private final List<Animal> animais = new ArrayList<>();
    private final OnAnimalClick onClick;

    public AnimalRecyclerAdaptador(OnAnimalClick onClick) {
        this.onClick = onClick;
    }

    public void setAnimais(List<Animal> novos) {
        animais.clear();
        animais.addAll(novos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AnimalViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAnimalBinding binding = ItemAnimalBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new AnimalViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AnimalViewHolder holder, int position) {
        holder.mostrar(animais.get(position), onClick);
    }

    @Override
    public int getItemCount() {
        return animais.size();
    }

    static class AnimalViewHolder extends RecyclerView.ViewHolder {

        private final ItemAnimalBinding binding;

        AnimalViewHolder(ItemAnimalBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void mostrar(Animal animal, OnAnimalClick onClick) {
            binding.tvNome.setText(animal.getNome());

            // "Borzoi · 7 anos" (sem a idade se não tiver data de nascimento)
            String detalhe = animal.getRaca() == null ? "" : animal.getRaca();
            if (animal.getIdade() != null) {
                detalhe = detalhe.isEmpty() ? animal.getIdade() : detalhe + " · " + animal.getIdade();
            }
            binding.tvDetalhe.setText(detalhe);
            binding.tvDetalhe.setVisibility(detalhe.isEmpty() ? View.GONE : View.VISIBLE);

            binding.tvEspecie.setText(animal.getEspecie());
            binding.tvEspecie.setVisibility(animal.getEspecie() == null ? View.GONE : View.VISIBLE);

            pintarMedalha(animal);

            // A foto tapa a medalha quando chega. Sem foto, a View pode trazer a foto de
            // outro animal (as listas reaproveitam as Views): esconde-a e esquece o pedido.
            binding.ivFoto.setImageDrawable(null);
            if (animal.getFotoUrl() != null) {
                binding.ivFoto.setVisibility(View.VISIBLE);
                ApiClient.getInstance(binding.getRoot().getContext()).carregarImagem(animal.getFotoUrl(), binding.ivFoto);
            } else {
                binding.ivFoto.setVisibility(View.GONE);
                binding.ivFoto.setTag(null);
            }

            binding.getRoot().setContentDescription(animal.getNome() + ", " + detalhe);
            binding.getRoot().setOnClickListener(v -> onClick.onClick(animal));
        }

        /** A cor diz a espécie, como no site: cão laranja, gato teal, outros azul-escuro. */
        private void pintarMedalha(Animal animal) {
            int fundo;
            int texto;
            if ("Gato".equals(animal.getEspecie())) {
                fundo = R.color.pg_teal;
                texto = R.color.white;
            } else if ("Cão".equals(animal.getEspecie())) {
                fundo = R.color.pg_orange;
                texto = R.color.pg_navy;
            } else {
                fundo = R.color.pg_navy;
                texto = R.color.white;
            }
            String nome = animal.getNome() == null ? "?" : animal.getNome().trim();
            binding.tvInicial.setText(nome.isEmpty() ? "?" : nome.substring(0, 1).toUpperCase());
            binding.tvInicial.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(binding.getRoot().getContext(), fundo)));
            binding.tvInicial.setTextColor(ContextCompat.getColor(binding.getRoot().getContext(), texto));
        }
    }
}
