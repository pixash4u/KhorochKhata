package com.example

import android.app.Application
import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler

class KhorochKhataApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    installUncaughtExceptionHandler()
  }

  private fun installUncaughtExceptionHandler() {
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    if (previousHandler is SafeUncaughtExceptionHandler) return
    Thread.setDefaultUncaughtExceptionHandler(SafeUncaughtExceptionHandler(previousHandler))
  }

  private class SafeUncaughtExceptionHandler(
    private val delegate: Thread.UncaughtExceptionHandler?,
  ) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, throwable: Throwable) {
      runCatching {
        Log.e(TAG, "Uncaught exception on thread ${thread.name}", throwable)
      }
      if (delegate != null && delegate !is SafeUncaughtExceptionHandler) {
        delegate.uncaughtException(thread, throwable)
      }
    }
  }

  companion object {
    private const val TAG = "KhorochKhataApp"

    fun createCoroutineExceptionHandler(
      onError: (Throwable) -> Unit,
    ): CoroutineExceptionHandler =
      CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Coroutine error caught safely", throwable)
        onError(throwable)
      }
  }
}
