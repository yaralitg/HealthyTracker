package com.utp.healthytracker;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity
public class Usuario {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String nombreCifrado;

    public Usuario(String nombreCifrado) {
        this.nombreCifrado = nombreCifrado;
    }
}
