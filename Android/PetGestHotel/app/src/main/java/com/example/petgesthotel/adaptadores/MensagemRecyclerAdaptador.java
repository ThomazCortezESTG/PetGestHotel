package com.example.petgesthotel.adaptadores;

import android.content.Context;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.petgesthotel.Avatar;
import com.example.petgesthotel.R;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.databinding.ItemMensagemBinding;
import com.example.petgesthotel.databinding.ItemMensagemSistemaBinding;
import com.example.petgesthotel.modelo.Datas;
import com.example.petgesthotel.modelo.Mensagem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Mensagens de uma conversa, da mais antiga (em cima) para a mais recente (em baixo).
 *
 * Mensagens seguidas da mesma pessoa no mesmo dia ficam agrupadas, como no site:
 * o nome e a fotografia só aparecem na primeira.
 */
public class MensagemRecyclerAdaptador extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnAnexoClick {
        void onClick(Mensagem mensagem);
    }

    private static final int TIPO_TEXTO = 0;
    private static final int TIPO_SISTEMA = 1;

    /** Fotografias do chat em memória com este lado (mais nítidas do que as miniaturas da lista de animais). */
    private static final int LADO_FOTO = 900;

    private final List<Mensagem> mensagens = new ArrayList<>();
    /** Ids já mostrados: a mesma mensagem pode chegar duas vezes (resposta do envio e aviso do Mosquitto). */
    private final Set<Integer> ids = new HashSet<>();
    /** Anexos a descarregar neste momento (mostram a roda a girar). */
    private final Set<Integer> aAbrir = new HashSet<>();
    private final OnAnexoClick onAnexo;

    public MensagemRecyclerAdaptador(OnAnexoClick onAnexo) {
        this.onAnexo = onAnexo;
    }

    public void setMensagens(List<Mensagem> novas) {
        mensagens.clear();
        ids.clear();
        for (Mensagem m : novas) {
            if (ids.add(m.getId())) {
                mensagens.add(m);
            }
        }
        notifyDataSetChanged();
    }

    /** Junta mensagens novas no fim. Devolve quantas eram mesmo novas. */
    public int acrescentar(List<Mensagem> novas) {
        int inicio = mensagens.size();
        for (Mensagem m : novas) {
            if (ids.add(m.getId())) {
                mensagens.add(m);
            }
        }
        int juntas = mensagens.size() - inicio;
        if (juntas > 0) {
            notifyItemRangeInserted(inicio, juntas);
        }
        return juntas;
    }

    /** Id da mensagem mais recente que já está no ecrã (0 se ainda não há nenhuma). */
    public int getUltimoId() {
        int ultimo = 0;
        for (Mensagem m : mensagens) {
            ultimo = Math.max(ultimo, m.getId());
        }
        return ultimo;
    }

    public void setAAbrir(Mensagem mensagem, boolean aAbrirAgora) {
        boolean mudou = aAbrirAgora ? aAbrir.add(mensagem.getId()) : aAbrir.remove(mensagem.getId());
        int posicao = mensagens.indexOf(mensagem);
        if (mudou && posicao >= 0) {
            notifyItemChanged(posicao);
        }
    }

    public boolean isAAbrir(Mensagem mensagem) {
        return aAbrir.contains(mensagem.getId());
    }

    @Override
    public int getItemViewType(int position) {
        return mensagens.get(position).isSistema() ? TIPO_SISTEMA : TIPO_TEXTO;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TIPO_SISTEMA) {
            return new SistemaViewHolder(ItemMensagemSistemaBinding.inflate(inflater, parent, false));
        }
        ItemMensagemBinding binding = ItemMensagemBinding.inflate(inflater, parent, false);
        // as bolhas não passam de ~3/4 do ecrã, para se perceber de que lado estão
        int largura = parent.getResources().getDisplayMetrics().widthPixels;
        binding.tvTexto.setMaxWidth((int) (largura * 0.68));
        return new MensagemViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Mensagem m = mensagens.get(position);
        Mensagem anterior = position > 0 ? mensagens.get(position - 1) : null;
        boolean novoDia = anterior == null || !Datas.mesmoDia(anterior.getData(), m.getData());

        if (holder instanceof SistemaViewHolder) {
            ((SistemaViewHolder) holder).mostrar(m, novoDia);
        } else {
            boolean continuacao = !novoDia && anterior != null && !anterior.isSistema()
                    && anterior.isMinha() == m.isMinha() && mesmoAutor(anterior, m);
            ((MensagemViewHolder) holder).mostrar(m, novoDia, continuacao, isAAbrir(m), onAnexo);
        }
    }

    private static boolean mesmoAutor(Mensagem a, Mensagem b) {
        if (a.getAutor() == null || b.getAutor() == null) {
            return a.getAutor() == b.getAutor();
        }
        return a.getAutor().getId() == b.getAutor().getId();
    }

    @Override
    public int getItemCount() {
        return mensagens.size();
    }

    private static void mostrarDia(android.widget.TextView tvDia, Mensagem m, boolean novoDia) {
        tvDia.setVisibility(novoDia && m.getData() != null ? View.VISIBLE : View.GONE);
        tvDia.setText(Datas.dia(m.getData()));
    }

    static class SistemaViewHolder extends RecyclerView.ViewHolder {

        private final ItemMensagemSistemaBinding binding;

        SistemaViewHolder(ItemMensagemSistemaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void mostrar(Mensagem m, boolean novoDia) {
            mostrarDia(binding.tvDia, m, novoDia);
            binding.tvTexto.setText(m.getTexto());
        }
    }

    static class MensagemViewHolder extends RecyclerView.ViewHolder {

        private final ItemMensagemBinding binding;

        MensagemViewHolder(ItemMensagemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void mostrar(Mensagem m, boolean novoDia, boolean continuacao, boolean aAbrir, OnAnexoClick onAnexo) {
            Context ctx = binding.getRoot().getContext();
            mostrarDia(binding.tvDia, m, novoDia);

            // mensagens da mesma pessoa ficam mais juntas
            int topo = (int) (ctx.getResources().getDisplayMetrics().density * (continuacao ? 2 : 8));
            binding.linha.setPadding(0, topo, 0, 0);

            boolean minha = m.isMinha();
            binding.linha.setGravity(Gravity.BOTTOM | (minha ? Gravity.END : Gravity.START));
            binding.bolha.setBackgroundResource(minha ? R.drawable.bg_bolha_minha : R.drawable.bg_bolha_outra);

            // do hotel: a fotografia e o nome de quem escreveu (só na primeira do grupo)
            if (minha) {
                binding.avatar.setVisibility(View.GONE);
                binding.tvAutor.setVisibility(View.GONE);
            } else {
                binding.avatar.setVisibility(continuacao ? View.INVISIBLE : View.VISIBLE);
                if (!continuacao) {
                    Avatar.mostrar(m.getAutor(), binding.tvIniciais, binding.ivFoto);
                }
                binding.tvAutor.setVisibility(continuacao || m.getAutor() == null ? View.GONE : View.VISIBLE);
                binding.tvAutor.setText(m.getAutor() == null ? "" : m.getAutor().getNome());
            }

            int corTexto = ContextCompat.getColor(ctx, minha ? R.color.white : R.color.pg_navy);
            binding.tvTexto.setText(m.getTexto());
            binding.tvTexto.setTextColor(corTexto);
            binding.tvTexto.setLinkTextColor(minha ? corTexto : ContextCompat.getColor(ctx, R.color.pg_teal_text));
            binding.tvTexto.setVisibility(m.getTexto().isEmpty() ? View.GONE : View.VISIBLE);

            binding.tvHora.setText(Datas.hora(m.getData()));
            binding.tvHora.setTextColor(ContextCompat.getColor(ctx, minha ? R.color.pg_hora_minha : R.color.pg_ink_2));

            mostrarAnexo(m, aAbrir, onAnexo);

            String quem = minha ? "Você" : (m.getAutor() == null ? "PetGestHotel" : m.getAutor().getNome());
            String oQue = m.temAnexo() ? (m.isVideo() ? "Vídeo. " : "Fotografia. ") : "";
            binding.bolha.setContentDescription(quem + ", " + Datas.hora(m.getData()) + ": " + oQue + m.getTexto());
        }

        private void mostrarAnexo(Mensagem m, boolean aAbrir, OnAnexoClick onAnexo) {
            if (!m.temAnexo()) {
                binding.anexo.setVisibility(View.GONE);
                binding.ivAnexo.setTag(null);
                binding.ivAnexo.setImageDrawable(null);
                return;
            }
            binding.anexo.setVisibility(View.VISIBLE);
            binding.pAnexo.setVisibility(aAbrir ? View.VISIBLE : View.GONE);
            binding.anexo.setOnClickListener(v -> onAnexo.onClick(m));
            binding.ivAnexo.setImageDrawable(null);

            if (m.isVideo()) {
                // não há miniatura do vídeo: um quadro escuro com o botão de play, como o player do site
                binding.ivAnexo.setTag(null);
                binding.ivAnexo.setBackgroundResource(R.drawable.bg_video);
                binding.ivPlay.setVisibility(aAbrir ? View.GONE : View.VISIBLE);
                binding.tvVideo.setVisibility(View.VISIBLE);
                String tamanho = m.getAnexoTamanho() > 0
                        ? " · " + Formatter.formatShortFileSize(binding.getRoot().getContext(), m.getAnexoTamanho())
                        : "";
                binding.tvVideo.setText("Vídeo" + tamanho);
                binding.anexo.setContentDescription("Ver o vídeo");
            } else {
                binding.ivAnexo.setBackgroundResource(R.drawable.bg_media);
                binding.ivPlay.setVisibility(View.GONE);
                binding.tvVideo.setVisibility(View.GONE);
                ApiClient.getInstance(binding.getRoot().getContext())
                        .carregarImagem(m.getAnexoUrl(), binding.ivAnexo, LADO_FOTO, ImageView.ScaleType.CENTER_CROP);
                binding.anexo.setContentDescription("Ver a fotografia");
            }
        }
    }
}
