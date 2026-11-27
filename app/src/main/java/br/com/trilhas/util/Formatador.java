package br.com.trilhas.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Formatação de valores para exibição. */
public final class Formatador {

    private static final Locale BR = new Locale("pt", "BR");

    private Formatador() { }

    public static String dataHora(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", BR).format(new Date(millis));
    }

    public static String data(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy", BR).format(new Date(millis));
    }

    /** Abaixo de 1 km mostra metros; acima, quilômetros. */
    public static String distancia(double metros) {
        if (metros < 1000) {
            return String.format(BR, "%.0f m", metros);
        }
        return String.format(BR, "%.2f km", metros / 1000.0);
    }

    public static String velocidade(double kmh) {
        return String.format(BR, "%.1f km/h", kmh);
    }

    /** Duração no formato HH:MM:SS. */
    public static String duracao(long millis) {
        long s = millis / 1000;
        return String.format(BR, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }
}
