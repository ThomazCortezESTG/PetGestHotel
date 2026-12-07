<?php

declare(strict_types=1);

namespace backend\modules\api\models;

use common\models\User;
use frontend\models\SignupForm;
use Yii;

/**
 * Registo pela app móvel (POST api/auth/register).
 *
 * Usa as mesmas regras do registo do site (SignupForm: nome de utilizador e e-mail únicos,
 * password com o mínimo de user.passwordMinLength, password_repeat igual), mas a conta
 * fica logo ativa, sem e-mail de confirmação, para a app poder entrar logo a seguir.
 */
class RegisterForm extends SignupForm
{
    /**
     * Cria a conta (papel "cliente") e devolve o utilizador, ou null se os dados forem inválidos
     * (os erros ficam em getErrors()).
     */
    public function register(): ?User
    {
        if (!$this->validate()) {
            return null;
        }

        $transaction = Yii::$app->db->beginTransaction();
        try {
            $user = new User();
            $user->username = $this->username;
            $user->email = $this->email;
            $user->status = User::STATUS_ACTIVE;
            $user->setPassword($this->password);
            $user->generateAuthKey();
            $user->generateAccessToken();
            $user->save(false);

            $auth = Yii::$app->authManager;
            $auth->assign($auth->getRole('cliente'), $user->id);

            $transaction->commit();
            return $user;
        } catch (\Throwable $e) {
            $transaction->rollBack();
            throw $e;
        }
    }
}
