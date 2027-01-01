<?php


namespace common\tests\Unit\models;

use common\tests\Support\UnitTester;
use Codeception\Test\Unit;
use common\models\Animal;
use common\models\Raca;

class AnimalTest extends \Codeception\Test\Unit
{

    protected UnitTester $tester;

    protected function _before()
    {
    }

    public function testCamposObrigatorios()
    {
        $animal = new Animal();
        $this->assertFalse($animal->validate());

        $this->assertArrayHasKey('nome', $animal->errors);
        $this->assertArrayHasKey('id_raca_principal', $animal->errors);
    }

    public function testValidacaoEstruturalERegras()
    {
        $raca = Raca::find()->one();
        $racaId = $raca ? $raca->id : 1;

        $animal = new Animal([
            'nome' => 'Ab', // menos de 3 caracteres
            'data' => date('Y-m-d', strtotime('+1 day')), // data futura
            'id_raca_principal' => $racaId,
            'id_raca_secundaria' => $racaId, // igual à principal
        ]);

        $this->assertFalse($animal->validate(['nome', 'data', 'id_raca_secundaria']));
        $this->assertArrayHasKey('nome', $animal->errors);
        $this->assertArrayHasKey('data', $animal->errors);
        $this->assertArrayHasKey('id_raca_secundaria', $animal->errors);
    }

    public function testAnimalValido()
    {
        $raca = Raca::find()->one();
        $this->assertNotNull($raca, 'A tabela raca precisa de ter pelo menos 1 registo na BD de testes.');

        $animal = new Animal([
            'nome' => 'Bobby',
            'id_raca_principal' => $raca->id,
            'data' => '',
            'vacinas' => '',
            'observacoes' => '',
            'id_raca_secundaria' => '',
        ]);

        $this->assertTrue($animal->validate(), json_encode($animal->errors));
        $this->assertNull($animal->data);
        $this->assertNull($animal->vacinas);
        $this->assertNull($animal->observacoes);
        $this->assertNull($animal->id_raca_secundaria);
    }
}
