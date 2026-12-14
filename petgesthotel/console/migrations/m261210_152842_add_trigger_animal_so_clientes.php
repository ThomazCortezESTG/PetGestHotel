<?php

use yii\db\Migration;

class m261210_152842_add_trigger_animal_so_clientes extends Migration
{
    /**
     * {@inheritdoc}
     */
    public function safeUp()
    {
        // auth_assignment.user_id é varchar: compara-se como número, para não haver
        // conflito de collations (utf8mb3_unicode_ci vs utf8mb3_general_ci da ligação)
        foreach (['INSERT' => 'bi', 'UPDATE' => 'bu'] as $evento => $sufixo) {
            $this->execute("
                CREATE TRIGGER trg_animal_{$sufixo}_so_clientes
                BEFORE {$evento} ON animal
                FOR EACH ROW
                BEGIN
                    IF NOT EXISTS (
                        SELECT 1 FROM auth_assignment
                        WHERE CAST(user_id AS UNSIGNED) = NEW.id_user AND item_name = 'cliente'
                    ) OR EXISTS (
                        SELECT 1 FROM auth_assignment
                        WHERE CAST(user_id AS UNSIGNED) = NEW.id_user AND item_name IN ('admin', 'colaborador')
                    ) THEN
                        SIGNAL SQLSTATE '45000'
                            SET MESSAGE_TEXT = 'Só um cliente pode ser dono de um animal.';
                    END IF;
                END
            ");
        }
    }

    /**
     * {@inheritdoc}
     */
    public function safeDown()
    {
        $this->execute('DROP TRIGGER IF EXISTS trg_animal_bi_so_clientes');
        $this->execute('DROP TRIGGER IF EXISTS trg_animal_bu_so_clientes');
    }

    /*
    // Use up()/down() to run migration code without a transaction.
    public function up()
    {

    }

    public function down()
    {
        echo "m261210_152842_add_trigger_animal_so_clientes cannot be reverted.\n";

        return false;
    }
    */
}
