<?php


namespace common\tests\Unit\models;

use common\tests\Support\UnitTester;
use common\models\User;
use common\models\UserProfile;

class UserProfileTest extends \Codeception\Test\Unit
{

    protected UnitTester $tester;

    protected function _before()
    {
    }

    // tests
    public function testCamposObrigatorios()
    {
        $profile = new UserProfile();
        $this->assertFalse($profile->validate());

        $this->assertArrayHasKey('user_id', $profile->errors);
        $this->assertArrayHasKey('nome', $profile->errors);
        $this->assertArrayHasKey('telefone', $profile->errors);
    }

    /**
     * Caso 2: Regras de validação estrutural (formato, tamanho, idade mínima)
     */
    public function testValidacaoEstruturalCenarioCliente()
    {
        $profile = new UserProfile([
            'scenario' => UserProfile::SCENARIO_CLIENTE,
            'nome' => 'Jo', // menos de 3 caracteres
            'telefone' => '112345678', // não começa por 2, 3 ou 9
            'n_contribuinte' => '12345', // menos de 9 algarismos
            'data_nascimento' => date('Y-m-d', strtotime('-15 years')), // menor de 18
        ]);

        $this->assertFalse($profile->validate(['nome', 'telefone', 'n_contribuinte', 'data_nascimento']));
        $this->assertArrayHasKey('nome', $profile->errors);
        $this->assertArrayHasKey('telefone', $profile->errors);
        $this->assertArrayHasKey('n_contribuinte', $profile->errors);
        $this->assertArrayHasKey('data_nascimento', $profile->errors);
    }

    /**
     * Caso 3: Persistência do Active Record (save + leitura na BD)
     */
    public function testPersistenciaActiveRecord()
    {
        $user = new User([
            'username' => 'teste_unit_' . time(),
            'email' => 'teste_unit_' . time() . '@exemplo.pt',
            'status' => User::STATUS_ACTIVE,
        ]);
        $user->setPassword('senha123');
        $user->generateAuthKey();
        $this->assertTrue($user->save(false));

        $profile = new UserProfile([
            'scenario' => UserProfile::SCENARIO_CLIENTE,
            'user_id' => $user->id,
            'nome' => '  João Teste  ',
            'telefone' => '912 345 678',
            'morada' => 'Rua de Teste, 10',
        ]);

        $this->assertTrue($profile->save(), json_encode($profile->errors));

        $gravado = UserProfile::findOne(['user_id' => $user->id]);
        $this->assertNotNull($gravado);
        $this->assertSame('João Teste', $gravado->nome);
        $this->assertSame('912345678', $gravado->telefone);
    }
}
