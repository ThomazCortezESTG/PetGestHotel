package com.example.petgesthotel;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.petgesthotel.api.ApiClient;
import com.example.petgesthotel.api.ApiErro;
import com.example.petgesthotel.databinding.ActivityMainBinding;
import com.example.petgesthotel.modelo.Conversa;
import com.google.android.material.badge.BadgeDrawable;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // em baixo não: a barra de baixo já se afasta sozinha da barra do sistema,
            // e se o fizéssemos aqui também ficava uma faixa branca a dobrar
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        NavController navController = navHost.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // ao abrir a app (ou voltar a ela): quantas mensagens do hotel estão por ler
        ApiClient.getInstance(this).listarConversas(new ApiClient.Callback<List<Conversa>>() {
            @Override
            public void onSucesso(List<Conversa> conversas) {
                int total = 0;
                for (Conversa c : conversas) {
                    total += c.getNaoLidas();
                }
                mostrarMensagensNovas(total);
            }

            @Override
            public void onErro(ApiErro erro) {
                // fica o número que já lá estava
            }
        });
    }

    /** Muda de aba como se se tocasse na barra de baixo (ex.: "Ver todas" no Início). */
    public void abrirAba(int idItem) {
        binding.bottomNav.setSelectedItemId(idItem);
    }

    /** Número laranja no ícone "Mensagens" da barra de baixo (escondido quando é 0). */
    public void mostrarMensagensNovas(int quantas) {
        if (isDestroyed()) {
            return;
        }
        BadgeDrawable badge = binding.bottomNav.getOrCreateBadge(R.id.chatFragment);
        badge.setBackgroundColor(ContextCompat.getColor(this, R.color.pg_orange));
        badge.setBadgeTextColor(ContextCompat.getColor(this, R.color.pg_navy));
        badge.setMaxCharacterCount(3);
        badge.setNumber(quantas);
        badge.setVisible(quantas > 0);
        badge.setContentDescriptionQuantityStringsResource(R.plurals.mensagens_novas);
    }
}