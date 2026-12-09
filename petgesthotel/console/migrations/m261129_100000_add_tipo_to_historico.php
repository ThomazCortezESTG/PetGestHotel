<?php

declare(strict_types=1);

use yii\db\Migration;

/**
 * Diário da estadia: cada linha do histórico passa a ter um tipo (refeição, passeio, banho...)
 * e quem a registou. A descrição passa a ser só uma nota opcional.
 */
class m261129_100000_add_tipo_to_historico extends Migration
{
    public function safeUp(): void
    {
        $this->addColumn('{{%historico}}', 'tipo', $this->string(20)->notNull()->defaultValue('outro')->after('id'));
        $this->addColumn('{{%historico}}', 'id_colaborador', $this->integer()->null()->after('id_booking_animal'));
        $this->alterColumn('{{%historico}}', 'descricao', $this->string(255)->null());

        $this->createIndex('idx-historico-animal-data', '{{%historico}}', ['id_booking_animal', 'data_hora']);
        $this->addForeignKey('fk-historico-id_colaborador', '{{%historico}}', 'id_colaborador', '{{%user}}', 'id', 'SET NULL', 'CASCADE');
    }

    public function safeDown(): void
    {
        $this->dropForeignKey('fk-historico-id_colaborador', '{{%historico}}');
        $this->dropIndex('idx-historico-animal-data', '{{%historico}}');
        $this->update('{{%historico}}', ['descricao' => ''], ['descricao' => null]);
        $this->alterColumn('{{%historico}}', 'descricao', $this->string(255)->notNull());
        $this->dropColumn('{{%historico}}', 'id_colaborador');
        $this->dropColumn('{{%historico}}', 'tipo');
    }
}
