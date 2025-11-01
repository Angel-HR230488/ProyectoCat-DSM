package com.example.udbstudentapp.data.model

data class Apunte(
    var id: String? = null,
    var title: String? = null,
    var subject: String? = null,
    var description: String? = null,
    var url: String? = null,
    var type: String? = "link",
    var createdAt: Long = System.currentTimeMillis()
)
