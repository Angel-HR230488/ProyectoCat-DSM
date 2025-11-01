package com.example.udbstudentapp.data.model

data class Actividad(
    var id: String = "",
    var materiaId: String = "",
    var titulo: String = "",
    var fecha: String = "",
    var hora: String = "",
    var porcentaje: Double = 0.0,
    var completada: Boolean = false,
    var calificada: Boolean = false,
    var nota: Double? = null
)
