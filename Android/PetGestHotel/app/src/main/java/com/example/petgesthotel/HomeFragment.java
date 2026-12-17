package com.example.petgesthotel;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.FragmentHomeBinding;
import com.example.petgesthotel.databinding.ItemHomeAnimalBinding;
import com.example.petgesthotel.databinding.ItemHomeEstadiaBinding;
import com.example.petgesthotel.databinding.ItemHomeNovidadeBinding;
import com.example.petgesthotel.databinding.ItemHomePassoBinding;
import com.example.petgesthotel.databinding.ItemHomeReservaBinding;
import com.example.petgesthotel.modelo.Animal;
import com.example.petgesthotel.modelo.Booking;
import com.example.petgesthotel.modelo.Conversa;
import com.example.petgesthotel.modelo.Datas;
import com.example.petgesthotel.modelo.Notificacao;
import com.example.petgesthotel.modelo.User;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Aba "Início": a página do cliente, como a home do site (frontend/views/site/home.php).
 * Mostra primeiro o que interessa agora: a estadia a decorrer, a próxima reserva, os animais,
 * o histórico e as novidades. A quem ainda está a começar mostra os primeiros passos.
 *
 * Junta vários pedidos à API e só mostra o ecrã quando chegam todos. Sem o perfil, os animais
 * ou as reservas não há nada para mostrar (erro com "Tentar outra vez"); sem as conversas ou
 * as notificações só falta essa parte.
 */
public class HomeFragment extends Fragment {

    private static final Locale PT = Locale.forLanguageTag("pt-PT");
    private static final int MAX_HISTORICO = 3;
    private static final int MAX_NOVIDADES = 5;

    private FragmentHomeBinding binding;

    // null enquanto não chegar da API
    private User user;
    private List<Animal> animais;
    private List<Booking> ativas;
    private List<Booking> passadas;
    private List<Conversa> conversas;
    private List<Notificacao> notificacoes;

    /** Pedidos que ainda não responderam (0 = não está a carregar). */
    private int porChegar;
    private ApiErro erro;

    /** Ficha do animal e nova reserva: ao voltar mostra o que aconteceu (os dados recarregam no onStart). */
    private final ActivityResultLauncher<Intent> abrirFormulario =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), resultado -> {
                Intent dados = resultado.getData();
                String mensagem = dados == null ? null : dados.getStringExtra(AnimalFormActivity.EXTRA_MENSAGEM);
                if (resultado.getResultCode() == Activity.RESULT_OK && mensagem != null && getView() != null) {
                    Snackbar.make(getView(), mensagem, Snackbar.LENGTH_LONG).show();
                }
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.erro.bTentar.setOnClickListener(v -> carregar());
        binding.bReservar.setOnClickListener(v -> novaReserva());
        binding.tvVerReservas.setOnClickListener(v -> abrirAba(R.id.reservasFragment));
        binding.tvVerHistorico.setOnClickListener(v -> abrirHistorico());
        binding.tvVerAnimais.setOnClickListener(v -> {
            getParentFragmentManager().setFragmentResult(PerfilFragment.PEDIDO_ANIMAIS, Bundle.EMPTY);
            abrirAba(R.id.perfilFragment);
        });
        binding.cConhecer.setOnClickListener(v -> startActivity(
                new Intent(requireContext(), LandingActivity.class).putExtra(LandingActivity.EXTRA_CONHECER, true)));

        // o botão encolhe para só o "+" ao descer, para não tapar os cartões (como nos animais)
        binding.conteudo.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, x, y, xAntes, yAntes) -> {
            if (y > yAntes) {
                binding.bReservar.shrink();
            } else if (y < yAntes) {
                binding.bReservar.extend();
            }
        });

        if (temDados()) {
            mostrar();
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        // também ao voltar de outro ecrã: pode haver um animal novo ou mensagens já lidas
        carregar();
    }

    // ---- Pedidos ----

    private boolean temDados() {
        return user != null && animais != null && ativas != null && passadas != null;
    }

    private void carregar() {
        if (porChegar > 0) {
            return;
        }
        porChegar = 6;
        erro = null;
        // se já há dados, atualiza sem os esconder
        if (!temDados()) {
            binding.carregar.setVisibility(View.VISIBLE);
            binding.erro.getRoot().setVisibility(View.GONE);
        }
        ApiClient api = ApiClient.getInstance(requireContext());
        api.getPerfil(guardar(r -> user = r, true));
        api.listarAnimais(guardar(r -> animais = r, true));
        api.listarReservasAtivas(guardar(r -> ativas = r, true));
        api.listarReservasPassadas(guardar(r -> passadas = r, true));
        api.listarConversas(guardar(r -> conversas = r, false));
        api.listarNotificacoes(guardar(r -> notificacoes = r, false));
    }

    /** Guarda a resposta de um pedido e, quando for o último, mostra o ecrã. */
    private <T> ApiClient.Callback<T> guardar(Consumer<T> destino, boolean essencial) {
        return new ApiClient.Callback<T>() {
            @Override
            public void onSucesso(T resultado) {
                destino.accept(resultado);
                chegou();
            }

            @Override
            public void onErro(ApiErro erroPedido) {
                if (essencial) {
                    erro = erroPedido;
                }
                chegou();
            }
        };
    }

    private void chegou() {
        porChegar--;
        if (porChegar > 0 || binding == null) {
            return;
        }
        if (temDados()) {
            // se falhou só uma atualização, ficam os dados que já cá estavam
            mostrar();
        } else if (erro != null) {
            binding.carregar.setVisibility(View.GONE);
            binding.erro.tvErro.setText(erro.mensagem);
            binding.erro.getRoot().setVisibility(View.VISIBLE);
        }
    }

    // ---- Ecrã ----

    private void mostrar() {
        binding.carregar.setVisibility(View.GONE);
        binding.erro.getRoot().setVisibility(View.GONE);
        binding.conteudo.setVisibility(View.VISIBLE);

        List<Booking> emCurso = new ArrayList<>();
        Booking proxima = null;
        for (Booking b : ativas) { // vêm por data de entrada
            if (b.isEmCurso()) {
                emCurso.add(b);
            } else if (proxima == null && b.getDatafim() != null && Datas.diasAte(b.getDatafim()) >= 0) {
                proxima = b;
            }
        }
        boolean perfilCompleto = user.getProfile() != null && user.getProfile().isCompleto();
        boolean podeReservar = perfilCompleto && !animais.isEmpty();
        boolean temReservas = !ativas.isEmpty() || !passadas.isEmpty();
        boolean comecar = !podeReservar || !temReservas;

        binding.tvSaudacao.setText(saudacao());
        binding.tvResumo.setText(resumo(emCurso, proxima, podeReservar));
        // nos primeiros passos, "Reservar" já é um dos botões
        binding.bReservar.setVisibility(comecar ? View.GONE : View.VISIBLE);

        binding.secPassos.setVisibility(comecar ? View.VISIBLE : View.GONE);
        if (comecar) {
            mostrarPassos(perfilCompleto, !animais.isEmpty(), temReservas);
        }

        binding.estadias.removeAllViews();
        binding.estadias.setVisibility(emCurso.isEmpty() ? View.GONE : View.VISIBLE);
        for (Booking b : emCurso) {
            mostrarEstadia(b);
        }

        binding.proxima.removeAllViews();
        binding.secProxima.setVisibility(proxima == null ? View.GONE : View.VISIBLE);
        if (proxima != null) {
            mostrarReserva(binding.proxima, proxima, notaProxima(proxima), v -> abrirAba(R.id.reservasFragment));
        }

        mostrarAnimais();

        binding.historico.removeAllViews();
        binding.secHistorico.setVisibility(passadas.isEmpty() ? View.GONE : View.VISIBLE);
        for (Booking b : passadas.subList(0, Math.min(MAX_HISTORICO, passadas.size()))) {
            String motivo = b.getMotivo_rejeicao();
            mostrarReserva(binding.historico, b, motivo == null ? null : "Motivo: " + motivo, v -> abrirHistorico());
        }

        mostrarNovidades();
    }

    /** "Boa tarde, Paulo", com as mesmas horas do site. */
    private String saudacao() {
        int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String ola = hora < 6 ? "Boa noite" : hora < 13 ? "Bom dia" : hora < 20 ? "Boa tarde" : "Boa noite";
        String nome = user.getProfile() == null ? null : user.getProfile().getNome();
        if (nome == null || nome.trim().isEmpty()) {
            nome = user.getUsername();
        }
        return nome == null ? ola : ola + ", " + nome.trim().split("\\s+")[0];
    }

    private String resumo(List<Booking> emCurso, @Nullable Booking proxima, boolean podeReservar) {
        if (!emCurso.isEmpty()) {
            Booking b = emCurso.get(0);
            if (b.getAnimais().isEmpty()) {
                return "Tem uma estadia a decorrer.";
            }
            return b.getNomes() + (b.getAnimais().size() > 1 ? " estão" : " está") + " connosco.";
        }
        if (proxima != null) {
            int dias = proxima.getDatainicio() == null ? 0 : Datas.diasAte(proxima.getDatainicio());
            String quando = dias <= 0 ? "começa hoje" : dias == 1 ? "começa amanhã" : "começa daqui a " + dias + " dias";
            String deQuem = proxima.getAnimais().isEmpty() ? "" : " de " + proxima.getNomes();
            return "A próxima estadia" + deQuem + " " + quando + ".";
        }
        return podeReservar
                ? "Marque a próxima estadia e o hotel confirma o pedido."
                : "Faltam poucos passos para fazer a primeira reserva.";
    }

    private void mostrarPassos(boolean perfilCompleto, boolean temAnimais, boolean temReservas) {
        binding.passos.removeAllViews();
        // só o primeiro que falta fazer tem botão
        int proximo = !perfilCompleto ? 1 : !temAnimais ? 2 : 3;
        mostrarPasso(1, perfilCompleto, proximo, "Complete o seu perfil",
                "Nome e telefone, para a equipa o contactar.", "Completar perfil",
                v -> abrirAba(R.id.perfilFragment));
        mostrarPasso(2, temAnimais, proximo, "Registe o seu animal",
                "Raça, vacinas e cuidados especiais.", "Registar animal", v -> abrirAnimal(null));
        mostrarPasso(3, temReservas, proximo, "Faça a primeira reserva",
                "Escolha as datas e o animal. O hotel confirma.", "Reservar", v -> novaReserva());
    }

    private void mostrarPasso(int numero, boolean feito, int proximo, String titulo, String texto,
                              String acao, View.OnClickListener aoTocar) {
        ItemHomePassoBinding item = ItemHomePassoBinding.inflate(getLayoutInflater(), binding.passos, true);
        item.tvNumero.setText(String.valueOf(numero));
        item.ivFeito.setVisibility(feito ? View.VISIBLE : View.GONE);
        item.tvTitulo.setText(titulo);
        item.tvTexto.setText(feito ? "Feito." : texto);
        if (!feito && numero == proximo) {
            item.getRoot().setStrokeColor(cor(R.color.pg_teal));
            item.bPasso.setVisibility(View.VISIBLE);
            item.bPasso.setText(acao);
            item.bPasso.setOnClickListener(aoTocar);
        }
    }

    private void mostrarEstadia(Booking b) {
        ItemHomeEstadiaBinding item = ItemHomeEstadiaBinding.inflate(getLayoutInflater(), binding.estadias, true);
        item.tvAnimais.setText(b.getAnimais().isEmpty() ? "Reserva #" + b.getId() : b.getNomes());
        item.tvEntrada.setText(Datas.diaCurto(b.getDatainicio()));
        String saida = Datas.diaCurto(b.getDatafim());
        if (b.getDatafim() != null) {
            int dias = Datas.diasAte(b.getDatafim());
            saida += dias == 0 ? " (hoje)" : dias == 1 ? " (amanhã)" : "";
        }
        item.tvSaida.setText(saida);

        Conversa conversa = conversaDa(b);
        item.chat.setVisibility(conversa == null ? View.GONE : View.VISIBLE);
        if (conversa != null) {
            Avatar.mostrar(conversa.getResponsavel(), item.tvIniciais, item.ivFoto);
            item.tvResponsavel.setText(conversa.getResponsavel() == null
                    ? "Equipa PetGestHotel" : conversa.getResponsavel().getNome());
            item.bMensagem.setOnClickListener(v -> abrirConversa(conversa.getId(), conversa.getTitulo()));
        }
    }

    private String notaProxima(Booking b) {
        return b.isPendente()
                ? "À espera de resposta do hotel."
                : "No dia, traga a medicação e os pertences do seu animal.";
    }

    private void mostrarReserva(ViewGroup lista, Booking b, @Nullable String nota, View.OnClickListener aoTocar) {
        ItemHomeReservaBinding item = ItemHomeReservaBinding.inflate(getLayoutInflater(), lista, true);
        item.tvDia.setText(b.getDatainicio() == null ? "-" : new SimpleDateFormat("d", PT).format(b.getDatainicio()));
        item.tvMes.setText(Datas.mesCurto(b.getDatainicio()));
        item.tvTitulo.setText(b.getAnimais().isEmpty() ? "Reserva #" + b.getId() : "Estadia de " + b.getNomes());
        int noites = b.getNoites();
        item.tvDatas.setText(Datas.diaCurto(b.getDatainicio()) + " a " + Datas.diaCurto(b.getDatafim())
                + " · " + noites + (noites == 1 ? " noite" : " noites"));
        item.tvNota.setText(nota);
        item.tvNota.setVisibility(nota == null ? View.GONE : View.VISIBLE);
        pintarEstado(item, b);
        // 0 = o hotel ainda não definiu o preço
        item.tvPreco.setText(b.getPreco() > 0 ? String.format(PT, "%.2f €", b.getPreco()) : "");
        item.getRoot().setOnClickListener(aoTocar);
    }

    private void pintarEstado(ItemHomeReservaBinding item, Booking b) {
        int fundo = R.color.pg_teal_soft;
        int texto = R.color.pg_teal_dark;
        String estado = b.getStatus() == null ? "" : b.getStatus();
        switch (estado) {
            case "pendente":
                fundo = R.color.pg_aviso_fundo;
                texto = R.color.pg_aviso;
                break;
            case "rejeitada":
            case "cancelada":
                fundo = R.color.pg_perigo_fundo;
                texto = R.color.pg_perigo;
                break;
            default:
                break;
        }
        item.tvEstado.setText(b.getStatusLabel());
        item.tvEstado.setBackgroundTintList(ColorStateList.valueOf(cor(fundo)));
        item.tvEstado.setTextColor(cor(texto));
    }

    private void mostrarAnimais() {
        binding.animais.removeAllViews();
        binding.tvVerAnimais.setVisibility(animais.isEmpty() ? View.GONE : View.VISIBLE);
        for (Animal animal : animais) {
            ItemHomeAnimalBinding item = ItemHomeAnimalBinding.inflate(getLayoutInflater(), binding.animais, true);
            item.tvNome.setText(animal.getNome());
            Medalha.pintar(item.tvInicial, animal.getNome(), animal.getEspecie());
            if (animal.getFotoUrl() != null) {
                item.ivFoto.setVisibility(View.VISIBLE);
                ApiClient.getInstance(requireContext()).carregarImagem(animal.getFotoUrl(), item.ivFoto);
            }
            item.getRoot().setOnClickListener(v -> abrirAnimal(animal));
        }
        ItemHomeAnimalBinding novo = ItemHomeAnimalBinding.inflate(getLayoutInflater(), binding.animais, true);
        novo.tvInicial.setVisibility(View.GONE);
        novo.vFuro.setVisibility(View.GONE);
        novo.ivMais.setVisibility(View.VISIBLE);
        novo.tvNome.setText("Adicionar");
        novo.tvNome.setTextColor(cor(R.color.pg_teal_text));
        novo.getRoot().setContentDescription("Adicionar animal");
        novo.getRoot().setOnClickListener(v -> abrirAnimal(null));
    }

    private void mostrarNovidades() {
        binding.novidades.removeAllViews();
        // null: o pedido falhou, e dizer "sem novidades" podia ser mentira
        binding.secNovidades.setVisibility(notificacoes == null ? View.GONE : View.VISIBLE);
        if (notificacoes == null) {
            return;
        }
        binding.tvSemNovidades.setVisibility(notificacoes.isEmpty() ? View.VISIBLE : View.GONE);
        for (Notificacao n : notificacoes.subList(0, Math.min(MAX_NOVIDADES, notificacoes.size()))) {
            ItemHomeNovidadeBinding item = ItemHomeNovidadeBinding.inflate(getLayoutInflater(), binding.novidades, true);
            item.vPorLer.setVisibility(n.isLida() ? View.INVISIBLE : View.VISIBLE);
            item.tvTitulo.setText(n.getTitulo());
            item.tvTexto.setText(n.getTexto());
            item.tvQuando.setText(Datas.quando(n.getData()));
            item.linha.setContentDescription((n.isLida() ? "" : "Por ler: ") + n.getTitulo() + ". " + n.getTexto());
            item.linha.setOnClickListener(v -> abrirNovidade(n));
        }
    }

    // ---- Para onde se vai ----

    private void abrirAba(int idItem) {
        ((MainActivity) requireActivity()).abrirAba(idItem);
    }

    private void abrirHistorico() {
        getParentFragmentManager().setFragmentResult(ReservasFragment.PEDIDO_PASSADAS, Bundle.EMPTY);
        abrirAba(R.id.reservasFragment);
    }

    private void novaReserva() {
        abrirFormulario.launch(new Intent(requireContext(), ReservaFormActivity.class));
    }

    /** Abre a ficha do animal (null = animal novo). */
    private void abrirAnimal(@Nullable Animal animal) {
        Intent intent = new Intent(requireContext(), AnimalFormActivity.class);
        if (animal != null) {
            intent.putExtra(AnimalFormActivity.EXTRA_ANIMAL, animal.toJsonCompleto().toString());
        }
        abrirFormulario.launch(intent);
    }

    private void abrirNovidade(Notificacao n) {
        if (!n.isLida()) {
            ApiClient.getInstance(requireContext()).marcarNotificacaoLida(n.getId());
        }
        if (n.isMensagem()) {
            String titulo = null;
            if (conversas != null) {
                for (Conversa c : conversas) {
                    if (c.getId() == n.getRefId()) {
                        titulo = c.getTitulo();
                    }
                }
            }
            abrirConversa(n.getRefId(), titulo);
            return;
        }
        // ainda não há ecrã de detalhe da reserva: abre a lista onde ela está
        for (Booking b : passadas) {
            if (b.getId() == n.getRefId()) {
                abrirHistorico();
                return;
            }
        }
        abrirAba(R.id.reservasFragment);
    }

    private void abrirConversa(int id, @Nullable String titulo) {
        Intent intent = new Intent(requireContext(), ConversaActivity.class);
        intent.putExtra(ConversaActivity.EXTRA_ID, id);
        intent.putExtra(ConversaActivity.EXTRA_TITULO, titulo);
        startActivity(intent);
    }

    // ---- Ajudas ----

    /** A conversa da reserva, ou null se ainda não houver (ou se o pedido falhou). */
    @Nullable
    private Conversa conversaDa(Booking b) {
        if (conversas != null) {
            for (Conversa c : conversas) {
                if (c.getIdReserva() == b.getId()) {
                    return c;
                }
            }
        }
        return null;
    }

    private int cor(int id) {
        return ContextCompat.getColor(requireContext(), id);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
