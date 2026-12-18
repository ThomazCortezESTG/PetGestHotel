package com.example.petgesthotel.adaptadores;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.petgesthotel.databinding.ItemServicoBinding;
import com.example.petgesthotel.modelo.ServicoExtra;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ServicosRecyclerAdaptador extends RecyclerView.Adapter<ServicosRecyclerAdaptador.ViewHolder> {

    private List<ServicoExtra> lista = new ArrayList<>();
    private final Set<Integer> idsSelecionados = new HashSet<>();
    private Runnable onSelecaoMudou;

    public void setOnSelecaoMudou(Runnable listener) {
        this.onSelecaoMudou = listener;
    }

    /** Atualiza a lista vinda da API */
    public void setServicos(List<ServicoExtra> novaLista) {
        this.lista = novaLista != null ? novaLista : new ArrayList<>();
        notifyDataSetChanged();
        notificarSelecaoMudou();
    }

    /** Devolve os IDs dos serviços marcados para enviar no POST da reserva */
    public List<Integer> getServicosSelecionados() {
        return new ArrayList<>(idsSelecionados);
    }

    public float getTotalServicosSelecionados() {
        float total = 0f;
        for (ServicoExtra s : lista) {
            if (idsSelecionados.contains(s.getId())) {
                total += s.getPreco();
            }
        }
        return total;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemServicoBinding binding = ItemServicoBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ServicoExtra servico = lista.get(position);

        String texto = String.format(
                Locale.forLanguageTag("pt-PT"),
                "%s\n%.2f €",
                servico.getNome(),
                servico.getPreco()
        );
        holder.binding.switchServico.setText(texto);

        // Limpa o listener antes de atualizar o estado para não baralhar ao fazer scroll
        holder.binding.switchServico.setOnCheckedChangeListener(null);
        holder.binding.switchServico.setChecked(idsSelecionados.contains(servico.getId()));

        holder.binding.switchServico.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                idsSelecionados.add(servico.getId());
            } else {
                idsSelecionados.remove(servico.getId());
            }
            notificarSelecaoMudou();
        });

        holder.binding.getRoot().setOnClickListener(v ->
                holder.binding.switchServico.setChecked(!holder.binding.switchServico.isChecked())
        );
    }

    public void setServicosSelecionados(List<Integer> ids) {
        idsSelecionados.clear();
        if (ids != null) {
            idsSelecionados.addAll(ids);
        }
        notifyDataSetChanged();
        notificarSelecaoMudou();
    }

    private void notificarSelecaoMudou() {
        if (onSelecaoMudou != null) {
            onSelecaoMudou.run();
        }
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemServicoBinding binding;

        ViewHolder(ItemServicoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}