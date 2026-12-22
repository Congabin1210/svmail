package vn.io.zy.svmail.model

data class ActiveMail(
    val email: String,
    val name: String,
    val token: String,
    val domain: String,
    val rentedAt: Long = System.currentTimeMillis()
)

data class MailMessage(
    val id: String,
    val subject: String,
    val sender: String,
    val date: String,
    val deliveredTo: String,
    val otp: String,
    val snippet: String
)

data class InboxResponse(
    val email: String,
    val total: Int,
    val messages: List<MailMessage>
)

data class ReturnMailResponse(
    val message: String,
    val emailDaTra: String,
    val deleted: Boolean,
    val verified: Boolean
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val httpCode: Int = 0) : ApiResult<Nothing>()
}
