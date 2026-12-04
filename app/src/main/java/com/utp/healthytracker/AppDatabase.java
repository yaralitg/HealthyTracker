package com.utp.healthytracker;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@Database(entities = {Usuario.class, Habito.class, RegistroDiario.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract HabitoDao habitoDao();

    private static AppDatabase instancia;

    public static synchronized AppDatabase obtener(Context contexto) {
        if (instancia == null) {
            instancia = Room.databaseBuilder(contexto.getApplicationContext(),
                            AppDatabase.class, "healthy_tracker.db")
                    .allowMainThreadQueries()
                    .build();
        }
        return instancia;
    }

    public static String hoy() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }
}
