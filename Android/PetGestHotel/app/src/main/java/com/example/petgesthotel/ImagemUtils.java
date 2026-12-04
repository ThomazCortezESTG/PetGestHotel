package com.example.petgesthotel;

import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/**
 * Funções de imagem partilhadas pelos ecrãs de login, registo e recuperar password.
 */
public final class ImagemUtils {

    private ImagemUtils() {
        // Só tem métodos estáticos: não é para criar objetos desta classe
    }

    /**
     * Recorta a foto à volta de um ponto de foco (normalmente a cara do animal).
     * A altura da foto muda de telemóvel para telemóvel (e quando o teclado abre),
     * por isso o recorte é recalculado sempre que o tamanho da ImageView muda.
     * A ImageView tem de ter android:scaleType="matrix".
     *
     * @param focoX posição horizontal da cara na imagem, de 0 (esquerda) a 1 (direita)
     * @param focoY posição vertical da cara na imagem, de 0 (topo) a 1 (fundo)
     */
    public static void recortarComFoco(ImageView imageView, float focoX, float focoY) {
        imageView.addOnLayoutChangeListener(
                (v, l, t, r, b, oldL, oldT, oldR, oldB) -> aplicarRecorte(imageView, focoX, focoY)
        );
    }

    /**
     * Faz o mesmo que scaleType="centerCrop" (a imagem enche a área toda, sem deformar),
     * mas em vez de mostrar o centro da imagem, mostra a zona à volta do ponto de foco.
     * - Ecrã alto (sobra área): a imagem cabe quase toda e o foco fica onde calhar.
     * - Ecrã baixo (pouca área): a cara fica no meio da área visível, em vez de se
     *   ver só o fundo e as orelhas.
     */
    private static void aplicarRecorte(ImageView imageView, float focoX, float focoY) {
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
        float larguraFinal = larguraImagem * escala;
        float alturaFinal = alturaImagem * escala;

        // Deslocar a imagem para o ponto de foco ficar no centro da view...
        float dx = larguraView / 2f - focoX * larguraFinal;
        float dy = alturaView / 2f - focoY * alturaFinal;

        // ...sem nunca deixar aparecer espaço vazio nas margens:
        // dx/dy têm de ficar entre (tamanho da view - tamanho da imagem) e 0
        dx = limitar(dx, larguraView - larguraFinal, 0);
        dy = limitar(dy, alturaView - alturaFinal, 0);

        Matrix matriz = new Matrix();
        matriz.setScale(escala, escala);
        matriz.postTranslate(dx, dy);
        imageView.setImageMatrix(matriz);
    }

    private static float limitar(float valor, float minimo, float maximo) {
        return Math.max(minimo, Math.min(maximo, valor));
    }
}
