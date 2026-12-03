package com.example.petgesthotel;

import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;

import com.example.petgesthotel.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        binding.tvResetPassword.setPaintFlags(
                binding.tvResetPassword.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG
        );
        binding.tvResetPassword.setOnClickListener(v -> {
            Intent intent = new Intent(this, ResetPasswordActivity.class);
            startActivity(intent);
        });

        // A altura da foto muda de telemóvel para telemóvel: sempre que muda, recalcula o recorte
        binding.imageView.addOnLayoutChangeListener(
                (v, l, t, r, b, oldL, oldT, oldR, oldB) -> recortarTopoDireita(binding.imageView)
        );
    }

    /**
     * Faz o mesmo que scaleType="centerCrop" (a imagem enche a área toda, sem deformar),
     * mas encosta a imagem ao topo e à direita em vez de a centrar.
     * Assim, seja qual for o tamanho do ecrã, o que se corta é o fundo e o lado esquerdo
     * (patas e traseira), e a cabeça do borzoi fica sempre visível.
     */
    private static void recortarTopoDireita(ImageView imageView) {
        Drawable imagem = imageView.getDrawable();
        int larguraView = imageView.getWidth();
        int alturaView = imageView.getHeight();
        if (imagem == null || larguraView == 0 || alturaView == 0) {
            return;
        }

        float larguraImagem = imagem.getIntrinsicWidth();
        float alturaImagem = imagem.getIntrinsicHeight();

        // Escala mínima para a imagem cobrir a view toda na largura e na altura
        float escala = Math.max(larguraView / larguraImagem, alturaView / alturaImagem);

        Matrix matriz = new Matrix();
        matriz.setScale(escala, escala);
        // Encostar à direita (o que sobra na largura sai pela esquerda); y = 0 encosta ao topo
        matriz.postTranslate(larguraView - larguraImagem * escala, 0);
        imageView.setImageMatrix(matriz);
    }
}