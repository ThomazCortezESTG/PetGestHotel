package com.example.petgesthotel;

import android.graphics.Paint;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.petgesthotel.databinding.ActivityCreateAccountBinding;

public class CreateAccountActivity extends AppCompatActivity {

    private ActivityCreateAccountBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCreateAccountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Foto do gato: recorte à volta da cara (70% da largura, 50% da altura da imagem)
        ImagemUtils.recortarComFoco(binding.imageView, 0.70f, 0.50f);

        binding.tvVoltar.setPaintFlags(binding.tvVoltar.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        // "Já tenho conta": fecha este ecrã e volta ao login que já está aberto por baixo.
        // (Abrir um LoginActivity novo empilhava ecrãs repetidos e o botão "voltar" do
        // telemóvel ia passar por todos eles.)
        binding.tvVoltar.setOnClickListener(v -> finish());

        // TODO: chamar a API de registo quando estiver ligada
    }
}
