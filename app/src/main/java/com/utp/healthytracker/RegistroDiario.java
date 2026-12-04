package com.utp.healthytracker;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class RegistroDiario {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int habitoId;
    public String fecha;
    public int cantidad;

    public RegistroDiario(int habitoId, String fecha, int cantidad) {
        this.habitoId = habitoId;
        this.fecha = fecha;
        this.cantidad = cantidad;
    }
}
