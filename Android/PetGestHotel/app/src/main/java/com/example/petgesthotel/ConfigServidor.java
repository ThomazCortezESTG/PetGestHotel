package com.example.petgesthotel;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.Servidor;
import com.example.petgesthotel.databinding.DialogServidorBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Menu de configuração do servidor: o utilizador escreve o endereço da API
 * (ou escolhe um dos atalhos), a app testa se a API responde e guarda-o nas
 * SharedPreferences (ver Servidor).
 *
 * É um diálogo e não uma Activity: abre-se do ecrã de login (antes de entrar)
 * e do perfil (com sessão iniciada), sem sair do ecrã onde se está.
 *
 * Uso: new ConfigServidor(context, () -> { ...o servidor mudou... }).mostrar();
 */
final class ConfigServidor {

    private final Context context;
    /** Corre depois de guardar um endereço diferente do que estava. */
    private final Runnable aoMudar;

    private DialogServidorBinding binding;
    private AlertDialog dialogo;
    /** Endereço que falhou o teste: carregar outra vez em "Guardar" guarda-o na mesma. */
    private String falhouTeste;
    /** Texto opcional mostrado por cima do campo (ex.: o aviso de que a sessão termina). */
    private String aviso;

    ConfigServidor(Context context, Runnable aoMudar) {
        this.context = context;
        this.aoMudar = aoMudar;
    }

    ConfigServidor aviso(String texto) {
        aviso = texto;
        return this;
    }

    void mostrar() {
        binding = DialogServidorBinding.inflate(LayoutInflater.from(context));
        binding.etUrl.setText(Servidor.getUrl(context));
        if (aviso != null) {
            binding.tvAviso.setText(aviso);
            binding.tvAviso.setVisibility(View.VISIBLE);
        }

        binding.chipEscola.setOnClickListener(v -> binding.etUrl.setText(Servidor.ESCOLA));
        binding.chipWamp.setOnClickListener(v -> binding.etUrl.setText(Servidor.WAMP_EMULADOR));

        // Mudar o texto anula o resultado do teste anterior
        binding.etUrl.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                binding.tilUrl.setError(null);
                binding.tvEstado.setVisibility(View.GONE);
                falhouTeste = null;
                if (dialogo != null) {
                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setText("Guardar");
                }
            }
        });

        dialogo = new MaterialAlertDialogBuilder(context)
                .setTitle("Servidor da API")
                .setView(binding.getRoot())
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Testar", null)
                .setPositiveButton("Guardar", null)
                .show();

        // Com null acima o diálogo fechava sempre; assim só fecha quando o endereço é guardado
        dialogo.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> testar(false));
        dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> testar(true));
    }

    /** Testa o endereço escrito e, se for para guardar e a API respondeu, guarda-o. */
    private void testar(boolean guardarSeOk) {
        String url = Servidor.normalizar(String.valueOf(binding.etUrl.getText()));
        if (url == null) {
            binding.tilUrl.setError("Endereço inválido");
            return;
        }
        // mostra como vai ficar (com http:// e / no fim); só se mudou, porque mudar o texto
        // apaga o resultado do teste anterior (ver o TextWatcher)
        if (!url.contentEquals(binding.etUrl.getText())) {
            binding.etUrl.setText(url);
        }

        if (guardarSeOk && url.equals(Servidor.getUrl(context))) {
            dialogo.dismiss();          // não mudou nada
            return;
        }
        if (guardarSeOk && url.equals(falhouTeste)) {
            guardar(url);               // o utilizador quer guardar mesmo sem resposta
            return;
        }

        aTestar(true);
        Runnable pedido = () -> ApiClient.getInstance(context).testarServidor(url, new ApiClient.Callback<Integer>() {
            @Override
            public void onSucesso(Integer status) {
                if (!dialogo.isShowing()) {
                    return;
                }
                aTestar(false);
                if (guardarSeOk) {
                    guardar(url);
                } else {
                    estado("A API respondeu neste endereço.", R.color.verde);
                }
            }

            @Override
            public void onErro(ApiErro erro) {
                if (!dialogo.isShowing()) {
                    return;
                }
                aTestar(false);
                estado(mensagemDeErro(erro), R.color.pg_perigo);
                if (guardarSeOk) {
                    falhouTeste = url;
                    dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setText("Guardar mesmo assim");
                }
            }
        });

        // No login (ApiActivity) pede antes a autorização de rede local do Android 17
        if (context instanceof ApiActivity) {
            ((ApiActivity) context).comAcessoRedeLocal(pedido);
        } else {
            pedido.run();
        }
    }

    private void guardar(String url) {
        Servidor.guardar(context, url);
        ApiClient.getInstance(context).servidorMudou();
        dialogo.dismiss();
        if (aoMudar != null) {
            aoMudar.run();
        }
    }

    private String mensagemDeErro(ApiErro erro) {
        if (erro.status == 0) {
            if (context instanceof ApiActivity) {
                String permissao = ((ApiActivity) context).mensagemDeErro(erro);
                if (!permissao.equals(erro.mensagem)) {
                    return permissao;   // falta a autorização de rede local
                }
            }
            return "Não foi possível ligar a este endereço. Confirme o IP "
                    + "(e a VPN, no servidor da escola).";
        }
        return "Há um servidor neste endereço (código " + erro.status
                + "), mas a API não está neste caminho.";
    }

    private void estado(String texto, int cor) {
        binding.tvEstado.setText(texto);
        binding.tvEstado.setTextColor(ContextCompat.getColor(context, cor));
        binding.tvEstado.setVisibility(View.VISIBLE);
    }

    private void aTestar(boolean sim) {
        binding.progresso.setVisibility(sim ? View.VISIBLE : View.GONE);
        if (sim) {
            binding.tvEstado.setVisibility(View.GONE);
        }
        Button guardar = dialogo.getButton(AlertDialog.BUTTON_POSITIVE);
        Button testar = dialogo.getButton(AlertDialog.BUTTON_NEUTRAL);
        guardar.setEnabled(!sim);
        testar.setEnabled(!sim);
        binding.etUrl.setEnabled(!sim);
    }
}
