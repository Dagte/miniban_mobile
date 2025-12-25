package com.example.miniban.network

import com.google.gson.annotations.SerializedName

data class CreateTaskRequest(
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("status") val status: String = "To Do",
    @SerializedName("priority") val priority: String = "Medium",
    @SerializedName("due_date") val dueDate: String? = null
)
