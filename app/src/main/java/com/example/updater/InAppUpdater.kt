package com.example.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.remote.HttpClientProvider
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.Request

data class ReleaseInfo(
  val tagName: String,
  val versionName: String,
  val releaseNotes: String,
  val apkDownloadUrl: String,
  val apkFileName: String,
  val apkSizeBytes: Long,
  val htmlUrl: String,
)

sealed interface UpdateCheckResult {
  data object UpToDate : UpdateCheckResult

  data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult

  data class Error(val message: String) : UpdateCheckResult
}

sealed interface DownloadState {
  data class Progress(val fraction: Float, val downloadedBytes: Long, val totalBytes: Long) :
    DownloadState

  data class Completed(val apkFile: File) : DownloadState

  data class Failed(val message: String) : DownloadState
}

sealed interface InstallLaunchResult {
  data object Launched : InstallLaunchResult

  data class NeedsUnknownSourcesPermission(val settingsIntent: Intent) : InstallLaunchResult

  data class Error(val message: String) : InstallLaunchResult
}

class InAppUpdater(private val context: Context) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  suspend fun checkLatestRelease(
    githubOwner: String,
    githubRepo: String,
    currentVersion: String = BuildConfig.VERSION_NAME,
  ): UpdateCheckResult =
    withContext(Dispatchers.IO) {
      val (owner, repo) = sanitizeOwnerRepo(githubOwner, githubRepo)
      if (owner.isBlank() || repo.isBlank()) {
        return@withContext UpdateCheckResult.Error("GitHub repository is not configured")
      }

      val apiUrl = "https://api.github.com/repos/$owner/$repo/releases/latest"
      runCatching {
          val request =
            Request.Builder()
              .url(apiUrl)
              .header("Accept", "application/vnd.github+json")
              .header("X-GitHub-Api-Version", "2022-11-28")
              .get()
              .build()

          val body =
            HttpClientProvider.client.newCall(request).execute().use { resp ->
              if (resp.code == 404) {
                return@withContext UpdateCheckResult.Error(
                  "Repository or release not found (HTTP 404) for $owner/$repo. Verify GitHub Owner & Repository."
                )
              }
              if (!resp.isSuccessful) {
                return@withContext UpdateCheckResult.Error("GitHub API HTTP ${resp.code}")
              }
              resp.body?.string() ?: return@withContext UpdateCheckResult.Error("Empty response")
            }

          val obj = json.parseToJsonElement(body).jsonObject
          val tagName = obj["tag_name"]?.jsonPrimitive?.contentOrNull ?: ""
          val cleanRemoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
          val releaseNotes = obj["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
          val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty()

          if (cleanRemoteVersion.isBlank() || compareSemVer(cleanRemoteVersion, currentVersion) <= 0) {
            return@withContext UpdateCheckResult.UpToDate
          }

          val assets = obj["assets"]?.jsonArray.orEmpty()
          val apkAsset =
            assets.firstOrNull { asset ->
              val name = asset.jsonObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
              name.endsWith(".apk", ignoreCase = true)
            }?.jsonObject
              ?: return@withContext UpdateCheckResult.Error("No .apk asset attached to release $tagName")

          val apkUrl =
            apkAsset["browser_download_url"]?.jsonPrimitive?.contentOrNull
              ?: return@withContext UpdateCheckResult.Error("Missing APK download URL")
          val apkName =
            apkAsset["name"]?.jsonPrimitive?.contentOrNull ?: "ElectroHunt-$tagName.apk"
          val apkSize = apkAsset["size"]?.jsonPrimitive?.longOrNull ?: -1L

          UpdateCheckResult.UpdateAvailable(
            ReleaseInfo(
              tagName = tagName,
              versionName = cleanRemoteVersion,
              releaseNotes = releaseNotes,
              apkDownloadUrl = apkUrl,
              apkFileName = apkName,
              apkSizeBytes = apkSize,
              htmlUrl = htmlUrl,
            )
          )
        }
        .getOrElse { UpdateCheckResult.Error(it.message ?: "Update check failed") }
    }

  fun downloadApk(downloadUrl: String, fileName: String): Flow<DownloadState> =
    flow {
        try {
          val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
          // Clean previous cached APKs
          updatesDir.listFiles()?.forEach { old ->
            if (old.name.endsWith(".apk")) old.delete()
          }
          val targetFile = File(updatesDir, fileName)

          val request = Request.Builder().url(downloadUrl).get().build()
          HttpClientProvider.downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
              emit(DownloadState.Failed("Download failed (HTTP ${response.code})"))
              return@flow
            }
            val body = response.body ?: run {
              emit(DownloadState.Failed("Empty download body"))
              return@flow
            }

            val totalBytes = body.contentLength()
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)

            body.byteStream().use { input ->
              FileOutputStream(targetFile).use { output ->
                var lastEmit = 0L
                while (true) {
                  val read = input.read(buffer)
                  if (read == -1) break
                  output.write(buffer, 0, read)
                  downloaded += read

                  val now = System.currentTimeMillis()
                  if (now - lastEmit >= 120L || downloaded == totalBytes) {
                    lastEmit = now
                    val fraction =
                      if (totalBytes > 0) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f)
                      else 0f
                    emit(DownloadState.Progress(fraction, downloaded, totalBytes))
                  }
                }
                output.flush()
              }
            }
            emit(DownloadState.Completed(targetFile))
          }
        } catch (e: Exception) {
          emit(DownloadState.Failed(e.message ?: "APK download failed"))
        }
      }
      .flowOn(Dispatchers.IO)

  fun launchApkInstall(apkFile: File): InstallLaunchResult {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
        val settingsIntent =
          Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
          ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return InstallLaunchResult.NeedsUnknownSourcesPermission(settingsIntent)
      }

      val uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
      val installIntent =
        Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "application/vnd.android.package-archive")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(installIntent)
      InstallLaunchResult.Launched
    } catch (e: Exception) {
      InstallLaunchResult.Error(e.message ?: "Unable to launch package installer")
    }
  }

  companion object {
    fun sanitizeOwnerRepo(rawOwner: String, rawRepo: String): Pair<String, String> {
      val cleanUrlOwnerRepo =
        rawOwner
          .trim()
          .removePrefix("https://github.com/")
          .removePrefix("http://github.com/")
          .removePrefix("github.com/")
          .trim('/')
      if (cleanUrlOwnerRepo.contains("/")) {
        val parts = cleanUrlOwnerRepo.split("/").filter { it.isNotBlank() }
        if (parts.size >= 2) {
          return parts[0] to parts[1].removeSuffix(".git")
        }
      }

      val owner = cleanUrlOwnerRepo.substringAfterLast("/").trim()
      val repo =
        rawRepo
          .trim()
          .removePrefix("https://github.com/")
          .removePrefix("http://github.com/")
          .removePrefix("github.com/")
          .trim('/')
          .substringAfterLast("/")
          .removeSuffix(".git")
          .trim()
      return owner to repo
    }

    fun compareSemVer(remote: String, local: String): Int {
      val rParts = remote.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
      val lParts = local.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
      val maxLen = maxOf(rParts.size, lParts.size)
      for (i in 0 until maxLen) {
        val r = rParts.getOrElse(i) { 0 }
        val l = lParts.getOrElse(i) { 0 }
        if (r != l) return r.compareTo(l)
      }
      return 0
    }
  }
}
