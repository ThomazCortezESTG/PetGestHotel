package com.example.petgesthotel;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.Sessao;
import com.example.petgesthotel.databinding.FragmentPerfilEuBinding;
import com.example.petgesthotel.modelo.User;
import com.example.petgesthotel.modelo.UserProfile;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Map;

/**
 * Aba "Eu" do perfil: dados pessoais (GET/PUT api/auth/me) e terminar sessão.
 * As regras dos campos são as do site; os erros vêm da API (422) e aparecem em cada campo.
 */
public class PerfilEuFragment extends Fragment {

    private FragmentPerfilEuBinding binding;
    private CampoData dataNascimento;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentPerfilEuBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // só maiores de 18 anos, como no site
        dataNascimento = new CampoData(binding.tilDataNascimento, getChildFragmentManager(), 18);

        Formulario.limparErroAoEscrever(binding.tilNome, binding.tilTelefone, binding.tilNif, binding.tilMorada);
        binding.bGuardar.setOnClickListener(v -> guardar());
        binding.bLogout.setOnClickListener(v -> confirmarLogout());
        binding.bServidor.setOnClickListener(v -> new ConfigServidor(requireContext(), this::servidorMudou)
                .aviso("Ao mudar de servidor, a sessão termina e tem de entrar outra vez.")
                .mostrar());
        binding.erro.bTentar.setOnClickListener(v -> carregar());

        carregar();
    }

    private void carregar() {
        mostrarEstado(Estado.A_CARREGAR, null);
        ApiClient.getInstance(requireContext()).getPerfil(new ApiClient.Callback<User>() {
            @Override
            public void onSucesso(User user) {
                if (binding == null) {
                    return;
                }
                preencher(user);
                mostrarEstado(Estado.PRONTO, null);
            }

            @Override
            public void onErro(ApiErro erro) {
                if (binding != null) {
                    mostrarEstado(Estado.ERRO, erro.mensagem);
                }
            }
        });
    }

    private void preencher(User user) {
        UserProfile perfil = user.getProfile();
        binding.etNome.setText(perfil.getNome());
        binding.etTelefone.setText(perfil.getTelefone());
        binding.etNif.setText(perfil.getnContribuinte());
        binding.etMorada.setText(perfil.getMorada());
        dataNascimento.setValor(perfil.getDataNascimento());
        binding.tvIncompleto.setVisibility(perfil.isCompleto() ? View.GONE : View.VISIBLE);
        avisarCabecalho(user);
    }

    private void guardar() {
        limparErros();
        UserProfile perfil = new UserProfile();
        perfil.setNome(Formulario.texto(binding.etNome));
        perfil.setTelefone(Formulario.texto(binding.etTelefone));
        perfil.setnContribuinte(Formulario.texto(binding.etNif));
        perfil.setMorada(Formulario.texto(binding.etMorada));
        perfil.setDataNascimento(dataNascimento.getValor());

        // obrigatórios: avisa logo, sem esperar pelo servidor (o resto é validado pela API)
        boolean valido = true;
        if (perfil.getNome() == null) {
            binding.tilNome.setError("Indique o seu nome.");
            valido = false;
        }
        if (perfil.getTelefone() == null) {
            binding.tilTelefone.setError("Indique o telefone.");
            valido = false;
        }
        if (!valido) {
            return;
        }

        aGuardar(true);
        ApiClient.getInstance(requireContext()).guardarPerfil(perfil, new ApiClient.Callback<User>() {
            @Override
            public void onSucesso(User user) {
                if (binding == null) {
                    return;
                }
                aGuardar(false);
                preencher(user);
                aviso("Perfil guardado.");
            }

            @Override
            public void onErro(ApiErro erro) {
                if (binding == null) {
                    return;
                }
                aGuardar(false);
                if (!(erro.isValidacao() && mostrarErrosCampos(erro.errosCampos))) {
                    aviso(erro.mensagem);
                }
            }
        });
    }

    /** Põe cada erro da API (422) no campo certo. Devolve false se nenhum campo for conhecido. */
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

    private TextInputLayout campoDaApi(String nome) {
        switch (nome) {
            case "nome":
                return binding.tilNome;
            case "telefone":
                return binding.tilTelefone;
            case "n_contribuinte":
                return binding.tilNif;
            case "data_nascimento":
                return binding.tilDataNascimento;
            case "morada":
                return binding.tilMorada;
            default:
                return null;
        }
    }

    private void limparErros() {
        binding.tilNome.setError(null);
        binding.tilTelefone.setError(null);
        binding.tilNif.setError(null);
        binding.tilDataNascimento.setError(null);
        binding.tilMorada.setError(null);
    }

    private void aGuardar(boolean guardar) {
        binding.bGuardar.setEnabled(!guardar);
        binding.bGuardar.setText(guardar ? "A guardar…" : "Guardar");
    }

    // ---- Terminar sessão ----

    /** Pergunta antes de sair: um toque sem querer obrigava a fazer login outra vez. */
    private void confirmarLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Terminar sessão?")
                .setMessage("Vai ter de iniciar sessão outra vez para usar a app.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Terminar sessão", (dialogo, qual) -> terminarSessao())
                .show();
    }

    /**
     * Avisa o servidor para apagar o token e esquece a sessão guardada no telemóvel.
     * Não espera pela resposta: mesmo sem rede o utilizador sai.
     */
    private void terminarSessao() {
        Context context = requireContext();
        String token = Sessao.getToken(context);
        if (token != null) {
            ApiClient.getInstance(context).logout(token);
        }
        Sessao.terminar(context);

        // Volta à apresentação e apaga o histórico: o "voltar" já não regressa à app
        Intent intent = new Intent(context, LandingActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    /**
     * Outro servidor = outra base de dados: o token desta sessão não vale lá.
     * Esquece a sessão e volta ao login, já a apontar para o servidor novo.
     */
    private void servidorMudou() {
        Context context = requireContext();
        Sessao.terminar(context);
        Intent intent = new Intent(context, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra(LoginActivity.EXTRA_SERVIDOR_MUDOU, true);
        startActivity(intent);
        requireActivity().finish();
    }

    // ---- Ajudas ----

    private enum Estado { A_CARREGAR, PRONTO, ERRO }

    private void mostrarEstado(Estado estado, String mensagemErro) {
        binding.carregar.setVisibility(estado == Estado.A_CARREGAR ? View.VISIBLE : View.GONE);
        binding.conteudo.setVisibility(estado == Estado.PRONTO ? View.VISIBLE : View.GONE);
        binding.erro.getRoot().setVisibility(estado == Estado.ERRO ? View.VISIBLE : View.GONE);
        if (mensagemErro != null) {
            binding.erro.tvErro.setText(mensagemErro);
        }
    }

    private void avisarCabecalho(User user) {
        if (getParentFragment() instanceof PerfilFragment) {
            ((PerfilFragment) getParentFragment()).mostrarUtilizador(user);
        }
    }

    /** Mensagem curta por cima da barra de baixo (senão ficava escondida atrás dela). */
    private void aviso(String mensagem) {
        Snackbar.make(binding.getRoot(), mensagem, Snackbar.LENGTH_LONG)
                .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
