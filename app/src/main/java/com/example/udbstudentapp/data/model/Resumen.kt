package com.example.udbstudentapp.data.model

data class Resumen(
    val clases: List<Materia> = emptyList(),
    val tareas: List<Actividad> = emptyList(),
    val calificaciones: Map<String, Double> = emptyMap()
)
