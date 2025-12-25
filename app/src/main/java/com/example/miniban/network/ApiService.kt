package com.example.miniban.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ApiService {
    @GET("/tasks")
    suspend fun getTasks(): Response<List<Task>>
    
    @PUT("/tasks/{task_id}")
    suspend fun updateTask(@Path("task_id") taskId: Int, @Body updates: Map<String, String>): Response<Task>

    @POST("/tasks")
    suspend fun createTask(@Body newTask: CreateTaskRequest): Response<Task>
}
