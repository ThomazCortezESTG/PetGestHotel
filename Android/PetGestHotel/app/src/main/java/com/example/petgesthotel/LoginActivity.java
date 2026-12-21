package com.example.petgesthotel;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.Sessao;
import com.example.petgesthotel.databinding.ActivityLoginBinding;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONObject;

public class LoginActivity extends ApiActivity {

    /** Posto pelo ApiClient quando a API recusa o token (401): explica porque voltou ao login. */
    public static final String EXTRA_SESSAO_EXPIRADA = "sessao_expirada";

    /** Posto pelo perfil quando se escolhe outro servidor: é preciso entrar nesse servidor. */
    public static final String EXTRA_SERVIDOR_MUDOU = "servidor_mudou";

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Já entrou antes (token guardado): vai direto para a app
        if (Sessao.temSessao(this)) {
            abrirApp();
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        // Barras do sistema + teclado: com o ecrã edge-to-edge (Android 15+) o adjustResize
        // já não encolhe a janela sozinho. Somar o teclado ao padding de baixo faz com que
        // a foto encolha e o formulário fique visível por cima do teclado.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets barras = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
            return insets;
        });

        // Foto do borzoi: recorte à volta da cabeça (78% da largura, 27% da altura da imagem)
        ImagemUtils.recortarComFoco(binding.imageView, 0.78f, 0.27f);

        binding.tvResetPassword.setPaintFlags(
                binding.tvResetPassword.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG
        );
        binding.tvResetPassword.setOnClickListener(v -> {
            Intent intent = new Intent(this, ResetPasswordActivity.class);
            startActivity(intent);
        });

        binding.bLogin.setOnClickListener(v -> entrar());

        // Engrenagem: escolher o servidor da API antes de entrar
        binding.bServidor.setOnClickListener(v -> new ConfigServidor(this, () ->
                Snackbar.make(binding.main, "Servidor guardado.", Snackbar.LENGTH_SHORT).show()
        ).mostrar());

        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SESSAO_EXPIRADA, false)) {
            Snackbar.make(binding.main, "A sua sessão terminou. Inicie sessão outra vez.",
                    Snackbar.LENGTH_LONG).show();
        } else if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SERVIDOR_MUDOU, false)) {
            Snackbar.make(binding.main, "Servidor alterado. Inicie sessão neste servidor.",
                    Snackbar.LENGTH_LONG).show();
        }

        // "Concluído" no teclado, no campo da password, também faz login
        binding.etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                entrar();
                return true;
            }
            return false;
        });

        // "Criar conta" abre o ecrã de registo
        binding.bCriarConta.setOnClickListener(v -> {
            Intent intent = new Intent(this, CreateAccountActivity.class);
            startActivity(intent);
        });
    }

    private void entrar() {
        String username = String.valueOf(binding.etUsername.getText()).trim();
        // a password não leva trim: os espaços fazem parte dela
        String password = String.valueOf(binding.etPassword.getText());

        binding.tilUsername.setError(null);
        binding.tilPassword.setError(null);

        boolean valido = true;
        if (username.isEmpty()) {
            binding.tilUsername.setError("Indique o nome de utilizador ou o e-mail.");
            valido = false;
        }
        if (password.isEmpty()) {
            binding.tilPassword.setError("Indique a password.");
            valido = false;
        }
        if (!valido) {
            return;
        }

        aCarregar(true);
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).login(username, password, new ApiClient.AuthCallback() {
            @Override
            public void onSucesso(String token, JSONObject user) {
                Sessao.guardar(LoginActivity.this, token, user);
                abrirApp();
            }

            @Override
            public void onErro(ApiErro erro) {
                aCarregar(false);
                if (erro.status == 401) {
                    binding.tilPassword.setError(erro.mensagem);
                } else if (erro.status == 403) {
                    binding.tilUsername.setError(erro.mensagem);
                } else {
                    Snackbar.make(binding.main, mensagemDeErro(erro), Snackbar.LENGTH_LONG).show();
                }
            }
        }));
    }

    /** Enquanto espera pela API, os botões ficam desligados para não enviar o pedido duas vezes. */
    private void aCarregar(boolean carregar) {
        binding.bLogin.setEnabled(!carregar);
        binding.bCriarConta.setEnabled(!carregar);
        binding.bLogin.setText(carregar ? "A entrar…" : "Entrar");
    }

    /** Abre a app e fecha o login (o botão "voltar" já não regressa a este ecrã). */
    private void abrirApp() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        // Veio de "Ver disponibilidade" na apresentação: segue para a reserva com as datas escolhidas
        String entrada = getIntent().getStringExtra(ReservaFormActivity.EXTRA_ENTRADA);
        String saida = getIntent().getStringExtra(ReservaFormActivity.EXTRA_SAIDA);
        if (entrada != null && saida != null) {
            Intent reserva = new Intent(this, ReservaFormActivity.class);
            reserva.putExtra(ReservaFormActivity.EXTRA_ENTRADA, entrada);
            reserva.putExtra(ReservaFormActivity.EXTRA_SAIDA, saida);
            startActivities(new Intent[]{intent, reserva});
        } else {
            startActivity(intent);
        }
        finish();
    }
}
