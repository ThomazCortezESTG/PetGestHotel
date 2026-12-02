<?php

namespace backend\models;

use yii\base\Model;
use yii\data\ActiveDataProvider;
use common\models\User;

/**
 * UserSearch represents the model behind the search form of `common\models\User`.
 */
class UserSearch extends User
{
    public $nome;
    public $n_contribuinte;
    public $role;

    /**
     * {@inheritdoc}
     */
    public function rules(): array
    {
        return [
            [['id', 'status', 'created_at', 'updated_at'], 'integer'],
            [['username', 'auth_key', 'password_hash', 'password_reset_token', 'email', 'verification_token', 'nome', 'n_contribuinte', 'role'], 'safe'],
        ];
    }

    /**
     * {@inheritdoc}
     */
    public function scenarios()
    {
        // bypass scenarios() implementation in the parent class
        return Model::scenarios();
    }

    /**
     * Creates data provider instance with search query applied
     *
     * @param array $params
     * @param string|null $formName Form name to be used into `->load()` method.
     *
     * @return ActiveDataProvider
     */
    public function search($params, $formName = null)
    {
        $userTable = User::tableName();

        $query = User::find();
        $query->andWhere(['!=', $userTable . '.status', 0]);
        $query->orderBy([$userTable . '.id' => SORT_DESC]);
        $query->joinWith(['userProfile']);
        $query->leftJoin('auth_assignment', 'auth_assignment.user_id = ' . $userTable . '.id');

        // add conditions that should always apply here

        $dataProvider = new ActiveDataProvider([
            'query' => $query,
        ]);

        $this->load($params, $formName);

        if (!$this->validate()) {
            // uncomment the following line if you do not want to return any records when validation fails
            // $query->where('0=1');
            return $dataProvider;
        }

        // grid filtering conditions
        $query->andFilterWhere([
            $userTable . '.id' => $this->id,
            $userTable . '.status' => $this->status,
            $userTable . '.created_at' => $this->created_at,
            $userTable . '.updated_at' => $this->updated_at,
        ]);

        $query->andFilterWhere(['like', $userTable . '.username', $this->username])
            ->andFilterWhere(['like', $userTable . '.auth_key', $this->auth_key])
            ->andFilterWhere(['like', $userTable . '.password_hash', $this->password_hash])
            ->andFilterWhere(['like', $userTable . '.password_reset_token', $this->password_reset_token])
            ->andFilterWhere(['like', $userTable . '.email', $this->email])
            ->andFilterWhere(['like', $userTable . '.verification_token', $this->verification_token])
            ->andFilterWhere(['like', 'user_profile.nome', $this->nome])
            ->andFilterWhere(['like', 'user_profile.n_contribuinte', $this->n_contribuinte])
            ->andFilterWhere(['auth_assignment.item_name' => $this->role]);

        return $dataProvider;
    }
}


