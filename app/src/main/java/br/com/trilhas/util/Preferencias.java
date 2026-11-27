package br.com.trilhas.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.gms.maps.GoogleMap;

/** Lê e grava as configurações do usuário em SharedPreferences. */
public final class Preferencias {

    private static final String ARQUIVO = "configuracoes";
    private static final String CHAVE_SATELITE = "mapa_satelite";
    private static final String CHAVE_COURSE_UP = "course_up";

    private Preferencias() { }

    private static SharedPreferences abrir(Context c) {
        return c.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    /** Padrão false = mapa vetorial. */
    public static boolean isSatelite(Context c) {
        return abrir(c).getBoolean(CHAVE_SATELITE, false);
    }

    /** Padrão false = North Up. */
    public static boolean isCourseUp(Context c) {
        return abrir(c).getBoolean(CHAVE_COURSE_UP, false);
    }

    public static void setSatelite(Context c, boolean valor) {
        abrir(c).edit().putBoolean(CHAVE_SATELITE, valor).apply();
    }

    public static void setCourseUp(Context c, boolean valor) {
        abrir(c).edit().putBoolean(CHAVE_COURSE_UP, valor).apply();
    }

    /** Aplica o tipo de mapa escolhido; usado por todas as telas com mapa. */
    public static void aplicarTipoMapa(Context c, GoogleMap mapa) {
        mapa.setMapType(isSatelite(c) ? GoogleMap.MAP_TYPE_SATELLITE : GoogleMap.MAP_TYPE_NORMAL);
    }
}
