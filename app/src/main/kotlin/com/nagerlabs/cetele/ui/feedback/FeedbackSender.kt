package com.nagerlabs.cetele.ui.feedback

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Geri bildirimi uygulama içinden gönderir.
 *
 * Kurulum: https://formspree.io adresinden ücretsiz bir form oluşturun
 * (form e-postalarınıza iletilir), uç nokta adresini [ENDPOINT] sabitine
 * yapıştırın (örn. "https://formspree.io/f/abcdwxyz").
 * Boş bırakılırsa gönderim cihazın e-posta uygulamasına düşer.
 */
object FeedbackSender {

  private const val ENDPOINT = "https://formspree.io/f/mljnblzk"

  sealed interface Result {
    data object Sent : Result
    data object NotConfigured : Result
    data object Failed : Result
  }

  suspend fun send(
    category: String,
    name: String,
    message: String,
    deviceInfo: String,
    subject: String,
  ): Result {
    if (ENDPOINT.isBlank()) return Result.NotConfigured
    return withContext(Dispatchers.IO) {
      try {
        val body =
          listOf(
            "category" to category,
            "name" to name,
            "message" to message,
            "device" to deviceInfo,
            "_subject" to subject,
          ).joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, "UTF-8")}=${URLEncoder.encode(value, "UTF-8")}"
          }
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          doOutput = true
          connectTimeout = 10_000
          readTimeout = 10_000
          setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
          setRequestProperty("Accept", "application/json")
        }
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        connection.disconnect()
        if (code in 200..299) Result.Sent else Result.Failed
      } catch (e: Exception) {
        Result.Failed
      }
    }
  }
}
