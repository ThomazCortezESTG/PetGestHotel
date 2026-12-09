package com.example.petgesthotel;

import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;

import androidx.core.content.FileProvider;

import com.example.petgesthotel.api.Ficheiro;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ficheiros escolhidos pelo utilizador (galeria, câmara ou outra app) e ficheiros descarregados.
 *
 * As imagens são sempre reduzidas e gravadas em JPEG antes de seguir para a API: uma foto do
 * telemóvel tem vários MB (e às vezes é HEIC), o servidor aceita no máximo 2 a 5 MB e de qualquer
 * forma reduz a imagem. A rotação que a câmara só guarda no EXIF é aplicada aqui, porque o
 * JPEG novo já não leva o EXIF. Os PDFs seguem tal como estão.
 */
final class Ficheiros {

    /** Lado máximo de uma fotografia (o servidor ainda a reduz para 512/640 px). */
    static final int LADO_FOTO = 1280;
    /** Lado máximo de um documento em imagem: o boletim tem de continuar legível. */
    static final int LADO_DOCUMENTO = 2400;
    /** Igual ao limite do site (PetStorage): 5 MB por ficheiro. */
    static final long MAX_BYTES = 5L * 1024 * 1024;

    static final String PDF = "application/pdf";

    interface Pronto {
        void onPronto(Ficheiro ficheiro);

        void onErro(String mensagem);
    }

    interface Miniatura {
        void onPronta(Bitmap imagem);
    }

    /** Ler e reduzir imagens demora: fora da thread principal, um de cada vez. */
    private static final ExecutorService TRABALHO = Executors.newSingleThreadExecutor();
    private static final Handler PRINCIPAL = new Handler(Looper.getMainLooper());

    private Ficheiros() {
    }

    /** Prepara o ficheiro para enviar. Imagens: reduzidas a ladoMaximo px; PDFs: como estão. */
    static void preparar(Context context, Uri uri, int ladoMaximo, Pronto pronto) {
        Context app = context.getApplicationContext();
        TRABALHO.execute(() -> {
            try {
                Ficheiro ficheiro = ler(app, uri, ladoMaximo);
                PRINCIPAL.post(() -> pronto.onPronto(ficheiro));
            } catch (ErroFicheiro e) {
                PRINCIPAL.post(() -> pronto.onErro(e.getMessage()));
            } catch (IOException | RuntimeException | OutOfMemoryError e) {
                PRINCIPAL.post(() -> pronto.onErro("Não foi possível ler este ficheiro. Escolha outro."));
            }
        });
    }

    /** Pré-visualização de uma imagem ainda por enviar (quadrada, centrada). Sem imagem: não chama. */
    static void miniatura(Context context, Uri uri, int lado, Miniatura pronta) {
        Context app = context.getApplicationContext();
        TRABALHO.execute(() -> {
            try {
                Bitmap imagem = lerImagem(app, uri, lado);
                if (imagem != null) {
                    PRINCIPAL.post(() -> pronta.onPronta(imagem));
                }
            } catch (IOException | RuntimeException | OutOfMemoryError ignorado) {
                // fica a medalha com a inicial
            }
        });
    }

    private static Ficheiro ler(Context context, Uri uri, int ladoMaximo) throws IOException, ErroFicheiro {
        String mime = mime(context, uri);
        String nome = nome(context, uri);
        if (PDF.equals(mime)) {
            return new Ficheiro(nome, PDF, lerTudo(context, uri));
        }
        if (mime == null || !mime.startsWith("image/")) {
            throw new ErroFicheiro("Use um PDF ou uma imagem.");
        }
        Bitmap imagem = lerImagem(context, uri, ladoMaximo);
        if (imagem == null) {
            throw new ErroFicheiro("Não foi possível ler esta imagem. Escolha outra.");
        }
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        imagem.compress(Bitmap.CompressFormat.JPEG, 88, saida);
        imagem.recycle();
        String base = nome.contains(".") ? nome.substring(0, nome.lastIndexOf('.')) : nome;
        return new Ficheiro(base + ".jpg", "image/jpeg", saida.toByteArray());
    }

    private static byte[] lerTudo(Context context, Uri uri) throws IOException, ErroFicheiro {
        try (InputStream entrada = abrir(context, uri)) {
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            byte[] bloco = new byte[16 * 1024];
            int lidos;
            while ((lidos = entrada.read(bloco)) != -1) {
                saida.write(bloco, 0, lidos);
                if (saida.size() > MAX_BYTES) {
                    throw new ErroFicheiro("Este PDF é maior do que 5 MB.");
                }
            }
            return saida.toByteArray();
        }
    }

    /** Imagem reduzida para caber em ladoMaximo, já direita. null se não for uma imagem. */
    private static Bitmap lerImagem(Context context, Uri uri, int ladoMaximo) throws IOException {
        BitmapFactory.Options medidas = new BitmapFactory.Options();
        medidas.inJustDecodeBounds = true;
        try (InputStream entrada = abrir(context, uri)) {
            BitmapFactory.decodeStream(entrada, null, medidas);
        }
        if (medidas.outWidth <= 0 || medidas.outHeight <= 0) {
            return null;
        }

        // primeiro uma redução barata (potências de 2), depois o tamanho certo
        BitmapFactory.Options opcoes = new BitmapFactory.Options();
        opcoes.inSampleSize = 1;
        while (Math.max(medidas.outWidth, medidas.outHeight) / (opcoes.inSampleSize * 2) >= ladoMaximo) {
            opcoes.inSampleSize *= 2;
        }
        Bitmap imagem;
        try (InputStream entrada = abrir(context, uri)) {
            imagem = BitmapFactory.decodeStream(entrada, null, opcoes);
        }
        if (imagem == null) {
            return null;
        }

        Matrix matriz = new Matrix();
        float escala = Math.min(1f, (float) ladoMaximo / Math.max(imagem.getWidth(), imagem.getHeight()));
        matriz.postScale(escala, escala);
        matriz.postRotate(rotacao(context, uri));
        Bitmap final_ = Bitmap.createBitmap(imagem, 0, 0, imagem.getWidth(), imagem.getHeight(), matriz, true);
        if (final_ != imagem) {
            imagem.recycle();
        }
        return final_;
    }

    private static int rotacao(Context context, Uri uri) {
        try (InputStream entrada = abrir(context, uri)) {
            int orientacao = new ExifInterface(entrada)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientacao) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    private static InputStream abrir(Context context, Uri uri) throws IOException {
        InputStream entrada = context.getContentResolver().openInputStream(uri);
        if (entrada == null) {
            throw new IOException("sem acesso a " + uri);
        }
        return entrada;
    }

    static String mime(Context context, Uri uri) {
        ContentResolver resolver = context.getContentResolver();
        String mime = resolver.getType(uri);
        if (mime == null && uri.getPath() != null) {
            String caminho = uri.getPath().toLowerCase();
            mime = caminho.endsWith(".pdf") ? PDF : caminho.endsWith(".jpg") ? "image/jpeg" : null;
        }
        return mime;
    }

    /** Nome que o utilizador vê na outra app (ex.: "boletim.pdf"). */
    static String nome(Context context, Uri uri) {
        try (Cursor cursor = context.getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getString(0);
            }
        } catch (RuntimeException ignorado) {
            // alguns fornecedores não respondem a query: usa o fim do caminho
        }
        String ultimo = uri.getLastPathSegment();
        return ultimo == null || ultimo.isEmpty() ? "documento" : ultimo;
    }

    // ---- Câmara e abrir noutra app (FileProvider, ver res/xml/ficheiros_paths.xml) ----

    private static String autoridade(Context context) {
        return context.getPackageName() + ".ficheiros";
    }

    /**
     * Onde a câmara grava a fotografia tirada (pasta de cache da app). O nome é o que aparece
     * na lista de documentos e no site, por isso fica legível: "boletim_2026-12-09_13-36.jpg".
     */
    static Uri novaFotoCamera(Context context, String prefixo) {
        File pasta = new File(context.getCacheDir(), "camera");
        //noinspection ResultOfMethodCallIgnored
        pasta.mkdirs();
        String quando = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(new Date());
        File foto = new File(pasta, prefixo + "_" + quando + ".jpg");
        return FileProvider.getUriForFile(context, autoridade(context), foto);
    }

    /** Grava um documento descarregado na cache, para o abrir noutra app. */
    static Uri guardarDescarregado(Context context, String nome, byte[] dados) throws IOException {
        File pasta = new File(context.getCacheDir(), "documentos");
        //noinspection ResultOfMethodCallIgnored
        pasta.mkdirs();
        File ficheiro = new File(pasta, nome.replaceAll("[\\\\/:*?\"<>|]", "_"));
        try (FileOutputStream saida = new FileOutputStream(ficheiro)) {
            saida.write(dados);
        }
        return FileProvider.getUriForFile(context, autoridade(context), ficheiro);
    }

    /** Abre o ficheiro no visualizador do telemóvel. false se não houver nenhuma app para ele. */
    static boolean abrirNoutraApp(Context context, Uri uri, String mime) {
        Intent ver = new Intent(Intent.ACTION_VIEW);
        ver.setDataAndType(uri, mime);
        ver.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            context.startActivity(ver);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }

    /** Erro com uma mensagem para o utilizador. */
    private static final class ErroFicheiro extends Exception {
        ErroFicheiro(String mensagem) {
            super(mensagem);
        }
    }
}
