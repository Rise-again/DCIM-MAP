package com.mapphotoapp.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mapphotoapp.R
import com.mapphotoapp.auth.PhoneAuthResult
import com.mapphotoapp.auth.SocialAuthSession
import com.mapphotoapp.auth.SocialAuthStartResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LoginMode {
    Phone,
    Social
}

@Composable
fun LoginScreen(
    onSendVerificationCode: suspend (String) -> PhoneAuthResult,
    onPhoneLogin: suspend (String, String) -> PhoneAuthResult,
    onSocialLoginStarted: suspend (String) -> SocialAuthStartResult,
    onSocialPhoneBound: suspend (SocialAuthSession, String, String) -> PhoneAuthResult
) {
    val coroutineScope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(LoginMode.Phone) }
    var bindingSession by remember { mutableStateOf<SocialAuthSession?>(null) }
    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var countdown by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    fun showResult(result: PhoneAuthResult) {
        message = result.message
        isError = !result.success
    }

    fun sendCode() {
        if (isBusy) return
        coroutineScope.launch {
            isBusy = true
            val result = onSendVerificationCode(phone)
            showResult(result)
            if (result.success) {
                countdown = 60
            }
            isBusy = false
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1_000L)
            countdown -= 1
        }
    }

    val activeBindingSession = bindingSession

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0097F5),
                        Color(0xFF3DD6B3)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandHeader()

            Spacer(Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (activeBindingSession == null) {
                        LoginModeTabs(
                            selected = mode,
                            onSelected = {
                                mode = it
                                message = null
                                isError = false
                            }
                        )

                        Spacer(Modifier.height(22.dp))

                        if (mode == LoginMode.Phone) {
                            PhoneLoginContent(
                                phone = phone,
                                code = code,
                                countdown = countdown,
                                onPhoneChange = { phone = it.filter(Char::isDigit).take(11) },
                                onCodeChange = { code = it.filter(Char::isDigit).take(6) },
                                onSendCode = ::sendCode,
                                onSubmit = {
                                    if (isBusy) return@PhoneLoginContent
                                    coroutineScope.launch {
                                        isBusy = true
                                        showResult(onPhoneLogin(phone, code))
                                        isBusy = false
                                    }
                                }
                            )
                        } else {
                            SocialLoginContent(
                                onSocialSelected = { selectedPlatform ->
                                    if (isBusy) return@SocialLoginContent
                                    coroutineScope.launch {
                                        isBusy = true
                                        val result = onSocialLoginStarted(selectedPlatform)
                                        message = result.message
                                        isError = !result.success
                                        if (result.success && result.session != null) {
                                            bindingSession = result.session
                                            phone = ""
                                            code = ""
                                        }
                                        isBusy = false
                                    }
                                }
                            )
                        }
                    } else {
                        BindPhoneContent(
                            platform = activeBindingSession.platformLabel,
                            phone = phone,
                            code = code,
                            countdown = countdown,
                            onBack = {
                                bindingSession = null
                                phone = ""
                                code = ""
                                message = null
                                isError = false
                            },
                            onPhoneChange = { phone = it.filter(Char::isDigit).take(11) },
                            onCodeChange = { code = it.filter(Char::isDigit).take(6) },
                            onSendCode = ::sendCode,
                            onSubmit = {
                                if (isBusy) return@BindPhoneContent
                                coroutineScope.launch {
                                    isBusy = true
                                    showResult(onSocialPhoneBound(activeBindingSession, phone, code))
                                    isBusy = false
                                }
                            }
                        )
                    }

                    message?.let {
                        Spacer(Modifier.height(16.dp))
                        MessageText(text = it, isError = isError)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "登录即表示你同意用户协议与隐私政策",
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BrandHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White.copy(alpha = 0.95f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.mipmap.ic_launcher),
                contentDescription = null,
                modifier = Modifier.size(70.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "留迹",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "把照片变成可回看的生活地图",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun LoginModeTabs(
    selected: LoginMode,
    onSelected: (LoginMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFF1F5F9))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LoginTab(
            text = "手机号",
            selected = selected == LoginMode.Phone,
            onClick = { onSelected(LoginMode.Phone) },
            modifier = Modifier.weight(1f)
        )
        LoginTab(
            text = "微信 / QQ",
            selected = selected == LoginMode.Social,
            onClick = { onSelected(LoginMode.Social) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LoginTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color(0xFF0F172A) else Color(0xFF64748B),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun PhoneLoginContent(
    phone: String,
    code: String,
    countdown: Int,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LoginTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = "手机号",
            keyboardType = KeyboardType.Phone
        )
        CodeRow(
            code = code,
            countdown = countdown,
            onCodeChange = onCodeChange,
            onSendCode = onSendCode
        )
        PrimaryActionButton(
            text = "注册 / 登录",
            onClick = onSubmit
        )
    }
}

@Composable
private fun SocialLoginContent(
    onSocialSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "使用第三方账号登录后，需要绑定手机号以保护账号安全。",
            color = Color(0xFF64748B),
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        SocialButton(
            text = "微信登录",
            iconRes = R.drawable.ic_logo_wechat,
            accent = Color(0xFF07C160),
            onClick = { onSocialSelected("微信") }
        )
        SocialButton(
            text = "QQ登录",
            iconRes = R.drawable.ic_logo_qq,
            accent = Color(0xFF12B7F5),
            onClick = { onSocialSelected("QQ") }
        )
    }
}

@Composable
private fun BindPhoneContent(
    platform: String,
    phone: String,
    code: String,
    countdown: Int,
    onBack: () -> Unit,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("返回", color = Color(0xFF2563EB))
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "绑定手机号",
                color = Color(0xFF0F172A),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "$platform 登录需要绑定手机号。绑定后，后续账号数据会统一归属到这个手机号。",
            color = Color(0xFF64748B),
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        LoginTextField(
            value = phone,
            onValueChange = onPhoneChange,
            label = "手机号",
            keyboardType = KeyboardType.Phone
        )
        CodeRow(
            code = code,
            countdown = countdown,
            onCodeChange = onCodeChange,
            onSendCode = onSendCode
        )
        PrimaryActionButton(
            text = "完成绑定",
            onClick = onSubmit
        )
    }
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF2563EB),
            unfocusedBorderColor = Color(0xFFE2E8F0),
            focusedLabelColor = Color(0xFF2563EB),
            cursorColor = Color(0xFF2563EB)
        )
    )
}

@Composable
private fun CodeRow(
    code: String,
    countdown: Int,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            LoginTextField(
                value = code,
                onValueChange = onCodeChange,
                label = "验证码",
                keyboardType = KeyboardType.Number
            )
        }
        OutlinedButton(
            onClick = onSendCode,
            enabled = countdown == 0,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(56.dp)
        ) {
            Text(
                text = if (countdown > 0) "${countdown}s" else "获取验证码",
                color = if (countdown > 0) Color(0xFF94A3B8) else Color(0xFF2563EB),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SocialButton(
    text: String,
    iconRes: Int,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(21.dp),
                tint = Color.White
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = Color(0xFF0F172A),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "继续",
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MessageText(
    text: String,
    isError: Boolean
) {
    Text(
        text = text,
        color = if (isError) Color(0xFFDC2626) else Color(0xFF059669),
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isError) Color(0xFFFEE2E2) else Color(0xFFD1FAE5))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}
