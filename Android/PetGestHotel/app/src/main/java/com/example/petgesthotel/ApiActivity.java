package com.example.petgesthotel;

import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.petgesthotel.api.ApiErro;

/**
 * Base dos ecrãs que fazem pedidos à API.
 *
 * No Android 17 (API 37) em diante, uma app só pode ligar-se a endereços da rede local
 * (o WAMP no PC: 10.0.2.2 no emulador, 192.168.x.x num telemóvel) se o utilizador
 * autorizar a permissão ACCESS_LOCAL_NETWORK. Sem ela o pedido fica pendurado até dar timeout.
 * Por isso, antes do primeiro pedido, pedimos a permissão e só depois fazemos o pedido.
 */
public abstract class ApiActivity extends AppCompatActivity {

    private static final String PERMISSAO_REDE_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK";
    /** Android 17 */
    private static final int API_REDE_LOCAL = 37;

    /** Pedido à espera da resposta do utilizador ao diálogo da permissão. */
    private Runnable pedidoPendente;

    // Tem de ser registado quando a Activity é criada (não pode ser dentro de um clique)
    private final ActivityResultLauncher<String> pedirPermissao =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedida -> {
                Runnable pedido = pedidoPendente;
                pedidoPendente = null;
                // mesmo recusada, tenta: se o servidor não estiver na rede local funciona,
                // e se estiver o erro explica o que falta (ver mensagemDeErro)
                if (pedido != null) {
                    pedido.run();
                }
            });

    /** Faz o pedido à API, pedindo antes a permissão de rede local se ainda faltar. */
    protected void comAcessoRedeLocal(Runnable pedido) {
        if (faltaPermissaoRedeLocal()) {
            pedidoPendente = pedido;
            pedirPermissao.launch(PERMISSAO_REDE_LOCAL);
        } else {
            pedido.run();
        }
    }

    /** Mensagem para mostrar quando um pedido falha. */
    protected String mensagemDeErro(ApiErro erro) {
        if (erro.status == 0 && faltaPermissaoRedeLocal()) {
            return "Sem autorização para aceder à rede local, a app não chega ao servidor. "
                    + "Autorize em Definições > Apps > PetGestHotel > Autorizações.";
        }
        return erro.mensagem;
    }

    private boolean faltaPermissaoRedeLocal() {
        return Build.VERSION.SDK_INT >= API_REDE_LOCAL
                && ContextCompat.checkSelfPermission(this, PERMISSAO_REDE_LOCAL)
                != PackageManager.PERMISSION_GRANTED;
    }
}
