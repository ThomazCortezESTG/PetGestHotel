package com.example.petgesthotel;

import android.graphics.Paint;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.databinding.ActivityResetpasswordBinding;

public class ResetPasswordActivity extends AppCompatActivity {

    private ActivityResetpasswordBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityResetpasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Foto do furão: recorte à volta da cara (67% da largura, 55% da altura da imagem)
        ImagemUtils.recortarComFoco(binding.imageView, 0.67f, 0.55f);

        binding.tvVoltar.setPaintFlags(binding.tvVoltar.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        // "Quero voltar ao Login": fecha este ecrã e volta ao login que está por baixo
        binding.tvVoltar.setOnClickListener(v -> finish());

        // TODO: chamar a API de recuperação de password quando estiver ligada
    }
}
