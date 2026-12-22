package vn.io.zy.svmail.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import vn.io.zy.svmail.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.io.zy.svmail.data.LocalStorage
import vn.io.zy.svmail.data.SvMailApi
import vn.io.zy.svmail.model.ActiveMail
import vn.io.zy.svmail.model.ApiResult
import vn.io.zy.svmail.model.MailMessage
import vn.io.zy.svmail.ui.theme.CardBorder
import vn.io.zy.svmail.ui.theme.ErrorBg
import vn.io.zy.svmail.ui.theme.ErrorRed
import vn.io.zy.svmail.ui.theme.PrimaryBlue
import vn.io.zy.svmail.ui.theme.PrimaryContainer
import vn.io.zy.svmail.ui.theme.SuccessBg
import vn.io.zy.svmail.ui.theme.SuccessGreen
import vn.io.zy.svmail.ui.theme.SurfaceGray
import vn.io.zy.svmail.ui.theme.TextPrimary
import vn.io.zy.svmail.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SvMailScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = remember { SvMailApi() }
    val storage = remember { LocalStorage(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var apiKey by remember { mutableStateOf(storage.getApiKey()) }
    var selectedBaseUrl by remember { mutableStateOf(storage.getBaseUrl()) }
    var showApiKey by remember { mutableStateOf(false) }
    var activeMail by remember { mutableStateOf(storage.getActiveMail()) }
    var history by remember { mutableStateOf(storage.getHistory()) }
    var messages by remember { mutableStateOf<List<MailMessage>>(emptyList()) }
    var oldTokenInput by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var autoRefresh by remember { mutableStateOf(false) }
    var showReturnDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // text, isError
    var lastCheckedTime by remember { mutableStateOf<String?>(null) }

    fun nowLabel(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Đã sao chép $label", Toast.LENGTH_SHORT).show()
    }

    fun showError(message: String) {
        statusBanner = message to true
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun showSuccess(message: String) {
        statusBanner = message to false
    }

    suspend fun refreshInbox(silent: Boolean = false) {
        val mail = activeMail ?: return
        if (apiKey.isBlank()) {
            if (!silent) showError("Vui lòng nhập API Key.")
            return
        }
        if (!silent) isLoading = true
        when (val result = api.docMail(apiKey, mail.token, selectedBaseUrl)) {
            is ApiResult.Success -> {
                messages = result.data.messages
                lastCheckedTime = nowLabel()
                if (!silent) {
                    if (messages.isEmpty()) {
                        showSuccess("Chưa có mail mới. Đã kiểm tra lúc $lastCheckedTime.")
                    } else {
                        showSuccess("Đã tải ${messages.size} email.")
                    }
                }
            }
            is ApiResult.Error -> {
                if (!silent || result.httpCode in listOf(401, 403, 429)) {
                    showError(result.message)
                    if (result.httpCode in listOf(401, 403, 429)) {
                        autoRefresh = false
                    }
                }
            }
        }
        if (!silent) isLoading = false
    }

    // Tự động kiểm tra hộp thư mỗi 5 giây khi bật autoRefresh
    LaunchedEffect(autoRefresh, activeMail?.token, apiKey, selectedBaseUrl) {
        if (autoRefresh && activeMail != null && apiKey.isNotBlank()) {
            while (autoRefresh && activeMail != null) {
                refreshInbox(silent = true)
                delay(5000L)
            }
        }
    }

    fun handleRentNew() {
        storage.saveApiKey(apiKey)
        scope.launch {
            isLoading = true
            when (val result = api.thueMail(apiKey, selectedBaseUrl)) {
                is ApiResult.Success -> {
                    activeMail = result.data
                    storage.saveActiveMail(result.data)
                    history = storage.getHistory()
                    messages = emptyList()
                    lastCheckedTime = null
                    showSuccess("Đã thuê thành công: ${result.data.email}")
                }
                is ApiResult.Error -> showError(result.message)
            }
            isLoading = false
        }
    }

    fun handleRentAgain(token: String) {
        val cleanToken = token.trim()
        if (cleanToken.isEmpty()) {
            showError("Vui lòng nhập token cũ để thuê lại.")
            return
        }
        storage.saveApiKey(apiKey)
        scope.launch {
            isLoading = true
            when (val result = api.thueLaiMail(apiKey, cleanToken, selectedBaseUrl)) {
                is ApiResult.Success -> {
                    activeMail = result.data
                    storage.saveActiveMail(result.data)
                    history = storage.getHistory()
                    messages = emptyList()
                    oldTokenInput = ""
                    showSuccess("Đã thuê lại thành công: ${result.data.email}")
                    refreshInbox(silent = true)
                }
                is ApiResult.Error -> showError(result.message)
            }
            isLoading = false
        }
    }

    fun handleReturnMail() {
        scope.launch {
            isLoading = true
            autoRefresh = false
            when (val result = api.traMail(apiKey, selectedBaseUrl)) {
                is ApiResult.Success -> {
                    activeMail = null
                    storage.saveActiveMail(null)
                    messages = emptyList()
                    lastCheckedTime = null
                    showSuccess(result.data.message)
                }
                is ApiResult.Error -> showError(result.message)
            }
            isLoading = false
        }
    }

    Scaffold(
        containerColor = SurfaceGray,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.svmail_logo),
                            contentDescription = "SVMAIL Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "SVMAIL",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Quản lý mail & lấy mã OTP",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showHistoryDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Lịch sử token",
                            tint = TextPrimary
                        )
                    }
                    IconButton(onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://mail.zy.io.vn/"))
                            context.startActivity(intent)
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = "Kiểm tra key",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: API Key
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "API Key (X-API-Key)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = {
                                apiKey = it
                                storage.saveApiKey(it)
                            },
                            placeholder = { Text("Dán API Key của bạn vào đây...") },
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Hiện/ẩn key"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Khu vực API",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = selectedBaseUrl == SvMailApi.PUBLIC_BASE_URL,
                                onClick = {
                                    selectedBaseUrl = SvMailApi.PUBLIC_BASE_URL
                                    storage.saveBaseUrl(SvMailApi.PUBLIC_BASE_URL)
                                    showSuccess("Đã chuyển sang API Khách hàng (/api)")
                                },
                                label = { Text("Khách (/api)", fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedBaseUrl == SvMailApi.INTERNAL_BASE_URL,
                                onClick = {
                                    selectedBaseUrl = SvMailApi.INTERNAL_BASE_URL
                                    storage.saveBaseUrl(SvMailApi.INTERNAL_BASE_URL)
                                    showSuccess("Đã chuyển sang API Nội bộ (/api-noibo)")
                                },
                                label = { Text("Nội bộ (/api-noibo)", fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Endpoint: $selectedBaseUrl",
                            fontSize = 11.sp,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Status Banner
            statusBanner?.let { (text, isError) ->
                item {
                    Surface(
                        color = if (isError) ErrorBg else SuccessBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isError) ErrorRed.copy(alpha = 0.35f) else SuccessGreen.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = text,
                            color = if (isError) ErrorRed else SuccessGreen,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // Card 2: Active Mail or Rent Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (activeMail == null) {
                            Text(
                                text = "Chưa có mail đang thuê",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Mỗi key giữ tối đa 1 mail cùng lúc. Bấm thuê mới hoặc nhập token cũ để dùng lại.",
                                fontSize = 13.sp,
                                color = TextSecondary
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = { handleRentNew() },
                                enabled = !isLoading,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Thuê mail mới (/thue)")
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = CardBorder)
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Thuê lại mail đã trả (/thuelai)",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = oldTokenInput,
                                    onValueChange = { oldTokenInput = it },
                                    placeholder = { Text("Nhập token cũ...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                OutlinedButton(
                                    onClick = { handleRentAgain(oldTokenInput) },
                                    enabled = !isLoading && oldTokenInput.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(54.dp)
                                ) {
                                    Text("Thuê lại")
                                }
                            }
                        } else {
                            val mail = activeMail!!
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Mail đang thuê",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = SuccessGreen
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                if (mail.domain.isNotBlank()) {
                                    Surface(
                                        color = PrimaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = mail.domain,
                                            fontSize = 11.sp,
                                            color = PrimaryBlue,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Email row
                            Surface(
                                color = SurfaceGray,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mail.email,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = TextPrimary,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        if (mail.name.isNotBlank()) {
                                            Text(
                                                text = mail.name,
                                                fontSize = 12.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    IconButton(onClick = { copyText("email", mail.email) }) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy email",
                                            tint = PrimaryBlue
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Token row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Token: ${mail.token}",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { copyText("token", mail.token) }) {
                                    Text("Copy", fontSize = 12.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Actions row
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { scope.launch { refreshInbox(silent = false) } },
                                    enabled = !isLoading,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Đọc mail (/doc)")
                                }

                                OutlinedButton(
                                    onClick = { showReturnDialog = true },
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Trả mail")
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Auto refresh toggle
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tự động kiểm tra mỗi 5 giây",
                                        fontSize = 13.sp,
                                        color = TextPrimary
                                    )
                                    lastCheckedTime?.let {
                                        Text(
                                            text = "Cập nhật lần cuối: $it",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = autoRefresh,
                                    onCheckedChange = { autoRefresh = it }
                                )
                            }
                        }
                    }
                }
            }

            // Messages Header
            if (activeMail != null) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Hộp thư đến (${messages.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                    }
                }

                if (messages.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, CardBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = TextSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Chưa có email mới",
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Bấm "Đọc mail" hoặc bật tự động kiểm tra để lấy mã OTP.",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id.ifBlank { it.date + it.subject } }) { msg ->
                        MessageCard(
                            msg = msg,
                            onCopyOtp = { otp -> copyText("mã OTP", otp) }
                        )
                    }
                }
            }
        }
    }

    // Confirm Return Mail Dialog
    if (showReturnDialog) {
        AlertDialog(
            onDismissRequest = { showReturnDialog = false },
            title = { Text("Xác nhận trả mail") },
            text = {
                Text(
                    "Bạn có chắc muốn trả địa chỉ ${activeMail?.email.orEmpty()}?

" +
                        "Token vẫn được lưu trong mục Lịch sử để bạn có thể thuê lại (/thuelai) sau này."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReturnDialog = false
                        handleReturnMail()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Trả mail")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReturnDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }

    // Token History Dialog
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lịch sử token", modifier = Modifier.weight(1f))
                    if (history.isNotEmpty()) {
                        TextButton(onClick = {
                            storage.clearHistory()
                            history = emptyList()
                        }) {
                            Text("Xóa hết", color = ErrorRed, fontSize = 12.sp)
                        }
                    }
                }
            },
            text = {
                if (history.isEmpty()) {
                    Text("Chưa có lịch sử mail nào.", color = TextSecondary)
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(history, key = { it.token }) { item ->
                            Surface(
                                color = SurfaceGray,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = item.email,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Token: ${item.token}",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        TextButton(
                                            onClick = { copyText("token", item.token) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Copy token", fontSize = 12.sp)
                                        }
                                        TextButton(
                                            onClick = {
                                                showHistoryDialog = false
                                                handleRentAgain(item.token)
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Thuê lại", fontSize = 12.sp, color = PrimaryBlue)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Đóng")
                }
            }
        )
    }
}

@Composable
private fun MessageCard(
    msg: MailMessage,
    onCopyOtp: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (msg.otp.isNotBlank() && msg.otp != "null") {
                Surface(
                    color = SuccessBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MÃ OTP",
                                fontSize = 10.sp,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = msg.otp,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 2.sp
                            )
                        }
                        Button(
                            onClick = { onCopyOtp(msg.otp) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", fontSize = 12.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Text(
                text = msg.subject.ifBlank { "(Không có tiêu đề)" },
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Từ: ${msg.sender}",
                fontSize = 12.sp,
                color = TextSecondary
            )
            if (msg.date.isNotBlank()) {
                Text(
                    text = msg.date,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            if (msg.snippet.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceGray, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = msg.snippet,
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
