<?php

declare(strict_types=1);

use yii\db\Migration;

/**
 * Pagamento online (Stripe Checkout): guarda na reserva a última sessão de pagamento criada.
 *
 * Serve para confirmar o pagamento mesmo que o cliente feche o separador antes de voltar ao site
 * (ao abrir a reserva, pergunta-se ao Stripe se essa sessão foi paga) e para reaproveitar uma sessão
 * ainda aberta em vez de criar outra (evita pagar duas vezes).
 */
class m261130_150000_add_stripe_session_to_booking extends Migration
{
    public function safeUp(): void
    {
        $this->addColumn('{{%booking}}', 'stripe_session_id', $this->string(255)->null());
    }

    public function safeDown(): void
    {
        $this->dropColumn('{{%booking}}', 'stripe_session_id');
    }
}
