package com.utp.healthytracker;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private HabitoDao dao;
    private String hoy;

    private SensorManager sensorManager;
    private Sensor acelerometro;
    private long ultimoPaso = 0;
    private int pasosPendientes = 0;
    private int pasosGuardados = 0;
    private Habito habitoPasos;

    private TextView txtSaludo, txtProgreso, txtPasos;
    private ImageView imgAnimo;
    private ProgressBar barraProgreso;
    private LinearLayout contenedor;

    private final ActivityResultLauncher<String[]> pedirPermisos =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), resultado -> {
                if (!puedeContarPasos()) {
                    Toast.makeText(this, "Sin el permiso de actividad física no se cuentan los pasos",
                            Toast.LENGTH_LONG).show();
                } else {
                    activarSensor();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtSaludo = findViewById(R.id.txtSaludo);
        txtProgreso = findViewById(R.id.txtProgreso);
        txtPasos = findViewById(R.id.txtPasos);
        imgAnimo = findViewById(R.id.imgAnimo);
        barraProgreso = findViewById(R.id.barraProgreso);
        contenedor = findViewById(R.id.contenedor);

        dao = AppDatabase.obtener(this).habitoDao();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        crearHabitosIniciales();
        pedirNombreSiHaceFalta();
        solicitarPermisos();
        programarRecordatorios();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hoy = AppDatabase.hoy();
        dibujar();
        activarSensor();
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
        guardarPasos();
    }

    // ---------- datos ----------

    private void crearHabitosIniciales() {
        if (dao.todosLosHabitos().isEmpty()) {
            dao.insertarHabito(new Habito("Agua", 8, "vasos", 1));
            dao.insertarHabito(new Habito("Ejercicio", 30, "min", 10));
            dao.insertarHabito(new Habito("Descanso", 8, "horas", 1));
            dao.insertarHabito(new Habito("Alimentación", 5, "comidas sanas", 1));
            dao.insertarHabito(new Habito("Pasos", 6000, "pasos", 0));
        }
    }

    private void pedirNombreSiHaceFalta() {
        Usuario u = dao.obtenerUsuario();
        if (u != null) {
            txtSaludo.setText("Hola, " + Cifrador.descifrar(u.nombreCifrado));
            return;
        }

        final EditText campo = new EditText(this);
        campo.setHint("Tu nombre");
        new AlertDialog.Builder(this)
                .setTitle("Bienvenido")
                .setMessage("¿Cómo te llamas?")
                .setView(campo)
                .setCancelable(false)
                .setPositiveButton("Guardar", (d, w) -> {
                    String nombre = campo.getText().toString().trim();
                    if (nombre.isEmpty()) nombre = "Usuario";
                    dao.insertarUsuario(new Usuario(Cifrador.cifrar(nombre)));
                    txtSaludo.setText("Hola, " + nombre);
                })
                .show();
    }

    private void sumar(Habito h) {
        int antes = dao.totalDelDia(h.id, hoy);
        dao.insertarRegistro(new RegistroDiario(h.id, hoy, h.incremento));
        int despues = antes + h.incremento;

        if (antes < h.meta && despues >= h.meta) {
            sonidoLogro();
            Toast.makeText(this, "¡Meta de " + h.nombre + " cumplida!", Toast.LENGTH_SHORT).show();
        }
        dibujar();
    }

    private void guardarPasos() {
        if (pasosPendientes > 0 && habitoPasos != null) {
            dao.insertarRegistro(new RegistroDiario(habitoPasos.id, hoy, pasosPendientes));
            pasosPendientes = 0;
        }
    }

    // ---------- pantalla ----------

    private void dibujar() {
        List<Habito> lista = dao.todosLosHabitos();
        contenedor.removeAllViews();
        double suma = 0;

        for (final Habito h : lista) {
            int total = dao.totalDelDia(h.id, hoy);
            if (h.nombre.equals("Pasos")) {
                habitoPasos = h;
                pasosGuardados = total;
                total += pasosPendientes;
            }
            suma += Math.min(1.0, (double) total / h.meta);

            View fila = getLayoutInflater().inflate(R.layout.item_habito, contenedor, false);
            ((TextView) fila.findViewById(R.id.txtNombre)).setText(h.nombre);
            ((TextView) fila.findViewById(R.id.txtAvance))
                    .setText(total + " / " + h.meta + " " + h.unidad);

            Button boton = fila.findViewById(R.id.btnSumar);
            if (h.incremento == 0) {
                boton.setVisibility(View.GONE);
            } else {
                boton.setText("+" + h.incremento);
                boton.setOnClickListener(v -> sumar(h));
            }
            contenedor.addView(fila);
        }

        int porcentaje = lista.isEmpty() ? 0 : (int) (suma / lista.size() * 100);
        barraProgreso.setProgress(porcentaje);
        txtProgreso.setText("Progreso del día: " + porcentaje + "%");
        txtPasos.setText("Pasos de hoy: " + (pasosGuardados + pasosPendientes));

        int icono;
        if (porcentaje >= 100) icono = R.drawable.ic_animo_alto;
        else if (porcentaje >= 40) icono = R.drawable.ic_animo_medio;
        else icono = R.drawable.ic_animo_bajo;
        Glide.with(this).load(icono).into(imgAnimo);
    }

    private void sonidoLogro() {
        ToneGenerator tono = new ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80);
        tono.startTone(ToneGenerator.TONE_PROP_ACK, 300);
    }

    // ---------- permisos y sensor ----------

    private boolean puedeContarPasos() {
        return Build.VERSION.SDK_INT < 29 ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                        == PackageManager.PERMISSION_GRANTED;
    }

    private void solicitarPermisos() {
        List<String> faltan = new ArrayList<>();
        if (!puedeContarPasos()) {
            faltan.add(Manifest.permission.ACTIVITY_RECOGNITION);
        }
        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            faltan.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!faltan.isEmpty()) {
            pedirPermisos.launch(faltan.toArray(new String[0]));
        }
    }

    private void activarSensor() {
        if (acelerometro != null && puedeContarPasos()) {
            sensorManager.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        double x = event.values[0];
        double y = event.values[1];
        double z = event.values[2];
        double magnitud = Math.sqrt(x * x + y * y + z * z);

        long ahora = System.currentTimeMillis();
        if (magnitud > 12.5 && ahora - ultimoPaso > 400) {
            ultimoPaso = ahora;
            pasosPendientes++;
            txtPasos.setText("Pasos de hoy: " + (pasosGuardados + pasosPendientes));

            if (pasosPendientes >= 10) {
                guardarPasos();
                dibujar();
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    // ---------- recordatorios ----------

    private void programarRecordatorios() {
        PeriodicWorkRequest pedido = new PeriodicWorkRequest.Builder(
                RecordatorioWorker.class, 2, TimeUnit.HOURS).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "recordatorio_habitos", ExistingPeriodicWorkPolicy.KEEP, pedido);
    }
}
