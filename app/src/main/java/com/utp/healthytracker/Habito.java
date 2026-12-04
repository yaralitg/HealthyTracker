package com.utp.healthytracker;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class Habito {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String nombre;
    public int meta;
    public String unidad;
    public int incremento;

    public Habito(String nombre, int meta, String unidad, int incremento) {
        this.nombre = nombre;
        this.meta = meta;
        this.unidad = unidad;
        this.incremento = incremento;
    }
}
