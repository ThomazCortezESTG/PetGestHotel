package com.example.petgesthotel;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.petgesthotel.adaptadores.ConversaRecyclerAdaptador;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.TempoReal;
import com.example.petgesthotel.databinding.FragmentChatBinding;
import com.example.petgesthotel.modelo.Conversa;

import java.util.ArrayList;
import java.util.List;

/**
 * Aba "Mensagens": as conversas do cliente (GET api/conversas), uma por reserva confirmada.
 * Tocar numa abre-a (ConversaActivity).
 *
 * Enquanto a aba está à vista, ouve no Mosquitto o tópico de cada conversa, para a última
 * mensagem e o contador de novas mudarem logo. Sem Mosquitto, recarrega de 15 em 15 segundos.
 */
public class ChatFragment extends Fragment implements TempoReal.Ouvinte {

    private static final long INTERVALO_MS = 15_000;
    /** Vários avisos seguidos (ex.: três fotografias) dão um só pedido. */
    private static final long JUNTAR_AVISOS_MS = 400;

    private FragmentChatBinding binding;
    private ConversaRecyclerAdaptador adaptador;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean aCarregar;
    private boolean aVista;

    private final Runnable recarregar = () -> carregar(true);

    private final Runnable perguntar = new Runnable() {
        @Override
        public void run() {
            if (!TempoReal.getInstance().isLigado()) {
                carregar(true);
            }
            handler.postDelayed(this, INTERVALO_MS);
        }
    };

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adaptador = new ConversaRecyclerAdaptador(this::abrir);
        binding.lista.setAdapter(adaptador);
        binding.erro.bTentar.setOnClickListener(v -> carregar(false));
    }

    @Override
    public void onStart() {
        super.onStart();
        aVista = true;
        // também ao voltar de uma conversa: o contador de novas dessa já está a zero
        carregar(adaptador.getItemCount() > 0);
        handler.removeCallbacks(perguntar);
        handler.postDelayed(perguntar, INTERVALO_MS);
    }

    @Override
    public void onStop() {
        super.onStop();
        aVista = false;
        handler.removeCallbacks(perguntar);
        handler.removeCallbacks(recarregar);
        TempoReal.getInstance().deixarDeOuvir(this);
    }

    /** @param silencioso true para atualizar sem esconder a lista (avisos, voltar à aba) */
    private void carregar(boolean silencioso) {
        if (aCarregar) {
            return;
        }
        aCarregar = true;
        if (!silencioso) {
            binding.carregar.setVisibility(View.VISIBLE);
            binding.erro.getRoot().setVisibility(View.GONE);
        }
        ApiClient.getInstance(requireContext()).listarConversas(new ApiClient.Callback<List<Conversa>>() {
            @Override
            public void onSucesso(List<Conversa> conversas) {
                aCarregar = false;
                if (binding == null) {
                    return;
                }
                binding.carregar.setVisibility(View.GONE);
                binding.erro.getRoot().setVisibility(View.GONE);
                adaptador.setConversas(conversas);
                binding.lista.setVisibility(View.VISIBLE);
                binding.vazio.setVisibility(conversas.isEmpty() ? View.VISIBLE : View.GONE);
                ouvir(conversas);
                atualizarContador(conversas);
            }

            @Override
            public void onErro(ApiErro erro) {
                aCarregar = false;
                if (binding == null) {
                    return;
                }
                binding.carregar.setVisibility(View.GONE);
                // se já havia lista, fica a que estava (a rede pode só ter falhado um momento)
                if (adaptador.getItemCount() > 0) {
                    return;
                }
                binding.lista.setVisibility(View.GONE);
                binding.vazio.setVisibility(View.GONE);
                binding.erro.tvErro.setText(erro.mensagem);
                binding.erro.getRoot().setVisibility(View.VISIBLE);
            }
        });
    }

    /** Ouve o tópico de cada conversa (aparecem conversas novas quando uma reserva é confirmada). */
    private void ouvir(List<Conversa> conversas) {
        if (!aVista) {
            return;
        }
        List<String> topicos = new ArrayList<>();
        for (Conversa c : conversas) {
            topicos.add(c.getMqttTopic());
        }
        TempoReal.getInstance().ouvirApenas(topicos, this);
    }

    /** Número laranja no ícone "Mensagens" da barra de baixo. */
    private void atualizarContador(List<Conversa> conversas) {
        int total = 0;
        for (Conversa c : conversas) {
            total += c.getNaoLidas();
        }
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).mostrarMensagensNovas(total);
        }
    }

    @Override
    public void onAviso(String topico, String aviso) {
        handler.removeCallbacks(recarregar);
        handler.postDelayed(recarregar, JUNTAR_AVISOS_MS);
    }

    @Override
    public void onLigado() {
        // os avisos de enquanto esteve desligado perderam-se
        onAviso(null, null);
    }

    private void abrir(Conversa conversa) {
        Intent intent = new Intent(requireContext(), ConversaActivity.class);
        intent.putExtra(ConversaActivity.EXTRA_ID, conversa.getId());
        intent.putExtra(ConversaActivity.EXTRA_TITULO, conversa.getTitulo());
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        TempoReal.getInstance().deixarDeOuvir(this);
        binding = null;
    }
}
