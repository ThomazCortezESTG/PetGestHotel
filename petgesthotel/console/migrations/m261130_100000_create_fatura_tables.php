<?php

declare(strict_types=1);

use yii\db\Migration;

/**
 * Faturas (faturas-recibo): uma por reserva, emitida quando a reserva é paga.
 *
 * Os dados do cliente e os preços são copiados para a fatura no momento da emissão: se o cliente
 * mudar a morada ou o hotel mudar os preços dos quartos, as faturas antigas ficam como foram emitidas.
 *
 * Numeração: série + ano + número sequencial (FR 2026/1, FR 2026/2...), única.
 */
class m261130_100000_create_fatura_tables extends Migration
{
    public function safeUp(): void
    {
        // InnoDB explícito: o MySQL do WAMP cria MyISAM por omissão (sem transações nem chaves estrangeiras)
        $opcoes = $this->db->driverName === 'mysql' ? 'CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci ENGINE=InnoDB' : null;

        $this->createTable('{{%fatura}}', [
            'id' => $this->primaryKey(),
            'serie' => $this->string(5)->notNull()->defaultValue('FR'),
            'ano' => $this->smallInteger()->notNull(),
            'numero' => $this->integer()->notNull(),
            'id_booking' => $this->integer()->notNull(),
            'id_user' => $this->integer()->notNull(),
            'data_emissao' => $this->dateTime()->notNull(),
            // cópia dos dados do cliente na altura da emissão
            'cliente_nome' => $this->string(255)->notNull(),
            'cliente_email' => $this->string(255)->null(),
            'cliente_nif' => $this->string(20)->null(),
            'cliente_morada' => $this->string(255)->null(),
            // valores (os preços do hotel já incluem IVA)
            'subtotal' => $this->decimal(10, 2)->notNull(),
            'taxa_iva' => $this->decimal(5, 2)->notNull(),
            'valor_iva' => $this->decimal(10, 2)->notNull(),
            'total' => $this->decimal(10, 2)->notNull(),
            // pagamento
            'metodo_pagamento' => $this->string(20)->notNull(),
            'referencia_pagamento' => $this->string(255)->null(),
            'emitida_por' => $this->integer()->null(),
        ], $opcoes);
        $this->createIndex('ux-fatura-numero', '{{%fatura}}', ['serie', 'ano', 'numero'], true);
        $this->createIndex('ux-fatura-booking', '{{%fatura}}', 'id_booking', true);
        $this->createIndex('idx-fatura-user', '{{%fatura}}', 'id_user');
        // uma reserva com fatura não pode ser apagada
        $this->addForeignKey('fk-fatura-id_booking', '{{%fatura}}', 'id_booking', '{{%booking}}', 'id', 'RESTRICT', 'CASCADE');
        $this->addForeignKey('fk-fatura-id_user', '{{%fatura}}', 'id_user', '{{%user}}', 'id', 'RESTRICT', 'CASCADE');
        $this->addForeignKey('fk-fatura-emitida_por', '{{%fatura}}', 'emitida_por', '{{%user}}', 'id', 'SET NULL', 'CASCADE');

        $this->createTable('{{%fatura_linha}}', [
            'id' => $this->primaryKey(),
            'id_fatura' => $this->integer()->notNull(),
            'descricao' => $this->string(255)->notNull(),
            'quantidade' => $this->integer()->notNull()->defaultValue(1),
            'preco_unitario' => $this->decimal(10, 2)->notNull(),
            'total' => $this->decimal(10, 2)->notNull(),
        ], $opcoes);
        $this->addForeignKey('fk-fatura_linha-id_fatura', '{{%fatura_linha}}', 'id_fatura', '{{%fatura}}', 'id', 'CASCADE', 'CASCADE');
    }

    public function safeDown(): void
    {
        $this->dropTable('{{%fatura_linha}}');
        $this->dropTable('{{%fatura}}');
    }
}
