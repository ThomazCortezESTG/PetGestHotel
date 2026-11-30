<?php

declare(strict_types=1);

return [
    'adminEmail' => 'admin@example.com',
    'supportEmail' => 'geral@petgesthotel.pt',
    'senderEmail' => 'noreply@example.com',
    'senderName' => 'PetGestHotel',
    'user.passwordResetTokenExpire' => 3600,
    'user.passwordMinLength' => 8,
    'backendUrl' => Yii::getAlias('@backendUrl', false) ?: '/backend/web',
    'frontendUrl' => Yii::getAlias('@frontendUrl', false) ?: '/frontend/web',

    // Pasta onde ficam as fotografias de perfil (alias do Yii ou caminho absoluto).
    // No servidor, mudar em common/config/params-local.php para uma pasta fora do repositório,
    // com escrita para o utilizador do servidor web. Ex.: '/var/www/petgest-data/avatars'
    'avatar.path' => '@frontend/web/uploads/avatars',

    // Pasta das fotografias e documentos de vacinas dos animais. Fica fora da pasta pública (web/):
    // os ficheiros só saem pelo PetController, que confirma que o animal é de quem pede.
    'animal.path' => '@frontend/uploads/animais',

    // Fotografias e vídeos enviados no chat. Fora da pasta pública, como os dos animais.
    'chat.path' => '@frontend/uploads/chat',

    // Faturas: quem emite (aparece no topo do documento) e a taxa de IVA das faturas novas.
    // Os preços dos quartos e serviços já incluem IVA. Dados fictícios: o documento é "sem valor fiscal".
    'hotel.nome' => 'PetGestHotel, Lda.',
    'hotel.nif' => '500000000',
    'hotel.morada' => 'Rua do Hotel, 1, 2400-000 Leiria',
    'hotel.email' => 'geral@petgesthotel.pt',
    'fatura.taxaIva' => 23,

    // Pagamento online (Stripe Checkout). A chave secreta NÃO vai para o git: pôr em
    // common/config/params-local.php, ex. 'stripe.secretKey' => 'sk_test_...' (Stripe > Developers > API keys).
    // Sem chave, o botão "Pagar online" não aparece e o pagamento faz-se só no hotel.
    'stripe.secretKey' => null,

    // Mosquitto (chat em tempo real). Ver mosquitto/README.md.
    // O PHP publica por TCP (host/port); os browsers subscrevem por WebSockets (wsUrl);
    // a app Android liga-se por TCP ao mesmo host, porta 1883.
    // No servidor de produção, mudar em common/config/params-local.php.
    'mqtt.enabled' => true,
    'mqtt.host' => '127.0.0.1',
    'mqtt.port' => 1883,
    'mqtt.username' => null,
    'mqtt.password' => null,
    // null = mesmo host da página, porta 9001 (ws:// ou wss:// conforme a página)
    'mqtt.wsUrl' => null,
    'mqtt.topicPrefix' => 'petgest',
];