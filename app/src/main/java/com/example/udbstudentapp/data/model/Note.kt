package com.example.udbstudentapp.data.model

import java.io.Serializable

data class Note(
    val id: String = "",
    val title: String = "",
    val subject: String = "",
    val description: String = "",
    val url: String = "",
    val date: Long = 0L
) : Serializable
