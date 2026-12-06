<?php

use yii\db\Migration;

class m261204_140640_add_deleted_at_to_animal extends Migration
{
    /**
     * {@inheritdoc}
     */
    public function safeUp()
    {
        $this->addColumn(
            '{{%animal}}',
            'deleted_at',
            $this->dateTime()->null()->defaultValue(null)->after('id_raca_secundaria')
        );
        $this->createIndex('idx-animal-deleted_at', '{{%animal}}', 'deleted_at');
    }

    /**
     * {@inheritdoc}
     */
    public function safeDown()
    {
        $this->dropIndex('idx-animal-deleted_at', '{{%animal}}');
        $this->dropColumn('{{%animal}}', 'deleted_at');
    }

    /*
    // Use up()/down() to run migration code without a transaction.
    public function up()
    {

    }

    public function down()
    {
        echo "m261204_140640_add_deleted_at_to_animal cannot be reverted.\n";

        return false;
    }
    */
}
