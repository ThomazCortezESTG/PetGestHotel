<?php

declare(strict_types=1);

/**
 * Documento da fatura-recibo, numa página própria para imprimir ou guardar em PDF (Ctrl+P).
 * É o mesmo documento no site do cliente e no back-office (renderPartial: não usa o layout da aplicação).
 *
 * @var yii\web\View $this
 * @var common\models\Fatura $fatura
 * @var string|null $voltar URL do botão "Voltar"
 */

use yii\helpers\Html;

$fmt = Yii::$app->formatter;
$p = Yii::$app->params;
$euro = static fn ($v): string => $fmt->asCurrency((float) $v, 'EUR');
// o logo vai dentro da página (base64): o documento é o mesmo no site e no back-office, e o PDF guardado fica completo
$logo = @file_get_contents(Yii::getAlias('@common/mail/images/logo.png'));
$taxa = rtrim(rtrim(number_format((float) $fatura->taxa_iva, 2, ',', ''), '0'), ',');
?>
<!DOCTYPE html>
<html lang="pt">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="robots" content="noindex">
    <title>Fatura-recibo <?= Html::encode($fatura->numeroCompleto) ?> | PetGestHotel</title>
    <style>
        :root { --navy: #0F2F47; --teal: #167A7C; --ink-2: #33506A; --line: #CFDDE2; --soft: #E6F1F2; }
        * { box-sizing: border-box; }
        body { margin: 0; background: #EEF3F5; color: var(--navy); font: 15px/1.5 system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; }
        .bar { display: flex; gap: 12px; justify-content: center; padding: 16px; }
        .bar a, .bar button { font: inherit; font-weight: 600; padding: 10px 18px; border-radius: 10px; cursor: pointer; text-decoration: none; }
        .bar button { border: 0; background: var(--teal); color: #fff; }
        .bar a { border: 1px solid var(--line); background: #fff; color: var(--navy); }
        .bar button:focus-visible, .bar a:focus-visible { outline: 3px solid var(--navy); outline-offset: 2px; }
        .doc { max-width: 210mm; margin: 0 auto 40px; padding: 18mm 16mm; background: #fff; box-shadow: 0 10px 30px rgba(15, 47, 71, .12); }
        header { display: flex; justify-content: space-between; gap: 24px; padding-bottom: 20px; border-bottom: 3px solid var(--navy); }
        .marca { font-size: 26px; font-weight: 800; letter-spacing: -.02em; }
        .marca span { color: var(--teal); }
        .marca img { display: block; width: 210px; height: auto; margin-left: -6px; }
        .emissor { margin-top: 6px; font-size: 13px; color: var(--ink-2); }
        .tipo { text-align: right; }
        .tipo h1 { margin: 0; font-size: 22px; }
        .tipo .num { font-size: 18px; font-weight: 700; color: var(--teal); }
        .tipo p { margin: 4px 0 0; font-size: 13px; color: var(--ink-2); }
        .partes { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; margin: 24px 0; }
        .partes h2 { margin: 0 0 6px; font-size: 12px; letter-spacing: .08em; text-transform: uppercase; color: var(--ink-2); }
        .partes p { margin: 0; }
        table { width: 100%; border-collapse: collapse; }
        th { font-size: 12px; letter-spacing: .06em; text-transform: uppercase; color: var(--ink-2); text-align: left; padding: 8px 6px; border-bottom: 1px solid var(--navy); }
        td { padding: 10px 6px; border-bottom: 1px solid var(--line); vertical-align: top; }
        .n { text-align: right; white-space: nowrap; font-variant-numeric: tabular-nums; }
        .totais { margin: 20px 0 0 auto; width: min(320px, 100%); }
        .totais div { display: flex; justify-content: space-between; padding: 4px 6px; font-variant-numeric: tabular-nums; }
        .totais .total { margin-top: 6px; padding: 10px 6px; border-top: 2px solid var(--navy); font-size: 18px; font-weight: 800; }
        .pago { display: inline-block; margin-top: 24px; padding: 10px 14px; border-radius: 10px; background: var(--soft); color: #12696B; font-weight: 600; }
        footer { margin-top: 32px; padding-top: 14px; border-top: 1px solid var(--line); font-size: 12px; color: var(--ink-2); }
        @media (max-width: 640px) {
            .doc { padding: 24px 18px; }
            header, .partes { display: block; }
            .tipo { text-align: left; margin-top: 16px; }
            .partes > div + div { margin-top: 16px; }
        }
        @media print {
            @page { size: A4; margin: 14mm; }
            body { background: #fff; }
            .bar { display: none; }
            .doc { max-width: none; margin: 0; padding: 0; box-shadow: none; }
        }
    </style>
</head>
<body>
<nav class="bar" aria-label="Ações">
    <button type="button" onclick="window.print()">Imprimir ou guardar PDF</button>
    <?php if (!empty($voltar)): ?><a href="<?= Html::encode($voltar) ?>">Voltar</a><?php endif; ?>
</nav>

<main class="doc">
    <header>
        <div>
            <div class="marca">
                <?php if ($logo !== false): ?>
                    <img src="data:image/png;base64,<?= base64_encode($logo) ?>" alt="PetGestHotel" width="210" height="70">
                <?php else: ?>
                    PetGest<span>Hotel</span>
                <?php endif; ?>
            </div>
            <div class="emissor">
                <?= Html::encode($p['hotel.nome'] ?? 'PetGestHotel') ?><br>
                NIF <?= Html::encode($p['hotel.nif'] ?? '') ?><br>
                <?= Html::encode($p['hotel.morada'] ?? '') ?><br>
                <?= Html::encode($p['hotel.email'] ?? '') ?>
            </div>
        </div>
        <div class="tipo">
            <h1>Fatura-recibo</h1>
            <div class="num"><?= Html::encode($fatura->numeroCompleto) ?></div>
            <p>Data: <?= $fmt->asDate($fatura->data_emissao, 'dd/MM/yyyy') ?></p>
            <p>Reserva #<?= (int) $fatura->id_booking ?></p>
        </div>
    </header>

    <section class="partes">
        <div>
            <h2>Cliente</h2>
            <p><strong><?= Html::encode($fatura->cliente_nome) ?></strong></p>
            <p>NIF: <?= $fatura->cliente_nif ? Html::encode($fatura->cliente_nif) : 'Consumidor final' ?></p>
            <?php if ($fatura->cliente_morada): ?><p><?= Html::encode($fatura->cliente_morada) ?></p><?php endif; ?>
            <?php if ($fatura->cliente_email): ?><p><?= Html::encode($fatura->cliente_email) ?></p><?php endif; ?>
        </div>
        <div>
            <h2>Pagamento</h2>
            <p><?= Html::encode($fatura->getMetodoLabel()) ?></p>
            <p><?= $fmt->asDatetime($fatura->data_emissao, 'dd/MM/yyyy HH:mm') ?></p>
            <?php if ($fatura->referencia_pagamento): ?><p>Ref.: <?= Html::encode($fatura->referencia_pagamento) ?></p><?php endif; ?>
        </div>
    </section>

    <table>
        <thead>
            <tr><th scope="col">Descrição</th><th scope="col" class="n">Qtd.</th><th scope="col" class="n">Preço</th><th scope="col" class="n">Total</th></tr>
        </thead>
        <tbody>
            <?php foreach ($fatura->linhas as $l): ?>
                <tr>
                    <td><?= Html::encode($l->descricao) ?></td>
                    <td class="n"><?= (int) $l->quantidade ?></td>
                    <td class="n"><?= $euro($l->preco_unitario) ?></td>
                    <td class="n"><?= $euro($l->total) ?></td>
                </tr>
            <?php endforeach; ?>
        </tbody>
    </table>

    <div class="totais">
        <div><span>Base tributável</span><span><?= $euro($fatura->subtotal) ?></span></div>
        <div><span>IVA (<?= $taxa ?>%)</span><span><?= $euro($fatura->valor_iva) ?></span></div>
        <div class="total"><span>Total</span><span><?= $euro($fatura->total) ?></span></div>
    </div>

    <p class="pago">Pago em <?= $fmt->asDate($fatura->data_emissao, 'dd/MM/yyyy') ?> · <?= Html::encode($fatura->getMetodoLabel()) ?></p>

    <footer>
        Preços com IVA incluído à taxa de <?= $taxa ?>%.
        Documento emitido para fins de demonstração (projeto académico), sem valor fiscal.
    </footer>
</main>
</body>
</html>
