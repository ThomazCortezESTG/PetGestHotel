package com.example.petgesthotel.modelo;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Datas do chat: ler as da API e escrevê-las como no site ("14:03", "Ontem", "10 dez."). */
public final class Datas {

    private static final Locale PT = Locale.forLanguageTag("pt-PT");

    private Datas() {
    }

    /** A API manda as horas em ISO 8601 (date('c') do PHP): "2026-12-10T14:03:00+00:00". */
    static Date lerIso(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).parse(texto);
        } catch (ParseException e) {
            return null;
        }
    }

    /** "2026-12-10" -> "10 dez." (datas da reserva). */
    public static String diaCurto(String iso) {
        if (iso == null) {
            return "";
        }
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(iso);
            return new SimpleDateFormat("d MMM", PT).format(d);
        } catch (ParseException e) {
            return iso;
        }
    }

    /** "10 dez." a partir de uma data já lida. */
    public static String diaCurto(Date d) {
        return d == null ? "" : new SimpleDateFormat("d MMM", PT).format(d);
    }

    /** "10 dez. 2026": no detalhe da reserva o ano faz falta (há reservas antigas). */
    public static String dataCompleta(Date d) {
        return d == null ? "-" : new SimpleDateFormat("d MMM yyyy", PT).format(d);
    }

    /** Mês abreviado sem ponto ("dez"), para o quadrado com a data das reservas. */
    public static String mesCurto(Date d) {
        return d == null ? "" : new SimpleDateFormat("MMM", PT).format(d).replace(".", "");
    }

    /** Dias de calendário que faltam (0 = hoje, negativo = já passou). */
    public static int diasAte(Date d) {
        return -diasAtras(d);
    }

    /** Hora de uma mensagem: "14:03". */
    public static String hora(Date d) {
        return d == null ? "" : new SimpleDateFormat("HH:mm", PT).format(d);
    }

    /** Na lista de conversas: a hora se foi hoje, "Ontem", ou o dia ("10/12"). */
    public static String quando(Date d) {
        if (d == null) {
            return "";
        }
        int dias = diasAtras(d);
        if (dias == 0) {
            return hora(d);
        }
        if (dias == 1) {
            return "Ontem";
        }
        return new SimpleDateFormat(mesmoAno(d) ? "dd/MM" : "dd/MM/yy", PT).format(d);
    }

    /** Separador de dias dentro da conversa: "Hoje", "Ontem", "segunda, 7 de dezembro". */
    public static String dia(Date d) {
        if (d == null) {
            return "";
        }
        int dias = diasAtras(d);
        if (dias == 0) {
            return "Hoje";
        }
        if (dias == 1) {
            return "Ontem";
        }
        String formato = dias < 7 ? "EEEE, d 'de' MMMM" : (mesmoAno(d) ? "d 'de' MMMM" : "d 'de' MMMM 'de' yyyy");
        return new SimpleDateFormat(formato, PT).format(d);
    }

    public static boolean mesmoDia(Date a, Date b) {
        if (a == null || b == null) {
            return false;
        }
        Calendar ca = Calendar.getInstance();
        ca.setTime(a);
        Calendar cb = Calendar.getInstance();
        cb.setTime(b);
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR)
                && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR);
    }

    private static boolean mesmoAno(Date d) {
        Calendar c = Calendar.getInstance();
        int ano = c.get(Calendar.YEAR);
        c.setTime(d);
        return c.get(Calendar.YEAR) == ano;
    }

    /** Quantos dias de calendário passaram (0 = hoje). */
    private static int diasAtras(Date d) {
        Calendar hoje = meiaNoite(new Date());
        Calendar dia = meiaNoite(d);
        long diferenca = hoje.getTimeInMillis() - dia.getTimeInMillis();
        return (int) Math.round(diferenca / (24.0 * 60 * 60 * 1000));
    }

    private static Calendar meiaNoite(Date d) {
        Calendar c = Calendar.getInstance();
        c.setTime(d);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }
}
