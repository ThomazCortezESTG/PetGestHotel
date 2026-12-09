package com.example.petgesthotel;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.petgesthotel.api.Sessao;
import com.example.petgesthotel.databinding.FragmentPerfilBinding;
import com.example.petgesthotel.modelo.User;

/**
 * Aba "Perfil" da barra de baixo: cabeçalho ("Olá, Paulo") e as abas "Eu" e "Animais".
 *
 * As duas abas são fragments filhos que ficam os dois criados: trocar de aba só mostra um
 * e esconde o outro. Assim o que se escreveu num formulário não se perde ao espreitar a outra aba.
 */
public class PerfilFragment extends Fragment {

    private static final String TAG_EU = "eu";
    private static final String TAG_ANIMAIS = "animais";

    private FragmentPerfilBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentPerfilBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Até o perfil chegar da API, mostra o nome de utilizador guardado no login
        mostrarCabecalho(Sessao.getUsername(requireContext()), null);

        FragmentManager fm = getChildFragmentManager();
        if (fm.findFragmentByTag(TAG_EU) == null) {
            AnimaisFragment animais = new AnimaisFragment();
            fm.beginTransaction()
                    .add(R.id.conteudo, new PerfilEuFragment(), TAG_EU)
                    .add(R.id.conteudo, animais, TAG_ANIMAIS)
                    .hide(animais)
                    .commitNow();
        } else {
            // voltou a este ecrã (ou rodou o telemóvel): marca a aba que estava aberta
            Fragment animais = fm.findFragmentByTag(TAG_ANIMAIS);
            binding.abas.check(animais != null && !animais.isHidden() ? R.id.bAbaAnimais : R.id.bAbaEu);
        }

        binding.abas.addOnButtonCheckedListener((grupo, botao, escolhido) -> {
            if (escolhido) {
                mostrarAba(botao == R.id.bAbaAnimais ? TAG_ANIMAIS : TAG_EU);
            }
        });
    }

    private void mostrarAba(String tag) {
        FragmentManager fm = getChildFragmentManager();
        Fragment eu = fm.findFragmentByTag(TAG_EU);
        Fragment animais = fm.findFragmentByTag(TAG_ANIMAIS);
        if (eu == null || animais == null) {
            return;
        }
        fm.beginTransaction()
                .setReorderingAllowed(true)
                .show(TAG_EU.equals(tag) ? eu : animais)
                .hide(TAG_EU.equals(tag) ? animais : eu)
                .commit();
    }

    /** Chamado pela aba "Eu" quando o perfil chega da API ou é guardado. */
    void mostrarUtilizador(User user) {
        String nome = user.getProfile() != null ? user.getProfile().getNome() : null;
        mostrarCabecalho(nome != null ? nome : user.getUsername(), user.getEmail());
    }

    private void mostrarCabecalho(String nome, String email) {
        if (binding == null) {
            return;
        }
        String primeiro = nome == null ? "" : nome.trim().split("\\s+")[0];
        binding.tvOla.setText(primeiro.isEmpty() ? "Olá!" : "Olá, " + primeiro);
        binding.tvIniciais.setText(iniciais(nome));
        binding.tvEmail.setText(email == null ? "" : email);
        binding.tvEmail.setVisibility(email == null ? View.GONE : View.VISIBLE);
    }

    /** "Paulo Borges" -> "PB", como o avatar do site (UserProfile::initialsOf). */
    static String iniciais(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            return "?";
        }
        String[] partes = nome.trim().split("\\s+");
        String ini = partes[0].substring(0, 1);
        if (partes.length > 1) {
            ini += partes[partes.length - 1].substring(0, 1);
        }
        return ini.toUpperCase();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
