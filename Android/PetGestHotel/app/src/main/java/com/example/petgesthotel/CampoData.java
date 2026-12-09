package com.example.petgesthotel;

import android.widget.EditText;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Campo de data (opcional) que abre o calendário do Material em vez do teclado.
 *
 * A API usa "aaaa-mm-dd"; no ecrã aparece "dd/mm/aaaa". O ícone do fim do campo abre
 * o calendário quando está vazio e apaga a data quando já tem uma.
 * O calendário trabalha em UTC, por isso as conversões também são feitas em UTC
 * (senão, em Portugal no verão, a data podia sair com um dia a menos).
 */
public class CampoData {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private final TextInputLayout til;
    private final EditText campo;
    private final FragmentManager fragmentManager;
    /** Última data que se pode escolher (UTC, à meia-noite). */
    private final long maximo;
    /** Data escolhida, no formato da API, ou null. */
    private String valor;

    /**
     * @param anosAntesDeHoje a data mais recente permitida: 0 = hoje (animais), 18 = maior de idade (perfil)
     */
    public CampoData(TextInputLayout til, FragmentManager fragmentManager, int anosAntesDeHoje) {
        this.til = til;
        this.campo = til.getEditText();
        this.fragmentManager = fragmentManager;

        Calendar limite = Calendar.getInstance(UTC);
        limite.add(Calendar.YEAR, -anosAntesDeHoje);
        limite.set(Calendar.HOUR_OF_DAY, 0);
        limite.set(Calendar.MINUTE, 0);
        limite.set(Calendar.SECOND, 0);
        limite.set(Calendar.MILLISECOND, 0);
        this.maximo = limite.getTimeInMillis();

        // o campo não abre o teclado: um toque abre o calendário
        campo.setFocusable(false);
        campo.setOnClickListener(v -> abrirCalendario());
        til.setEndIconMode(TextInputLayout.END_ICON_CUSTOM);
        til.setEndIconOnClickListener(v -> {
            if (valor == null) {
                abrirCalendario();
            } else {
                setValor(null);
            }
        });
        atualizar();
    }

    /** Data no formato da API ("aaaa-mm-dd") ou null. */
    public String getValor() {
        return valor;
    }

    public void setValor(String valorApi) {
        valor = valorApi;
        til.setError(null);
        atualizar();
    }

    private void atualizar() {
        campo.setText(valor == null ? "" : paraEcra(valor));
        til.setEndIconDrawable(valor == null ? R.drawable.ic_event : R.drawable.ic_close);
        til.setEndIconContentDescription(valor == null ? "Escolher data" : "Apagar data");
    }

    private void abrirCalendario() {
        if (fragmentManager.isStateSaved()) {
            return;
        }
        Long selecao = valor == null ? null : paraMillis(valor);
        CalendarConstraints limites = new CalendarConstraints.Builder()
                .setEnd(maximo)
                .setOpenAt(selecao != null ? selecao : maximo)
                .setValidator(DateValidatorPointBackward.before(maximo))
                .build();

        MaterialDatePicker<Long> calendario = MaterialDatePicker.Builder.datePicker()
                .setTitleText(til.getHint())
                .setSelection(selecao)
                .setCalendarConstraints(limites)
                .build();
        calendario.addOnPositiveButtonClickListener(millis -> setValor(formato("yyyy-MM-dd").format(new Date(millis))));
        calendario.show(fragmentManager, "calendario");
    }

    private static SimpleDateFormat formato(String padrao) {
        SimpleDateFormat f = new SimpleDateFormat(padrao, Locale.ROOT);
        f.setTimeZone(UTC);
        f.setLenient(false);
        return f;
    }

    private static Long paraMillis(String valorApi) {
        try {
            return formato("yyyy-MM-dd").parse(valorApi).getTime();
        } catch (ParseException e) {
            return null;
        }
    }

    /** "2019-05-04" -> "04/05/2019" (se não perceber a data, mostra-a como veio). */
    public static String paraEcra(String valorApi) {
        Long millis = paraMillis(valorApi);
        return millis == null ? valorApi : formato("dd/MM/yyyy").format(new Date(millis));
    }
}
