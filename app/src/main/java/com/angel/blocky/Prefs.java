package com.angel.blocky;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** Todo lo que la app recuerda: etiqueta, apps elegidas y si el bloqueo está activo. */
final class Prefs {
    private final SharedPreferences sp;

    Prefs(Context c) {
        sp = c.getSharedPreferences("bloqueo", Context.MODE_PRIVATE);
    }

    boolean activo() { return sp.getBoolean("activo", false); }

    void setActivo(boolean v) { sp.edit().putBoolean("activo", v).apply(); }

    String etiqueta() { return sp.getString("etiqueta", null); }

    void setEtiqueta(String id) { sp.edit().putString("etiqueta", id).apply(); }

    Set<String> apps() {
        return new HashSet<>(sp.getStringSet("apps", new HashSet<String>()));
    }

    void setApps(Set<String> apps) { sp.edit().putStringSet("apps", apps).apply(); }

    boolean bloquea(String paquete) { return activo() && apps().contains(paquete); }
}
