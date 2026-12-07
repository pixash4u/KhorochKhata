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
import com.example.util.ReceiptPhotoStorage
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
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
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object GoogleDriveConfig {
  const val WEB_CLIENT_ID =
    "168215351834-i5kf8p0cmbej4ku14m48n5nq59so8u99.apps.googleusercontent.com"
}

class DriveUnauthorizedException(message: String) : IOException(message)

class DriveRateOrQuotaException(val statusCode: Int, message: String) : IOException(message)

class DriveOfflineException(message: String, cause: Throwable? = null) : IOException(message, cause)

data class DriveBackupFileMeta(
  val fileId: String,
  val name: String,
  val modifiedTimeIso: String?,
)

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
    const val BACKUP_FILE_NAME = "backup.json"
    private const val LEGACY_BACKUP_FILE_NAME = "hisab-backup.json"
    const val MAX_BACKUP_VERSIONS = 3
    private const val RECEIPT_PHOTO_PREFIX = "receipt_"

    fun resolveWebClientId(context: Context): String {
      val configured = GoogleDriveConfig.WEB_CLIENT_ID.trim()
      if (configured.isNotBlank()) return configured
      val fromGoogleServices =
        runCatching { context.getString(R.string.default_web_client_id).trim() }.getOrDefault("")
      if (fromGoogleServices.isNotBlank()) return fromGoogleServices
      return runCatching { context.getString(R.string.google_web_client_id).trim() }
        .getOrDefault("")
    }

    fun isNetworkFailure(error: Throwable): Boolean {
      var cur: Throwable? = error
      while (cur != null) {
        if (
          cur is DriveOfflineException ||
            cur is UnknownHostException ||
            cur is ConnectException ||
            cur is SocketTimeoutException ||
            cur is SSLException
        ) {
          return true
        }
        cur = cur.cause
      }
      return false
    }

    fun formatSignInErrorMessage(
      error: Throwable,
      language: AppLanguage,
      packageName: String? = null,
    ): String {
      val resolvedPkg = packageName?.takeIf { it.isNotBlank() } ?: "com.aistudio.khorochkhata.bnxpqr"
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
        is GetCredentialProviderConfigurationException -> {
          if (language == AppLanguage.ENGLISH) {
            "Google setup incomplete (ProviderConfiguration). Register package $resolvedPkg and its SHA-1 in Google Cloud OAuth."
          } else {
            "Google সেটআপ অসম্পূর্ণ। প্যাকেজ $resolvedPkg এবং অ্যাপের SHA-1 OAuth কনসোলে যোগ করুন।"
          }
        }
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
        is IllegalArgumentException -> {
          if (error.message?.contains("Web Client ID", ignoreCase = true) == true) {
            if (language == AppLanguage.ENGLISH) {
              "Google setup incomplete: missing Web Client ID for package $resolvedPkg."
            } else {
              "Google সেটআপ অসম্পূর্ণ: Web Client ID সেট করা নেই (প্যাকেজ: $resolvedPkg)।"
            }
          } else {
            val detail = error.localizedMessage ?: error::class.java.simpleName
            if (language == AppLanguage.ENGLISH) "Google sign-in failed: $detail"
            else "Google সাইন-ইন ব্যর্থ হয়েছে: $detail"
          }
        }
        is GetCredentialException -> {
          val detail = error.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: error.type
          if (detail.contains("developer", ignoreCase = true) ||
            detail.contains("10") ||
            detail.contains("SHA", ignoreCase = true)
          ) {
            if (language == AppLanguage.ENGLISH) {
              "Google setup incomplete ($detail). Verify package $resolvedPkg and SHA-1."
            } else {
              "Google সেটআপ অসম্পূর্ণ ($detail)। প্যাকেজ $resolvedPkg ও SHA-1 যাচাই করুন।"
            }
          } else if (language == AppLanguage.ENGLISH) {
            "Google sign-in failed: $detail"
          } else {
            "Google সাইন-ইন ব্যর্থ হয়েছে: $detail"
          }
        }
        is ApiException ->
          formatApiException(error, isDrive = false, language = language, packageName = resolvedPkg)
        else -> {
          if (isNetworkFailure(error)) {
            if (language == AppLanguage.ENGLISH) "No internet connection. Check your network."
            else "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"
          } else {
            val detail = error.localizedMessage?.takeIf { it.isNotBlank() } ?: error::class.java.simpleName
            if (language == AppLanguage.ENGLISH) {
              "Google sign-in failed: $detail"
            } else {
              "Google সাইন-ইন ব্যর্থ হয়েছে: $detail"
            }
          }
        }
      }
    }

    fun formatDriveErrorMessage(
      error: Throwable,
      language: AppLanguage,
      packageName: String? = null,
    ): String {
      val resolvedPkg = packageName?.takeIf { it.isNotBlank() } ?: "com.aistudio.khorochkhata.bnxpqr"
      return when (error) {
        is DriveUnauthorizedException -> {
          if (language == AppLanguage.ENGLISH) {
            "Google Drive authorization expired. Please sign in or authorize again."
          } else {
            "Google Drive অনুমতি মেয়াদোত্তীর্ণ হয়েছে। আবার অনুমতি দিন।"
          }
        }
        is DriveRateOrQuotaException -> {
          if (language == AppLanguage.ENGLISH) {
            "Google Drive quota or permission limit reached (HTTP ${error.statusCode})."
          } else {
            "Google Drive কোটা বা অনুমতি সীমা পূর্ণ হয়েছে (HTTP ${error.statusCode})।"
          }
        }
        is ApiException ->
          formatApiException(error, isDrive = true, language = language, packageName = resolvedPkg)
        else -> {
          if (isNetworkFailure(error)) {
            if (language == AppLanguage.ENGLISH) "Backup failed. Check your internet connection."
            else "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন"
          } else {
            val detail = error.localizedMessage?.takeIf { it.isNotBlank() } ?: error::class.java.simpleName
            if (language == AppLanguage.ENGLISH) {
              "Google Drive authorization failed: $detail"
            } else {
              "Google Drive অনুমোদন ব্যর্থ হয়েছে: $detail"
            }
          }
        }
      }
    }

    private fun formatApiException(
      error: ApiException,
      isDrive: Boolean,
      language: AppLanguage,
      packageName: String,
    ): String {
      val code = error.statusCode
      val codeName = CommonStatusCodes.getStatusCodeString(code)
      if (code == CommonStatusCodes.DEVELOPER_ERROR || code == 12500) {
        return if (language == AppLanguage.ENGLISH) {
          "Google setup incomplete (code $code: $codeName). Register package $packageName and its SHA-1 in Google Cloud OAuth."
        } else {
          "Google সেটআপ অসম্পূর্ণ (কোড $code: $codeName)। প্যাকেজ $packageName এবং SHA-1 OAuth কনসোলে যোগ করুন।"
        }
      }
      if (code == CommonStatusCodes.NETWORK_ERROR) {
        return if (language == AppLanguage.ENGLISH) {
          "No internet connection (code $code: $codeName)."
        } else {
          "ব্যাকআপ হয়নি, ইন্টারনেট দেখুন (কোড $code)।"
        }
      }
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
  private val jpegMediaType = "image/jpeg".toMediaType()

  fun isPlayServicesAvailable(): Boolean {
    return runCatching {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) ==
          ConnectionResult.SUCCESS
      }
      .getOrDefault(false)
  }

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
    return authorizeScopes(activityContext, listOf(Scope(DRIVE_APPDATA_SCOPE)))
  }

  suspend fun authorizeCalendarEvents(activityContext: Context = context): Result<DriveAuthOutcome> {
    return authorizeScopes(activityContext, listOf(Scope(CALENDAR_EVENTS_SCOPE)))
  }

  private suspend fun authorizeScopes(
    activityContext: Context,
    scopes: List<Scope>,
  ): Result<DriveAuthOutcome> {
    return try {
      val host = activityContext.findActivity() ?: context
      val authRequest = AuthorizationRequest.builder().setRequestedScopes(scopes).build()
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
      Log.e(TAG, "authorizeScopes failed: ${e.javaClass.simpleName}: ${e.message}", e)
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
          throw DriveUnauthorizedException("User authorization required")
      }
    }
  }

  suspend fun tryGetSilentCalendarAccessToken(): Result<String> {
    return authorizeCalendarEvents(context).mapCatching { outcome ->
      when (outcome) {
        is DriveAuthOutcome.Ready -> outcome.accessToken
        is DriveAuthOutcome.NeedsResolution ->
          throw IllegalStateException("User calendar authorization required")
      }
    }
  }

  suspend fun getLatestBackupMetadata(accessToken: String): Result<DriveBackupFileMeta?> =
    withContext(Dispatchers.IO) {
      runCatching {
        findLatestBackupMeta(accessToken)
      }
    }

  suspend fun uploadBackupToAppDataFolder(accessToken: String, jsonContent: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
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

        executeDriveCall(createRequest) { resp ->
          if (!resp.isSuccessful) {
            throwHttpDriveException("Drive create failed", resp.code)
          }
        }

        // Retain strictly the latest 3 versions of backup.json in appDataFolder
        val versions = listAppDataFilesByName(accessToken, BACKUP_FILE_NAME, pageSize = 20)
        if (versions.size > MAX_BACKUP_VERSIONS) {
          versions.drop(MAX_BACKUP_VERSIONS).forEach { stale ->
            runCatching { deleteDriveFile(accessToken, stale.fileId) }
          }
        }
      }
    }

  suspend fun downloadBackupFromAppDataFolder(accessToken: String): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val latest =
          findLatestBackupMeta(accessToken)
            ?: throw NoSuchElementException("No backup found in Google Drive")
        val downloadRequest =
          Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/${latest.fileId}?alt=media")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        executeDriveCall(downloadRequest) { resp ->
          if (!resp.isSuccessful) {
            throwHttpDriveException("Drive download failed", resp.code)
          }
          resp.body?.string() ?: throw IOException("Empty backup response")
        }
      }
    }

  suspend fun syncReceiptPhotosToDrive(
    accessToken: String,
    expenses: List<ExpenseEntity>,
    debts: List<DebtEntity> = emptyList(),
    shops: List<com.example.data.ShopEntity> = emptyList(),
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      runCatching {
        val filesToUpload = linkedMapOf<String, File>()
        val allAttachments =
          expenses.flatMap { it.receiptPhotos } +
            debts.flatMap { it.photos } +
            shops.flatMap { it.photos }
        allAttachments.forEach { attachment ->
          val photoFile = ReceiptPhotoStorage.resolveExistingPhotoFile(context, attachment)
          if (photoFile != null && photoFile.exists()) {
            val safeName = File(attachment.fileName.ifBlank { photoFile.name }).name
            if (safeName.isNotBlank()) {
              filesToUpload.putIfAbsent("$RECEIPT_PHOTO_PREFIX$safeName", photoFile)
            }
          }
          val thumbFile = ReceiptPhotoStorage.resolveExistingThumbFile(context, attachment)
          if (thumbFile != null && thumbFile.exists() && thumbFile != photoFile) {
            val baseName = File(attachment.fileName.ifBlank { thumbFile.name }).name
            val thumbName = ReceiptPhotoStorage.thumbFileNameFor(baseName)
            if (thumbName.isNotBlank()) {
              filesToUpload.putIfAbsent("$RECEIPT_PHOTO_PREFIX$thumbName", thumbFile)
            }
          }
        }
        if (filesToUpload.isEmpty()) return@runCatching 0

        val existingNames = listAllReceiptPhotoNamesMap(accessToken).keys
        var uploadedCount = 0
        filesToUpload.forEach { (driveName, localFile) ->
          if (driveName !in existingNames) {
            uploadBinaryToAppDataFolder(accessToken, driveName, localFile)
            uploadedCount++
          }
        }
        uploadedCount
      }
    }

  suspend fun downloadMissingReceiptPhotosFromDrive(
    accessToken: String,
    expenses: List<ExpenseEntity>,
    debts: List<DebtEntity> = emptyList(),
    shops: List<com.example.data.ShopEntity> = emptyList(),
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      runCatching {
        val neededNames = linkedSetOf<String>()
        val targetDir = ReceiptPhotoStorage.receiptPhotosDir(context)
        val allAttachments =
          expenses.flatMap { it.receiptPhotos } +
            debts.flatMap { it.photos } +
            shops.flatMap { it.photos }
        allAttachments.forEach { attachment ->
          val safeName = File(attachment.fileName.ifBlank { attachment.photoPath }).name
          if (safeName.isNotBlank()) {
            val localPhoto = File(targetDir, safeName)
            if (!localPhoto.exists() || localPhoto.length() == 0L) {
              neededNames.add(safeName)
            }
            val thumbName = ReceiptPhotoStorage.thumbFileNameFor(safeName)
            val localThumb = File(targetDir, thumbName)
            if (!localThumb.exists() || localThumb.length() == 0L) {
              neededNames.add(thumbName)
            }
          }
        }
        if (neededNames.isEmpty()) return@runCatching 0

        val driveMap = listAllReceiptPhotoNamesMap(accessToken)
        var downloadedCount = 0
        val downloadedPhotos = mutableListOf<File>()
        neededNames.forEach { localName ->
          val fileId = driveMap["$RECEIPT_PHOTO_PREFIX$localName"] ?: return@forEach
          val destFile = File(targetDir, localName)
          if (destFile.canonicalPath.startsWith(targetDir.canonicalPath)) {
            downloadBinaryFile(accessToken, fileId, destFile)
            downloadedCount++
            if (!localName.endsWith("_thumb.jpg", ignoreCase = true)) {
              downloadedPhotos.add(destFile)
            }
          }
        }
        downloadedPhotos.forEach { photo ->
          val thumbFile = File(targetDir, ReceiptPhotoStorage.thumbFileNameFor(photo.name))
          if (!thumbFile.exists()) {
            ReceiptPhotoStorage.ensureThumbnailForLocalPhoto(context, photo, thumbFile)
          }
        }
        downloadedCount
      }
    }

  private fun findLatestBackupMeta(accessToken: String): DriveBackupFileMeta? {
    val primary = listAppDataFilesByName(accessToken, BACKUP_FILE_NAME, pageSize = 5)
    if (primary.isNotEmpty()) return primary.first()
    val legacy = listAppDataFilesByName(accessToken, LEGACY_BACKUP_FILE_NAME, pageSize = 1)
    return legacy.firstOrNull()
  }

  private fun listAppDataFilesByName(
    accessToken: String,
    fileName: String,
    pageSize: Int,
  ): List<DriveBackupFileMeta> {
    val rawQ = "name='$fileName' and trashed=false"
    val encodedQ = URLEncoder.encode(rawQ, "UTF-8")
    val queryUrl =
      "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$encodedQ&orderBy=modifiedTime%20desc&fields=files(id,name,modifiedTime)&pageSize=$pageSize"
    val request =
      Request.Builder()
        .url(queryUrl)
        .addHeader("Authorization", "Bearer $accessToken")
        .get()
        .build()

    return executeDriveCall(request) { resp ->
      if (!resp.isSuccessful) {
        throwHttpDriveException("Drive list failed", resp.code)
      }
      val bodyStr = resp.body?.string().orEmpty()
      val files = JSONObject(bodyStr).optJSONArray("files") ?: return@executeDriveCall emptyList()
      buildList {
        for (i in 0 until files.length()) {
          val obj = files.optJSONObject(i) ?: continue
          val id = obj.optString("id", "").trim()
          val name = obj.optString("name", "").trim()
          val modified =
            if (obj.isNull("modifiedTime")) null
            else obj.optString("modifiedTime", "").ifBlank { null }
          if (id.isNotBlank()) {
            add(DriveBackupFileMeta(fileId = id, name = name, modifiedTimeIso = modified))
          }
        }
      }
    }
  }

  private fun listAllReceiptPhotoNamesMap(accessToken: String): Map<String, String> {
    val map = linkedMapOf<String, String>()
    var pageToken: String? = null
    val encodedQ = URLEncoder.encode("name contains '$RECEIPT_PHOTO_PREFIX' and trashed=false", "UTF-8")
    do {
      val tokenPart =
        if (!pageToken.isNullOrBlank()) "&pageToken=${URLEncoder.encode(pageToken, "UTF-8")}" else ""
      val url =
        "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$encodedQ&fields=nextPageToken,files(id,name)&pageSize=200$tokenPart"
      val req =
        Request.Builder()
          .url(url)
          .addHeader("Authorization", "Bearer $accessToken")
          .get()
          .build()
      pageToken =
        executeDriveCall(req) { resp ->
          if (!resp.isSuccessful) {
            throwHttpDriveException("Drive photo list failed", resp.code)
          }
          val root = JSONObject(resp.body?.string().orEmpty())
          val arr = root.optJSONArray("files")
          if (arr != null) {
            for (i in 0 until arr.length()) {
              val item = arr.optJSONObject(i) ?: continue
              val id = item.optString("id", "").trim()
              val name = item.optString("name", "").trim()
              if (id.isNotBlank() && name.startsWith(RECEIPT_PHOTO_PREFIX)) {
                map.putIfAbsent(name, id)
              }
            }
          }
          if (root.isNull("nextPageToken")) null else root.optString("nextPageToken", "").ifBlank { null }
        }
    } while (!pageToken.isNullOrBlank())
    return map
  }

  private fun uploadBinaryToAppDataFolder(accessToken: String, driveName: String, file: File) {
    val metadataJson =
      JSONObject()
        .apply {
          put("name", driveName)
          put("parents", org.json.JSONArray().put("appDataFolder"))
        }
        .toString()
    val multipartBody =
      MultipartBody.Builder()
        .setType(MultipartBody.FORM)
        .addPart(
          okhttp3.Headers.headersOf("Content-Disposition", "form-data; name=\"metadata\""),
          metadataJson.toRequestBody(jsonMediaType),
        )
        .addPart(
          okhttp3.Headers.headersOf("Content-Disposition", "form-data; name=\"file\""),
          file.asRequestBody(jpegMediaType),
        )
        .build()
    val req =
      Request.Builder()
        .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
        .addHeader("Authorization", "Bearer $accessToken")
        .post(multipartBody)
        .build()
    executeDriveCall(req) { resp ->
      if (!resp.isSuccessful) {
        throwHttpDriveException("Drive photo upload failed", resp.code)
      }
    }
  }

  private fun downloadBinaryFile(accessToken: String, fileId: String, destFile: File) {
    val req =
      Request.Builder()
        .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
        .addHeader("Authorization", "Bearer $accessToken")
        .get()
        .build()
    executeDriveCall(req) { resp ->
      if (!resp.isSuccessful) {
        throwHttpDriveException("Drive photo download failed", resp.code)
      }
      val body = resp.body ?: throw IOException("Empty photo response")
      FileOutputStream(destFile).use { fos ->
        body.byteStream().use { input -> input.copyTo(fos) }
        fos.flush()
      }
    }
  }

  private fun deleteDriveFile(accessToken: String, fileId: String) {
    val req =
      Request.Builder()
        .url("https://www.googleapis.com/drive/v3/files/$fileId")
        .addHeader("Authorization", "Bearer $accessToken")
        .delete()
        .build()
    executeDriveCall(req) { resp ->
      if (!resp.isSuccessful && resp.code != 404) {
        throwHttpDriveException("Drive delete failed", resp.code)
      }
    }
  }

  private inline fun <T> executeDriveCall(
    request: Request,
    block: (okhttp3.Response) -> T,
  ): T {
    try {
      return httpClient.newCall(request).execute().use(block)
    } catch (e: DriveUnauthorizedException) {
      throw e
    } catch (e: DriveRateOrQuotaException) {
      throw e
    } catch (e: UnknownHostException) {
      throw DriveOfflineException("Offline", e)
    } catch (e: ConnectException) {
      throw DriveOfflineException("Connection failed", e)
    } catch (e: SocketTimeoutException) {
      throw DriveOfflineException("Connection timeout", e)
    } catch (e: SSLException) {
      throw DriveOfflineException("Network error", e)
    }
  }

  private fun throwHttpDriveException(action: String, code: Int): Nothing {
    when (code) {
      401 -> throw DriveUnauthorizedException("$action: HTTP 401")
      403, 429 -> throw DriveRateOrQuotaException(code, "$action: HTTP $code")
      else -> throw IOException("$action: HTTP $code")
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
