<?php

namespace frontend\tests\Functional;

use common\models\Animal;
use common\models\Raca;
use common\models\User;
use frontend\tests\Support\FunctionalTester;
use Yii;

class PetCreateCest
{
    private function criarClienteAutenticado(FunctionalTester $I): User
    {
        $user = new User([
            'username' => 'cliente_func_' . uniqid(),
            'email' => 'cliente_func_' . uniqid() . '@exemplo.pt',
            'status' => User::STATUS_ACTIVE,
        ]);
        $user->setPassword('senha123');
        $user->generateAuthKey();
        $user->save(false);

        $auth = Yii::$app->authManager;
        if ($auth && !$auth->getAssignment('cliente', $user->id)) {
            if ($role = $auth->getRole('cliente')) {
                $auth->assign($role, $user->id);
            }
        }

        $I->amLoggedInAs($user);
        return $user;
    }

    public function criarAnimalComSucesso(FunctionalTester $I)
    {
        $user = $this->criarClienteAutenticado($I);

        $raca = Raca::find()->one();
        $I->assertNotNull($raca, 'A tabela raca precisa de ter pelo menos 1 registo na BD de testes.');

        $I->amOnRoute('pet/create');
        $I->seeElement('#form-pet');

        $I->submitForm('#form-pet', [
            'Animal[nome]' => 'Bolinha Teste',
            'Animal[data]' => date('Y-m-d', strtotime('-2 years')),
            'Animal[id_raca_principal]' => $raca->id,
            'Animal[vacinas]' => 'Raiva em dia',
            'Animal[observacoes]' => 'Muito dócil',
        ]);

        $I->seeRecord(Animal::class, [
            'nome' => 'Bolinha Teste',
            'id_user' => $user->id,
            'id_raca_principal' => $raca->id,
        ]);

        $I->see('Bolinha Teste');
    }

    public function validarCamposObrigatorios(FunctionalTester $I)
    {
        $this->criarClienteAutenticado($I);

        $I->amOnRoute('pet/create');
        $I->submitForm('#form-pet', [
            'Animal[nome]' => '',
            'Animal[id_raca_principal]' => '',
        ]);

        // Mantém-se no formulário com erros de validação em português
        $I->seeElement('#form-pet');
        $I->seeValidationError('“Nome” não pode ficar em branco.');
        $I->seeValidationError('“Raça principal” não pode ficar em branco.');
    }
}