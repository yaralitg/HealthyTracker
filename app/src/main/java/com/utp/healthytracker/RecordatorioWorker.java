package com.utp.healthytracker;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.List;

public class RecordatorioWorker extends Worker {

    private static final String CANAL = "recordatorios";

    public RecordatorioWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        HabitoDao dao = AppDatabase.obtener(ctx).habitoDao();
        String hoy = AppDatabase.hoy();

        String mensaje = "¡Ya cumpliste todas tus metas de hoy!";
        List<Habito> habitos = dao.todosLosHabitos();
        for (Habito h : habitos) {
            int total = dao.totalDelDia(h.id, hoy);
            if (total < h.meta) {
                mensaje = "Te falta avanzar en " + h.nombre + " (" + total + "/" + h.meta + " " + h.unidad + ")";
                break;
            }
        }

        crearCanal(ctx);

        boolean sinPermiso = Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED;
        if (sinPermiso) {
            return Result.success();
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, CANAL)
                .setSmallIcon(R.drawable.ic_animo_medio)
                .setContentTitle("Healthy Tracker")
                .setContentText(mensaje)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        NotificationManagerCompat.from(ctx).notify(1, builder.build());
        return Result.success();
    }

    private void crearCanal(Context ctx) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel canal = new NotificationChannel(CANAL, "Recordatorios",
                    NotificationManager.IMPORTANCE_DEFAULT);
            ctx.getSystemService(NotificationManager.class).createNotificationChannel(canal);
        }
    }
}
