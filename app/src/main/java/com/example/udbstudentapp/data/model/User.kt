package com.example.udbstudentapp.data.model

data class User(
    val uid: String = "",
    val nombre: String = "",
    val email: String = "",
    val universidad: String = "",
    val carrera: String = "",
    val semestre: String = "",
    val fotoUrl: String? = null
)
