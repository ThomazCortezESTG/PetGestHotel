<?php

declare(strict_types=1);

use yii\db\Migration;

/**
 * Deixa vazios os campos opcionais do perfil (morada, NIF, data de nascimento...).
 *
 * Nalgumas bases de dados (ex.: a do servidor) a tabela user_profile foi criada à mão antes da
 * migração m261117_120000, que por isso não fez nada, e ficou com colunas NOT NULL. O site trata
 * esses campos como opcionais, e um perfil sem morada dava erro 500:
 * "Integrity constraint violation: 1048 Column 'morada' cannot be null".
 *
 * Só mexe nas colunas que hoje não aceitam NULL e mantém o tipo de cada uma (ex.: varchar(255)).
 */
class m261210_160000_make_user_profile_fields_nullable extends Migration
{
    /** Todos opcionais na base de dados: o "obrigatório" (nome, telefone) é validado pelo UserProfile. */
    private const COLUNAS = ['nome', 'data_nascimento', 'morada', 'telefone', 'n_contribuinte', 'avatar'];

    public function safeUp(): bool
    {
        $schema = $this->db->getTableSchema('{{%user_profile}}', true);
        if ($schema === null) {
            echo "    > tabela user_profile não existe: nada a fazer\n";
            return true;
        }

        $mudou = false;
        foreach (self::COLUNAS as $nome) {
            $coluna = $schema->getColumn($nome);
            if ($coluna === null || $coluna->allowNull) {
                continue;
            }
            // dbType já traz o tamanho (ex.: "varchar(255)"), por isso nada é cortado
            $this->alterColumn('{{%user_profile}}', $nome, $coluna->dbType . ' NULL DEFAULT NULL');
            $mudou = true;
        }
        if (!$mudou) {
            echo "    > as colunas do perfil já aceitam valores vazios: nada a fazer\n";
        }
        return true;
    }

    public function safeDown(): bool
    {
        // não volta a pôr NOT NULL: partia os perfis já guardados sem morada, NIF, etc.
        return true;
    }
}
