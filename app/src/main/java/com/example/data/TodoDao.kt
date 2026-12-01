package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {

  @Query("SELECT * FROM todo_items ORDER BY isDone ASC, createdAt DESC, id DESC")
  fun observeAllTodos(): Flow<List<TodoItemEntity>>

  @Query("SELECT * FROM todo_items ORDER BY createdAt DESC, id DESC")
  suspend fun getAllTodosSnapshot(): List<TodoItemEntity>

  @Query("SELECT * FROM todo_items WHERE id = :id LIMIT 1")
  suspend fun getTodoById(id: Long): TodoItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTodo(item: TodoItemEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllTodos(items: List<TodoItemEntity>)

  @Update
  suspend fun updateTodo(item: TodoItemEntity)

  @Delete
  suspend fun deleteTodo(item: TodoItemEntity)

  @Query("DELETE FROM todo_items WHERE id = :id")
  suspend fun deleteTodoById(id: Long)

  @Query("DELETE FROM todo_items")
  suspend fun clearAllTodos()
}
