package com.example.petgesthotel;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.example.petgesthotel.adaptadores.AnimalRecyclerAdaptador;
import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.FragmentAnimaisBinding;
import com.example.petgesthotel.modelo.Animal;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/**
 * Aba "Animais" do perfil: lista dos animais do cliente (GET api/animais).
 * Tocar num animal abre a ficha para editar; o botão laranja abre uma ficha vazia.
 */
public class AnimaisFragment extends Fragment {

    private FragmentAnimaisBinding binding;
    private AnimalRecyclerAdaptador adaptador;

    /** Abre a ficha; ao voltar com alterações recarrega a lista e mostra o que aconteceu. */
    private final ActivityResultLauncher<Intent> abrirFicha =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == Activity.RESULT_OK && binding != null) {
                    carregar();
                    Intent dados = resultado.getData();
                    String mensagem = dados == null ? null : dados.getStringExtra(AnimalFormActivity.EXTRA_MENSAGEM);
                    if (mensagem != null) {
                        aviso(mensagem);
                    }
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentAnimaisBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adaptador = new AnimalRecyclerAdaptador(this::abrir);
        binding.lista.setAdapter(adaptador);

        binding.bAdicionar.setOnClickListener(v -> abrir(null));
        binding.erro.bTentar.setOnClickListener(v -> carregar());

        // o botão encolhe para só o "+" quando a lista desce, para não tapar os cartões
        binding.lista.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0) {
                    binding.bAdicionar.shrink();
                } else if (dy < 0) {
                    binding.bAdicionar.extend();
                }
            }
        });

        carregar();
    }

    private void carregar() {
        binding.carregar.setVisibility(View.VISIBLE);
        binding.erro.getRoot().setVisibility(View.GONE);
        ApiClient.getInstance(requireContext()).listarAnimais(new ApiClient.Callback<List<Animal>>() {
            @Override
            public void onSucesso(List<Animal> animais) {
                if (binding == null) {
                    return;
                }
                binding.carregar.setVisibility(View.GONE);
                adaptador.setAnimais(animais);
                binding.lista.setVisibility(View.VISIBLE);
                binding.vazio.setVisibility(animais.isEmpty() ? View.VISIBLE : View.GONE);
                binding.bAdicionar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onErro(ApiErro erro) {
                if (binding == null) {
                    return;
                }
                binding.carregar.setVisibility(View.GONE);
                binding.lista.setVisibility(View.GONE);
                binding.vazio.setVisibility(View.GONE);
                binding.erro.tvErro.setText(erro.mensagem);
                binding.erro.getRoot().setVisibility(View.VISIBLE);
            }
        });
    }

    /** Abre a ficha do animal (null = animal novo). */
    private void abrir(@Nullable Animal animal) {
        Intent intent = new Intent(requireContext(), AnimalFormActivity.class);
        if (animal != null) {
            intent.putExtra(AnimalFormActivity.EXTRA_ANIMAL, animal.toJsonCompleto().toString());
        }
        abrirFicha.launch(intent);
    }

    /** Mensagem curta por cima do botão "Adicionar" (e por isso também da barra de baixo). */
    private void aviso(String mensagem) {
        Snackbar.make(binding.getRoot(), mensagem, Snackbar.LENGTH_LONG)
                .setAnchorView(binding.bAdicionar)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
