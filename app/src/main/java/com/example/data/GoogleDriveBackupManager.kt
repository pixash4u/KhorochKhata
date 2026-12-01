package com.example.data

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.theme.AppLanguage
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

sealed class DriveAuthOutcome {
  data class Ready(val accessToken: String) : DriveAuthOutcome()

  data class NeedsResolution(val pendingIntent: PendingIntent) : DriveAuthOutcome()
}

data class GoogleAccountInfo(
  val email: String,
  val displayName: String?,
  val photoUrl: String?,
)

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

class GoogleDriveBackupManager(private val context: Context) {

  companion object {
    private const val TAG = "GoogleDriveBackup"
    const val DRIVE_APPDATA_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    const val CALENDAR_EVENTS_SCOPE = "https://www.googleapis.com/auth/calendar.events"
    private const val BACKUP_FILE_NAME = "hisab-backup.json"

    fun resolveWebClientId(context: Context): String {
      val fromGoogleServices =
        runCatching { context.getString(R.string.default_web_client_id).trim() }.getOrDefault("")
      if (fromGoogleServices.isNotBlank()) return fromGoogleServices
      return runCatching { context.getString(R.string.google_web_client_id).trim() }
        .getOrDefault("")
    }

    fun formatSignInErrorMessage(error: Throwable, language: AppLanguage): String {
      return when (error) {
        is GetCredentialCancellationException -> {
          val msg = error.errorMessage?.toString().orEmpty()
          if (language == AppLanguage.ENGLISH) {
            if (msg.isNotBlank() && !msg.contains("cancelled by the user", ignoreCase = true)) {
              "Google sign-in cancelled ($msg)."
            } else {
              "Google sign-in cancelled."
            }
          } else {
            if (msg.isNotBlank() && !msg.contains("cancelled by the user", ignoreCase = true)) {
              "Google সাইন-ইন বাতিল হয়েছে ($msg)।"
            } else {
              "Google সাইন-ইন বাতিল করা হয়েছে।"
            }
          }
        }
        is NoCredentialException -> {
          if (language == AppLanguage.ENGLISH) {
            "No Google account available. Add a Google account in device Settings and enable Sign-in prompts."
          } else {
            "ডিভাইসে কোনো Google অ্যাকাউন্ট পাওয়া যায়নি। সেটিংস থেকে Google অ্যাকাউন্ট যোগ করুন।"
          }
        }
        is GetCredentialProviderConfigurationException,
        is GetCredentialUnsupportedException -> {
          if (language == AppLanguage.ENGLISH) {
            "Google Play Services Sign-In is not available or needs an update on this device."
          } else {
            "এই ডিভাইসে Google Play Services সাইন-ইন সাপোর্ট পাওয়া যায়নি বা আপডেট প্রয়োজন।"
          }
        }
        is GetCredentialInterruptedException -> {
          if (language == AppLanguage.ENGLISH) {
            "Google sign-in was interrupted. Please try again."
          } else {
            "Google সাইন-ইন মাঝপথে থেমে গেছে। আবার চেষ্টা করুন।"
          }
        }
        is GoogleIdTokenParsingException -> {
          if (language == AppLanguage.ENGLISH) {
            "Received an invalid Google ID token. Please try again."
          } else {
            "Google অ্যাকাউন্টের তথ্য পড়া যায়নি। আবার চেষ্টা করুন।"
          }
        }
        is GetCredentialException -> {
          val detail = error.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: error.type
          if (language == AppLanguage.ENGLISH) {
            "Google sign-in failed: $detail"
          } else {
            "Google সাইন-ইন ব্যর্থ হয়েছে: $detail"
          }
        }
        is ApiException -> formatApiException(error, isDrive = false, language = language)
        else -> {
          val detail = error.localizedMessage?.takeIf { it.isNotBlank() } ?: error::class.java.simpleName
          if (language == AppLanguage.ENGLISH) {
            "Google sign-in failed: $detail"
          } else {
            "Google সাইন-ইন ব্যর্থ হয়েছে: $detail"
          }
        }
      }
    }

    fun formatDriveErrorMessage(error: Throwable, language: AppLanguage): String {
      return when (error) {
        is ApiException -> formatApiException(error, isDrive = true, language = language)
        else -> {
          val detail = error.localizedMessage?.takeIf { it.isNotBlank() } ?: error::class.java.simpleName
          if (language == AppLanguage.ENGLISH) {
            "Google Drive authorization failed: $detail"
          } else {
            "Google Drive অনুমোদন ব্যর্থ হয়েছে: $detail"
          }
        }
      }
    }

    private fun formatApiException(
      error: ApiException,
      isDrive: Boolean,
      language: AppLanguage,
    ): String {
      val code = error.statusCode
      val codeName = CommonStatusCodes.getStatusCodeString(code)
      return if (language == AppLanguage.ENGLISH) {
        val prefix = if (isDrive) "Google Drive permission failed" else "Google sign-in failed"
        "$prefix (code $code: $codeName)."
      } else {
        val prefix = if (isDrive) "Google Drive অনুমতি ব্যর্থ" else "Google সাইন-ইন ব্যর্থ"
        "$prefix (কোড $code: $codeName)।"
      }
    }
  }

  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .writeTimeout(25, TimeUnit.SECONDS)
      .build()

  private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()

  suspend fun signInWithGoogle(activityContext: Context): Result<GoogleAccountInfo> {
    return try {
      val hostActivity = activityContext.findActivity() ?: activityContext
      val serverClientId = resolveWebClientId(hostActivity)
      require(serverClientId.isNotBlank()) { "Missing Google Web Client ID configuration" }

      val credentialManager = CredentialManager.create(hostActivity)
      val response =
        try {
          val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
          val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
          credentialManager.getCredential(hostActivity, request)
        } catch (e: GetCredentialCancellationException) {
          Log.w(TAG, "Google Sign-In cancelled/dismissed: ${e.errorMessage}", e)
          throw e
        } catch (e: NoCredentialException) {
          Log.w(TAG, "SIWG NoCredentialException; retrying with GetGoogleIdOption", e)
          requestWithGoogleIdOption(credentialManager, hostActivity, serverClientId)
        } catch (e: GetCredentialUnsupportedException) {
          Log.w(TAG, "SIWG Unsupported; retrying with GetGoogleIdOption", e)
          requestWithGoogleIdOption(credentialManager, hostActivity, serverClientId)
        } catch (e: GetCredentialProviderConfigurationException) {
          Log.w(TAG, "SIWG ProviderConfig error; retrying with GetGoogleIdOption", e)
          requestWithGoogleIdOption(credentialManager, hostActivity, serverClientId)
        }

      val credential = response.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        Result.success(
          GoogleAccountInfo(
            email = googleCred.id,
            displayName = googleCred.displayName,
            photoUrl = googleCred.profilePictureUri?.toString(),
          )
        )
      } else {
        throw IllegalStateException("Unexpected credential type: ${credential.type}")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Throwable) {
      Log.e(TAG, "signInWithGoogle failed: ${e.javaClass.simpleName}: ${e.message}", e)
      Result.failure(e)
    }
  }

  private suspend fun requestWithGoogleIdOption(
    credentialManager: CredentialManager,
    hostContext: Context,
    serverClientId: String,
  ): androidx.credentials.GetCredentialResponse {
    val googleIdOption =
      GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(serverClientId)
        .setAutoSelectEnabled(false)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    return credentialManager.getCredential(hostContext, request)
  }

  suspend fun signOutGoogle(activityContext: Context) {
    val host = activityContext.findActivity() ?: activityContext
    runCatching {
      CredentialManager.create(host).clearCredentialState(ClearCredentialStateRequest())
    }
  }

  suspend fun authorizeDriveAppData(activityContext: Context = context): Result<DriveAuthOutcome> {
    return try {
      val host = activityContext.findActivity() ?: context
      val authRequest =
        AuthorizationRequest.builder()
          .setRequestedScopes(
            listOf(Scope(DRIVE_APPDATA_SCOPE), Scope(CALENDAR_EVENTS_SCOPE))
          )
          .build()
      val authResult = awaitTask(Identity.getAuthorizationClient(host).authorize(authRequest))
      if (authResult.hasResolution()) {
        val intent = authResult.pendingIntent
        if (intent != null) {
          Result.success(DriveAuthOutcome.NeedsResolution(intent))
        } else {
          throw IllegalStateException("Missing Drive resolution intent")
        }
      } else {
        val token = authResult.accessToken ?: throw IllegalStateException("Missing access token")
        Result.success(DriveAuthOutcome.Ready(token))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Throwable) {
      Log.e(TAG, "authorizeDriveAppData failed: ${e.javaClass.simpleName}: ${e.message}", e)
      Result.failure(e)
    }
  }

  fun extractAccessTokenFromActivityResult(
    data: Intent?,
    activityContext: Context = context,
  ): Result<String> {
    return runCatching {
      val host = activityContext.findActivity() ?: context
      val authResult: AuthorizationResult =
        Identity.getAuthorizationClient(host).getAuthorizationResultFromIntent(data)
      authResult.accessToken ?: throw IllegalStateException("No access token in result")
    }
  }

  suspend fun tryGetSilentAccessToken(): Result<String> {
    return authorizeDriveAppData(context).mapCatching { outcome ->
      when (outcome) {
        is DriveAuthOutcome.Ready -> outcome.accessToken
        is DriveAuthOutcome.NeedsResolution ->
          throw IllegalStateException("User authorization required")
      }
    }
  }

  suspend fun uploadBackupToAppDataFolder(accessToken: String, jsonContent: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val existingFileId = findBackupFileId(accessToken)
        if (existingFileId != null) {
          val patchRequest =
            Request.Builder()
              .url(
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=media"
              )
              .addHeader("Authorization", "Bearer $accessToken")
              .patch(jsonContent.toRequestBody(jsonMediaType))
              .build()
          httpClient.newCall(patchRequest).execute().use { resp ->
            if (!resp.isSuccessful) {
              throw IOException("Drive update failed: HTTP ${resp.code}")
            }
          }
        } else {
          val metadataJson =
            JSONObject()
              .apply {
                put("name", BACKUP_FILE_NAME)
                put("parents", org.json.JSONArray().put("appDataFolder"))
              }
              .toString()

          val multipartBody =
            MultipartBody.Builder()
              .setType(MultipartBody.FORM)
              .addPart(
                okhttp3.Headers.headersOf(
                  "Content-Disposition",
                  "form-data; name=\"metadata\"",
                ),
                metadataJson.toRequestBody(jsonMediaType),
              )
              .addPart(
                okhttp3.Headers.headersOf(
                  "Content-Disposition",
                  "form-data; name=\"file\"",
                ),
                jsonContent.toRequestBody(jsonMediaType),
              )
              .build()

          val createRequest =
            Request.Builder()
              .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
              .addHeader("Authorization", "Bearer $accessToken")
              .post(multipartBody)
              .build()

          httpClient.newCall(createRequest).execute().use { resp ->
            if (!resp.isSuccessful) {
              throw IOException("Drive create failed: HTTP ${resp.code}")
            }
          }
        }
      }
    }

  suspend fun downloadBackupFromAppDataFolder(accessToken: String): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val fileId =
          findBackupFileId(accessToken)
            ?: throw NoSuchElementException("No backup found in Google Drive")
        val downloadRequest =
          Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(downloadRequest).execute().use { resp ->
          if (!resp.isSuccessful) {
            throw IOException("Drive download failed: HTTP ${resp.code}")
          }
          resp.body?.string() ?: throw IOException("Empty backup response")
        }
      }
    }

  private fun findBackupFileId(accessToken: String): String? {
    val queryUrl =
      "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D%27$BACKUP_FILE_NAME%27%20and%20trashed%3Dfalse&fields=files(id,name,modifiedTime)&pageSize=1"
    val request =
      Request.Builder()
        .url(queryUrl)
        .addHeader("Authorization", "Bearer $accessToken")
        .get()
        .build()

    httpClient.newCall(request).execute().use { resp ->
      if (!resp.isSuccessful) {
        throw IOException("Drive list failed: HTTP ${resp.code}")
      }
      val bodyStr = resp.body?.string().orEmpty()
      val files = JSONObject(bodyStr).optJSONArray("files") ?: return null
      if (files.length() == 0) return null
      return files.getJSONObject(0).getString("id")
    }
  }

  suspend fun upsertCalendarReminderEvent(
    accessToken: String,
    item: TodoItemEntity,
    timeZoneId: String = "Asia/Dhaka",
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val dateIso = item.reminderDateIso?.takeIf { it.isNotBlank() }
          ?: throw IllegalArgumentException("Missing reminder date")
        val timeHm = item.reminderTime?.takeIf { it.isNotBlank() }
          ?: throw IllegalArgumentException("Missing reminder time")

        val (startDateTime, endDateTime) =
          buildRfc3339StartEnd(dateIso = dateIso, timeHm = timeHm, timeZoneId = timeZoneId)

        val descriptionText = item.note.trim()

        val payload =
          JSONObject().apply {
            put("summary", item.title.trim())
            if (descriptionText.isNotBlank()) {
              put("description", descriptionText)
            }
            put(
              "start",
              JSONObject().apply {
                put("dateTime", startDateTime)
                put("timeZone", timeZoneId)
              },
            )
            put(
              "end",
              JSONObject().apply {
                put("dateTime", endDateTime)
                put("timeZone", timeZoneId)
              },
            )
            val recurrenceArr = org.json.JSONArray()
            item.repeatEnum.rrule?.let { recurrenceArr.put(it) }
            put("recurrence", recurrenceArr)
            put(
              "reminders",
              JSONObject().apply {
                put("useDefault", false)
                put(
                  "overrides",
                  org.json.JSONArray().put(
                    JSONObject().apply {
                      put("method", "popup")
                      put("minutes", 0)
                    }
                  ),
                )
              },
            )
          }

        val existingEventId = item.calendarEventId?.takeIf { it.isNotBlank() }
        if (existingEventId != null) {
          val patchReq =
            Request.Builder()
              .url("https://www.googleapis.com/calendar/v3/calendars/primary/events/$existingEventId")
              .addHeader("Authorization", "Bearer $accessToken")
              .patch(payload.toString().toRequestBody(jsonMediaType))
              .build()
          httpClient.newCall(patchReq).execute().use { resp ->
            if (resp.isSuccessful) {
              val json = JSONObject(resp.body?.string().orEmpty())
              return@runCatching json.optString("id", existingEventId).ifBlank { existingEventId }
            }
            if (resp.code != 404 && resp.code != 410) {
              throw IOException("Calendar update failed: HTTP ${resp.code}")
            }
          }
        }

        val createReq =
          Request.Builder()
            .url("https://www.googleapis.com/calendar/v3/calendars/primary/events")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(createReq).execute().use { resp ->
          if (!resp.isSuccessful) {
            throw IOException("Calendar create failed: HTTP ${resp.code}")
          }
          val json = JSONObject(resp.body?.string().orEmpty())
          json.getString("id")
        }
      }
    }

  suspend fun deleteCalendarReminderEvent(accessToken: String, eventId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        if (eventId.isBlank()) return@runCatching
        val req =
          Request.Builder()
            .url("https://www.googleapis.com/calendar/v3/calendars/primary/events/$eventId")
            .addHeader("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        httpClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful && resp.code != 404 && resp.code != 410) {
            throw IOException("Calendar delete failed: HTTP ${resp.code}")
          }
        }
      }
    }

  private fun buildRfc3339StartEnd(
    dateIso: String,
    timeHm: String,
    timeZoneId: String,
  ): Pair<String, String> {
    val dateParts = dateIso.split("-")
    val timeParts = timeHm.split(":")
    val year = dateParts.getOrNull(0)?.toIntOrNull() ?: 2026
    val month = (dateParts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val day = dateParts.getOrNull(2)?.toIntOrNull() ?: 1
    val hour = (timeParts.getOrNull(0)?.toIntOrNull() ?: 9).coerceIn(0, 23)
    val minute = (timeParts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)

    val tz = java.util.TimeZone.getTimeZone(timeZoneId)
    val cal = java.util.Calendar.getInstance(tz, java.util.Locale.US).apply {
      set(year, month, day, hour, minute, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val startStr = formatCalendarRfc3339(cal, tz)
    cal.add(java.util.Calendar.MINUTE, 30)
    val endStr = formatCalendarRfc3339(cal, tz)
    return startStr to endStr
  }

  private fun formatCalendarRfc3339(
    cal: java.util.Calendar,
    tz: java.util.TimeZone,
  ): String {
    val offsetMinutes = tz.getOffset(cal.timeInMillis) / 60000
    val sign = if (offsetMinutes >= 0) "+" else "-"
    val absMin = kotlin.math.abs(offsetMinutes)
    val offH = absMin / 60
    val offM = absMin % 60
    return String.format(
      java.util.Locale.US,
      "%04d-%02d-%02dT%02d:%02d:00%s%02d:%02d",
      cal.get(java.util.Calendar.YEAR),
      cal.get(java.util.Calendar.MONTH) + 1,
      cal.get(java.util.Calendar.DAY_OF_MONTH),
      cal.get(java.util.Calendar.HOUR_OF_DAY),
      cal.get(java.util.Calendar.MINUTE),
      sign,
      offH,
      offM,
    )
  }

  private suspend fun <T> awaitTask(task: com.google.android.gms.tasks.Task<T>): T =
    suspendCancellableCoroutine { cont ->
      task
        .addOnSuccessListener { result ->
          if (cont.isActive) cont.resume(result)
        }
        .addOnFailureListener { exc ->
          if (cont.isActive) cont.resumeWithException(exc)
        }
    }
}
