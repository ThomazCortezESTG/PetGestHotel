package com.example.petgesthotel;

import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.os.BundleCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.api.Ficheiro;
import com.example.petgesthotel.api.Sessao;
import com.google.android.material.snackbar.Snackbar;
import com.example.petgesthotel.databinding.FragmentPerfilBinding;
import com.example.petgesthotel.modelo.User;

/**
 * Aba "Perfil" da barra de baixo: cabeçalho ("Olá, Paulo") e as abas "Eu" e "Animais".
 *
 * As duas abas são fragments filhos que ficam os dois criados: trocar de aba só mostra um
 * e esconde o outro. Assim o que se escreveu num formulário não se perde ao espreitar a outra aba.
 */
public class PerfilFragment extends Fragment {

    /** Pedido de outro ecrã (o Início) para abrir já na aba "Animais". */
    static final String PEDIDO_ANIMAIS = "perfil_animais";

    private static final String TAG_EU = "eu";
    private static final String TAG_ANIMAIS = "animais";

    private static final String ESTADO_CAMERA = "camera";

    private FragmentPerfilBinding binding;
    /** Endereço da fotografia atual (null: iniciais). */
    private String avatarUrl;
    private Uri fotoCamera;
    private boolean aEnviar;

    private final ActivityResultLauncher<PickVisualMediaRequest> escolherFoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    enviarFoto(uri);
                }
            });

    private final ActivityResultLauncher<Uri> tirarFotografia =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), tirada -> {
                Uri foto = fotoCamera;
                fotoCamera = null;
                if (Boolean.TRUE.equals(tirada) && foto != null) {
                    enviarFoto(foto);
                }
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            fotoCamera = BundleCompat.getParcelable(savedInstanceState, ESTADO_CAMERA, Uri.class);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle estado) {
        super.onSaveInstanceState(estado);
        estado.putParcelable(ESTADO_CAMERA, fotoCamera);
    }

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
        mostrarAvatar();
        binding.avatar.setOnClickListener(v -> opcoesFoto());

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

        getParentFragmentManager().setFragmentResultListener(
                PEDIDO_ANIMAIS, getViewLifecycleOwner(),
                (chave, bundle) -> binding.abas.check(R.id.bAbaAnimais));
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
        avatarUrl = user.getAvatarUrl();
        mostrarAvatar();
    }

    // ---- Fotografia de perfil (api/auth/me/foto). Aqui grava logo, como no site. ----

    private void mostrarAvatar() {
        if (binding == null) {
            return;
        }
        if (avatarUrl != null) {
            binding.ivAvatar.setVisibility(View.VISIBLE);
            ApiClient.getInstance(requireContext()).carregarImagem(avatarUrl, binding.ivAvatar);
        } else {
            binding.ivAvatar.setVisibility(View.GONE);
            binding.ivAvatar.setTag(null);
            binding.ivAvatar.setImageDrawable(null);
        }
    }

    private void opcoesFoto() {
        if (aEnviar) {
            return;
        }
        FolhaOpcoes folha = new FolhaOpcoes(requireContext(), "Fotografia de perfil")
                .opcao(R.drawable.ic_photo_camera, "Tirar fotografia", this::abrirCamera)
                .opcao(R.drawable.ic_photo_library, "Escolher da galeria", () -> escolherFoto.launch(
                        new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build()));
        if (avatarUrl != null) {
            folha.opcaoPerigo(R.drawable.ic_delete, "Remover fotografia", this::removerFoto);
        }
        folha.mostrar();
    }

    private void abrirCamera() {
        fotoCamera = Ficheiros.novaFotoCamera(requireContext(), "perfil");
        try {
            tirarFotografia.launch(fotoCamera);
        } catch (ActivityNotFoundException e) {
            fotoCamera = null;
            aviso("Não encontrámos nenhuma app de câmara neste telemóvel.");
        }
    }

    private void enviarFoto(Uri uri) {
        aEnviando(true);
        Ficheiros.preparar(requireContext(), uri, Ficheiros.LADO_FOTO, new Ficheiros.Pronto() {
            @Override
            public void onPronto(Ficheiro foto) {
                if (!isAdded()) {
                    return;
                }
                ApiClient.getInstance(requireContext()).enviarAvatar(foto, respostaAvatar("Fotografia atualizada."));
            }

            @Override
            public void onErro(String mensagem) {
                aEnviando(false);
                aviso(mensagem);
            }
        });
    }

    private void removerFoto() {
        aEnviando(true);
        ApiClient.getInstance(requireContext()).removerAvatar(respostaAvatar("Fotografia removida."));
    }

    private ApiClient.Callback<User> respostaAvatar(String mensagem) {
        return new ApiClient.Callback<User>() {
            @Override
            public void onSucesso(User user) {
                aEnviando(false);
                mostrarUtilizador(user);
                aviso(mensagem);
            }

            @Override
            public void onErro(ApiErro erro) {
                aEnviando(false);
                aviso(erro.mensagem);
            }
        };
    }

    private void aEnviando(boolean sim) {
        aEnviar = sim;
        if (binding != null) {
            binding.pAvatar.setVisibility(sim ? View.VISIBLE : View.GONE);
            binding.avatar.setAlpha(sim ? 0.7f : 1f);
        }
    }

    private void aviso(String mensagem) {
        if (getView() == null) {
            return;
        }
        Snackbar barra = Snackbar.make(getView(), mensagem, Snackbar.LENGTH_LONG);
        View nav = requireActivity().findViewById(R.id.bottom_nav);
        if (nav != null) {
            barra.setAnchorView(nav);
        }
        barra.show();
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
