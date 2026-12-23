package com.angel.blocky;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity implements NfcAdapter.ReaderCallback {

    private Prefs prefs;
    private NfcAdapter nfc;
    private boolean registrando;
    private long ultimaLectura;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new Prefs(this);
        nfc = NfcAdapter.getDefaultAdapter(this);

        alTocar(R.id.btnAccesibilidad, new Runnable() {
            public void run() {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            }
        });
        alTocar(R.id.btnNotificaciones, new Runnable() {
            public void run() {
                startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            }
        });
        alTocar(R.id.btnNfc, new Runnable() {
            public void run() {
                startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
            }
        });
        alTocar(R.id.btnRegistrar, new Runnable() {
            public void run() {
                if (bloqueadoParaCambios()) return;
                registrando = true;
                avisar("Acerca la etiqueta que quieres usar como llave");
            }
        });
        alTocar(R.id.btnApps, new Runnable() {
            public void run() {
                if (!bloqueadoParaCambios()) elegirApps();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (nfc != null) {
            nfc.enableReaderMode(this, this,
                    NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B
                            | NfcAdapter.FLAG_READER_NFC_F | NfcAdapter.FLAG_READER_NFC_V,
                    null);
        }
        actualizar();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (nfc != null) nfc.disableReaderMode(this);
        registrando = false;
    }

    /** Lo llama Android (en otro hilo) cuando detecta una etiqueta. */
    @Override
    public void onTagDiscovered(Tag tag) {
        final String id = aHex(tag.getId());
        runOnUiThread(new Runnable() {
            public void run() {
                procesar(id);
            }
        });
    }

    private void procesar(String id) {
        long ahora = SystemClock.elapsedRealtime();
        if (ahora - ultimaLectura < 1500) return;
        ultimaLectura = ahora;

        if (registrando) {
            registrando = false;
            prefs.setEtiqueta(id);
            avisar("Etiqueta registrada");
        } else if (prefs.etiqueta() == null) {
            avisar("Primero registra tu etiqueta");
        } else if (!prefs.etiqueta().equals(id)) {
            avisar("Esa no es tu etiqueta");
        } else if (prefs.activo()) {
            prefs.setActivo(false);
            avisar("Bloqueo desactivado");
        } else if (!accesibilidadActiva()) {
            avisar("Falta el permiso de Accesibilidad");
        } else if (prefs.apps().isEmpty()) {
            avisar("Elige al menos una app");
        } else {
            prefs.setActivo(true);
            avisar("Bloqueo activado");
        }
        actualizar();
    }

    private void actualizar() {
        TextView estado = findViewById(R.id.estado);
        estado.setText(prefs.activo() ? "🔒 Bloqueo activo" : "🔓 Bloqueo apagado");

        String estadoNfc = nfc == null ? "este teléfono no tiene NFC"
                : nfc.isEnabled() ? "encendido" : "apagado (enciéndelo)";
        TextView detalle = findViewById(R.id.detalle);
        detalle.setText("NFC: " + estadoNfc
                + "\nAccesibilidad: " + siNo(accesibilidadActiva())
                + "\nNotificaciones: " + siNo(notificacionesActivas())
                + "\nEtiqueta registrada: " + siNo(prefs.etiqueta() != null)
                + "\nApps elegidas: " + prefs.apps().size());
    }

    private boolean bloqueadoParaCambios() {
        if (prefs.activo()) avisar("Desactiva el bloqueo antes de cambiar esto");
        return prefs.activo();
    }

    private void elegirApps() {
        final PackageManager pm = getPackageManager();
        Intent lanzables = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> lista = pm.queryIntentActivities(lanzables, 0);
        Collections.sort(lista, new Comparator<ResolveInfo>() {
            public int compare(ResolveInfo a, ResolveInfo b) {
                return a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString());
            }
        });

        // Nunca se bloquean: esta app, Ajustes (salida de emergencia) ni el teléfono.
        Set<String> excluidas = new HashSet<>();
        excluidas.add(getPackageName());
        excluidas.add("com.android.settings");
        TelecomManager telecom = (TelecomManager) getSystemService(TELECOM_SERVICE);
        if (telecom != null && telecom.getDefaultDialerPackage() != null) {
            excluidas.add(telecom.getDefaultDialerPackage());
        }

        final List<String> paquetes = new ArrayList<>();
        List<String> nombres = new ArrayList<>();
        for (ResolveInfo r : lista) {
            String p = r.activityInfo.packageName;
            if (excluidas.contains(p) || paquetes.contains(p)) continue;
            paquetes.add(p);
            nombres.add(r.loadLabel(pm).toString());
        }

        final Set<String> elegidas = prefs.apps();
        boolean[] marcadas = new boolean[paquetes.size()];
        for (int i = 0; i < marcadas.length; i++) marcadas[i] = elegidas.contains(paquetes.get(i));

        new AlertDialog.Builder(this)
                .setTitle(R.string.elegir)
                .setMultiChoiceItems(nombres.toArray(new String[0]), marcadas,
                        new DialogInterface.OnMultiChoiceClickListener() {
                            public void onClick(DialogInterface d, int i, boolean marcada) {
                                if (marcada) elegidas.add(paquetes.get(i));
                                else elegidas.remove(paquetes.get(i));
                            }
                        })
                .setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        prefs.setApps(elegidas);
                        actualizar();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private boolean accesibilidadActiva() {
        return servicioActivo("enabled_accessibility_services", AppBlockerService.class);
    }

    private boolean notificacionesActivas() {
        return servicioActivo("enabled_notification_listeners", NotificationBlocker.class);
    }

    private boolean servicioActivo(String ajuste, Class<?> servicio) {
        String lista = Settings.Secure.getString(getContentResolver(), ajuste);
        if (lista == null) return false;
        ComponentName propio = new ComponentName(this, servicio);
        for (String s : lista.split(":")) {
            if (propio.equals(ComponentName.unflattenFromString(s))) return true;
        }
        return false;
    }

    private void alTocar(int id, final Runnable accion) {
        findViewById(id).setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                accion.run();
            }
        });
    }

    private void avisar(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
    }

    private static String siNo(boolean v) { return v ? "sí" : "no"; }

    private static String aHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02X", b & 0xFF));
        return sb.toString();
    }
}
