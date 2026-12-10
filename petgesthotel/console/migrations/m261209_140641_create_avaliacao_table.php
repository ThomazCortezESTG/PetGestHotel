<?php

use yii\db\Migration;

/**
 * Handles the creation of table `{{%avaliacao}}`.
 */
class m261209_140641_create_avaliacao_table extends Migration
{
    public function safeUp()
    {
        $this->createTable('{{%avaliacao}}', [
            'id' => $this->primaryKey(),
            'id_booking' => $this->integer()->notNull()->unique(),
            'id_user' => $this->integer()->notNull(),
            'classificacao' => $this->tinyInteger()->notNull(), // 1 a 5 estrelas
            'comentario' => $this->text()->null(),
            'visivel' => $this->boolean()->notNull()->defaultValue(true),
            'created_at' => $this->integer()->notNull(),
            'updated_at' => $this->integer()->notNull(),
        ]);

        $this->addForeignKey(
            'fk-avaliacao-id_booking',
            '{{%avaliacao}}',
            'id_booking',
            '{{%booking}}',
            'id',
            'CASCADE'
        );

        $this->addForeignKey(
            'fk-avaliacao-id_user',
            '{{%avaliacao}}',
            'id_user',
            '{{%user}}',
            'id',
            'CASCADE'
        );
    }

    public function safeDown()
    {
        $this->dropForeignKey('fk-avaliacao-id_user', '{{%avaliacao}}');
        $this->dropForeignKey('fk-avaliacao-id_booking', '{{%avaliacao}}');
        $this->dropTable('{{%avaliacao}}');
    }
}
