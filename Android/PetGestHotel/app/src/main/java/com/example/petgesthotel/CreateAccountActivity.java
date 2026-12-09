package com.example.petgesthotel;

import android.content.Intent;
import android.graphics.Paint;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.Sessao;
import com.example.petgesthotel.databinding.ActivityCreateAccountBinding;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONObject;

import java.util.Map;

public class CreateAccountActivity extends ApiActivity {

    /** Igual ao parâmetro user.passwordMinLength do site (common/config/params.php). */
    private static final int PASSWORD_MIN = 8;

    private ActivityCreateAccountBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCreateAccountBinding.inflate(getLayoutInflater());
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

        // Foto do gato: recorte à volta da cara (70% da largura, 50% da altura da imagem)
        ImagemUtils.recortarComFoco(binding.imageView, 0.70f, 0.50f);

        binding.tvVoltar.setPaintFlags(binding.tvVoltar.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        // "Já tenho conta": fecha este ecrã e volta ao login que já está aberto por baixo.
        // (Abrir um LoginActivity novo empilhava ecrãs repetidos e o botão "voltar" do
        // telemóvel ia passar por todos eles.)
        binding.tvVoltar.setOnClickListener(v -> finish());

        binding.bCriarConta.setOnClickListener(v -> criarConta());
    }

    private void criarConta() {
        String username = String.valueOf(binding.etUsername.getText()).trim();
        String email = String.valueOf(binding.etEmail.getText()).trim();
        String password = String.valueOf(binding.etPassword.getText());
        String passwordRepeat = String.valueOf(binding.etPasswordRepeat.getText());

        limparErros();

        // Validação rápida aqui, para não esperar pelo servidor nos erros óbvios.
        // Quem decide é sempre a API (ex.: nome ou e-mail já usados só ela sabe).
        boolean valido = true;
        if (username.length() < 2) {
            binding.tilUsername.setError(username.isEmpty()
                    ? "Indique um nome de utilizador."
                    : "O nome de utilizador tem de ter pelo menos 2 caracteres.");
            valido = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError(email.isEmpty() ? "Indique o e-mail." : "Este e-mail não é válido.");
            valido = false;
        }
        if (password.length() < PASSWORD_MIN) {
            binding.tilPassword.setError("A password tem de ter pelo menos " + PASSWORD_MIN + " caracteres.");
            valido = false;
        }
        if (!password.equals(passwordRepeat)) {
            binding.tilPasswordRepeat.setError("As passwords não coincidem.");
            valido = false;
        }
        if (!valido) {
            return;
        }

        aCarregar(true);
        comAcessoRedeLocal(() -> ApiClient.getInstance(this).registar(username, email, password, passwordRepeat,
                new ApiClient.AuthCallback() {
                    @Override
                    public void onSucesso(String token, JSONObject user) {
                        // a conta fica logo ativa: guarda o token e entra na app
                        Sessao.guardar(CreateAccountActivity.this, token, user);
                        Toast.makeText(CreateAccountActivity.this, "Conta criada. Bem-vindo!",
                                Toast.LENGTH_SHORT).show();

                        // fecha também o login que está por baixo
                        Intent intent = new Intent(CreateAccountActivity.this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onErro(ApiErro erro) {
                        aCarregar(false);
                        if (erro.isValidacao() && mostrarErrosCampos(erro.errosCampos)) {
                            return;
                        }
                        Snackbar.make(binding.main, mensagemDeErro(erro), Snackbar.LENGTH_LONG).show();
                    }
                }));
    }

    /**
     * Põe cada erro da API (422) por baixo do campo certo.
     * Devolve false se nenhum dos erros corresponder a um campo deste ecrã.
     */
    private boolean mostrarErrosCampos(Map<String, String> erros) {
        boolean algum = false;
        for (Map.Entry<String, String> erro : erros.entrySet()) {
            TextInputLayout campo = campoDaApi(erro.getKey());
            if (campo != null) {
                campo.setError(erro.getValue());
                algum = true;
            }
        }
        return algum;
    }

    /** Nome do campo na API -> campo no ecrã. */
    private TextInputLayout campoDaApi(String nome) {
        switch (nome) {
            case "username":
                return binding.tilUsername;
            case "email":
                return binding.tilEmail;
            case "password":
                return binding.tilPassword;
            case "password_repeat":
                return binding.tilPasswordRepeat;
            default:
                return null;
        }
    }

    private void limparErros() {
        binding.tilUsername.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);
        binding.tilPasswordRepeat.setError(null);
    }

    private void aCarregar(boolean carregar) {
        binding.bCriarConta.setEnabled(!carregar);
        binding.bCriarConta.setText(carregar ? "A criar conta…" : "Criar conta");
    }
}
