package com.example.miniban.network

import com.google.gson.annotations.SerializedName

data class Task(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("status") val status: String,
    @SerializedName("priority") val priority: String,
    @SerializedName("due_date") val dueDate: String?
)