package vn.io.zy.svmail.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import vn.io.zy.svmail.model.ActiveMail
import vn.io.zy.svmail.model.ApiResult
import vn.io.zy.svmail.model.InboxResponse
import vn.io.zy.svmail.model.MailMessage
import vn.io.zy.svmail.model.ReturnMailResponse
import java.io.IOException
import java.util.concurrent.TimeUnit

class SvMailApi {

    companion object {
        const val PUBLIC_BASE_URL = "https://mail.zy.io.vn/api"
        const val INTERNAL_BASE_URL = "https://mail.zy.io.vn/api-noibo"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun thueMail(apiKey: String, baseUrl: String = PUBLIC_BASE_URL): ApiResult<ActiveMail> =
        postRequest(
            baseUrl = baseUrl,
            endpoint = "/thue",
            apiKey = apiKey,
            jsonBody = null
        ) { json ->
            val data = json.getJSONObject("data")
            ActiveMail(
                email = data.optString("email"),
                name = data.optString("name"),
                token = data.optString("token"),
                domain = data.optString("domain")
            )
        }

    suspend fun thueLaiMail(apiKey: String, oldToken: String, baseUrl: String = PUBLIC_BASE_URL): ApiResult<ActiveMail> {
        val body = JSONObject().put("token", oldToken.trim())
        return postRequest(
            baseUrl = baseUrl,
            endpoint = "/thuelai",
            apiKey = apiKey,
            jsonBody = body
        ) { json ->
            val data = json.getJSONObject("data")
            ActiveMail(
                email = data.optString("email"),
                name = data.optString("name"),
                token = data.optString("token", oldToken.trim()),
                domain = data.optString("domain")
            )
        }
    }

    suspend fun docMail(apiKey: String, token: String, baseUrl: String = PUBLIC_BASE_URL): ApiResult<InboxResponse> {
        val body = JSONObject().put("token", token.trim())
        return postRequest(
            baseUrl = baseUrl,
            endpoint = "/doc",
            apiKey = apiKey,
            jsonBody = body
        ) { json ->
            val data = json.getJSONObject("data")
            val messagesArray = data.optJSONArray("messages")
            val messages = mutableListOf<MailMessage>()
            if (messagesArray != null) {
                for (i in 0 until messagesArray.length()) {
                    val item = messagesArray.getJSONObject(i)
                    messages.add(
                        MailMessage(
                            id = item.optString("id"),
                            subject = item.optString("subject"),
                            sender = item.optString("sender"),
                            date = item.optString("date"),
                            deliveredTo = item.optString("delivered_to"),
                            otp = item.optString("otp"),
                            snippet = item.optString("snippet")
                        )
                    )
                }
            }
            InboxResponse(
                email = data.optString("email"),
                total = data.optInt("total", messages.size),
                messages = messages
            )
        }
    }

    suspend fun traMail(apiKey: String, baseUrl: String = PUBLIC_BASE_URL): ApiResult<ReturnMailResponse> =
        postRequest(
            baseUrl = baseUrl,
            endpoint = "/tra",
            apiKey = apiKey,
            jsonBody = null
        ) { json ->
            val data = json.optJSONObject("data")
            ReturnMailResponse(
                message = json.optString("message", "Đã trả mail thành công"),
                emailDaTra = data?.optString("email_da_tra").orEmpty(),
                deleted = data?.optBoolean("deleted", false) ?: false,
                verified = data?.optBoolean("verified", false) ?: false
            )
        }

    private suspend fun <T> postRequest(
        baseUrl: String,
        endpoint: String,
        apiKey: String,
        jsonBody: JSONObject?,
        parser: (JSONObject) -> T
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isEmpty()) {
            return@withContext ApiResult.Error("Vui lòng nhập API Key trước khi thực hiện.", 0)
        }

        val requestBody = (jsonBody?.toString() ?: "")
            .toRequestBody(if (jsonBody != null) JSON_MEDIA_TYPE else null)

        val request = Request.Builder()
            .url("${baseUrl.trim().trimEnd('/')}$endpoint")
            .addHeader("X-API-Key", key)
            .apply {
                if (jsonBody != null) {
                    addHeader("Content-Type", "application/json")
                }
            }
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                val json = try {
                    if (rawBody.isNotBlank()) JSONObject(rawBody) else null
                } catch (_: Exception) {
                    null
                }

                if (!response.isSuccessful) {
                    val serverMsg = json?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: json?.optString("error")?.takeIf { it.isNotBlank() }
                    val friendlyMsg = serverMsg ?: mapHttpError(response.code)
                    return@withContext ApiResult.Error(friendlyMsg, response.code)
                }

                if (json == null) {
                    return@withContext ApiResult.Error("Phản hồi rỗng từ máy chủ.", response.code)
                }

                val status = json.optString("status")
                if (status.isNotEmpty() && !status.equals("success", ignoreCase = true)) {
                    val msg = json.optString("message").ifBlank { "Yêu cầu không thành công." }
                    return@withContext ApiResult.Error(msg, response.code)
                }

                ApiResult.Success(parser(json))
            }
        } catch (e: IOException) {
            ApiResult.Error("Lỗi kết nối mạng: ${e.localizedMessage ?: "Không thể kết nối máy chủ"}")
        } catch (e: Exception) {
            ApiResult.Error("Lỗi xử lý dữ liệu: ${e.localizedMessage ?: "Không xác định"}")
        }
    }

    private fun mapHttpError(code: Int): String = when (code) {
        400 -> "Yêu cầu không hợp lệ (có thể chưa thuê mail hoặc đang giữ mail cũ)."
        401 -> "Key không hợp lệ hoặc chưa được kích hoạt (401)."
        403 -> "Key đã hết hạn, hết lượt hoặc bị thu hồi (403)."
        429 -> "Bạn đã gửi quá nhiều yêu cầu (vượt 120 req/phút). Vui lòng chờ 1 phút."
        503 -> "Server mail đang bảo trì, vui lòng thử lại sau."
        else -> "Lỗi máy chủ (HTTP $code)."
    }
}
