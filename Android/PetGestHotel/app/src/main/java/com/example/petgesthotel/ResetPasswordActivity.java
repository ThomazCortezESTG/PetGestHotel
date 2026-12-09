package com.example.petgesthotel;

import android.graphics.Paint;
import android.os.Bundle;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.ActivityResetpasswordBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/**
 * "Esqueceu-se da password?": pede à API que envie o e-mail de recuperação.
 * O link do e-mail abre a página do site onde se escolhe a password nova;
 * depois basta voltar à app e fazer login com ela.
 */
public class ResetPasswordActivity extends ApiActivity {

    private ActivityResetpasswordBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityResetpasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // Barras do sistema + teclado (igual ao login): o formulário fica visível por cima do teclado
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        // Foto do furão: recorte à volta da cara (67% da largura, 55% da altura da imagem)
        ImagemUtils.recortarComFoco(binding.imageView, 0.67f, 0.55f);

        binding.tvVoltar.setPaintFlags(binding.tvVoltar.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        // "Quero voltar ao Login": fecha este ecrã e volta ao login que está por baixo
        binding.tvVoltar.setOnClickListener(v -> finish());

        binding.bEnviar.setOnClickListener(v -> enviar());

        // "Enviar" no teclado faz o mesmo que o botão
        binding.etEmail.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                enviar();
                return true;
            }
            return false;
        });
    }

    private void enviar() {
        String email = String.valueOf(binding.etEmail.getText()).trim();

        binding.tilEmail.setError(null);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(email.isEmpty() ? "Indique o e-mail." : "Este e-mail não é válido.");
            return;
        }

        aCarregar(true);
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).recuperarPassword(email, new ApiClient.MensagemCallback() {
            @Override
            public void onSucesso(String mensagem) {
                aCarregar(false);
                // OK volta ao login: a password nova escolhe-se no link do e-mail
                new MaterialAlertDialogBuilder(ResetPasswordActivity.this)
                        .setTitle("Verifique o seu e-mail")
                        .setMessage(mensagem)
                        .setPositiveButton("OK", (dialog, which) -> finish())
                        .setCancelable(false)
                        .show();
            }

            @Override
            public void onErro(ApiErro erro) {
                aCarregar(false);
                if (erro.isValidacao() && erro.errosCampos.containsKey("email")) {
                    binding.tilEmail.setError(erro.errosCampos.get("email"));
                } else {
                    Snackbar.make(binding.main, mensagemDeErro(erro), Snackbar.LENGTH_LONG).show();
                }
            }
        }));
    }

    /** Enquanto espera pela API, o botão fica desligado para não enviar dois e-mails. */
    private void aCarregar(boolean carregar) {
        binding.bEnviar.setEnabled(!carregar);
        binding.bEnviar.setText(carregar ? "A enviar…" : "Enviar e-mail");
    }
}
