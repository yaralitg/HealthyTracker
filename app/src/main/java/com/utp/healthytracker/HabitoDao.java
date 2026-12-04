package com.utp.healthytracker;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HabitoDao {

    @Insert
    void insertarHabito(Habito habito);

    @Insert
    void insertarRegistro(RegistroDiario registro);

    @Insert
    void insertarUsuario(Usuario usuario);

    @Query("SELECT * FROM Habito")
    List<Habito> todosLosHabitos();

    @Query("SELECT * FROM Usuario LIMIT 1")
    Usuario obtenerUsuario();

    @Query("SELECT COALESCE(SUM(cantidad), 0) FROM RegistroDiario WHERE habitoId = :habitoId AND fecha = :fecha")
    int totalDelDia(int habitoId, String fecha);
}
