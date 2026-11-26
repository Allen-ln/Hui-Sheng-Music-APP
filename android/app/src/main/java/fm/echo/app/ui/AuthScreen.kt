package fm.echo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.echo.app.R
import fm.echo.app.data.Api
import kotlinx.coroutines.launch

/**
 * 登录 / 注册页。
 * 顶部品牌区 + 卡片式输入框（聚焦高亮、密码可显隐），登录与注册用顶部标签切换。
 */
@Composable
fun AuthScreen(onBack: () -> Unit, onSuccess: () -> Unit) {
    var register by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit() {
        if (loading) return
        error = null
        if (username.isBlank() || password.isBlank() || (register && nickname.isBlank())) {
            error = "请填写完整信息"
            return
        }
        if (password.length < 6) {
            error = "密码至少 6 位"
            return
        }
        loading = true
        scope.launch {
            runCatching {
                if (register) Api.register(username.trim(), password, nickname.trim())
                else Api.login(username.trim(), password)
            }.onSuccess { onSuccess() }
                .onFailure { error = it.message ?: "操作失败" }
            loading = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFDF2F2), Color(0xFFF6F6F9), Color(0xFFF2F2F8))
                )
            )
    ) {
        // 顶部红色光晕，和品牌色呼应
        Box(
            Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFFF6B5B).copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(90f, 40f),
                        radius = 620f
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            // 顶部：返回 + 登录/注册切换
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = Echo.TextPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                AuthTab("登录", !register) {
                    register = false
                    error = null
                }
                Spacer(Modifier.width(6.dp))
                AuthTab("注册", register) {
                    register = true
                    error = null
                }
                Spacer(Modifier.width(6.dp))
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp)) {
                Spacer(Modifier.height(22.dp))

                // 品牌标记：与桌面图标同一套图形
                Box(
                    Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(Echo.Red)
                ) {
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    if (register) "创建账号" else "欢迎回来",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Echo.TextPrimary
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    if (register) "注册后即可评分、写乐评、收藏专辑" else "登录后即可为专辑评分、写乐评",
                    fontSize = 12.sp,
                    color = Echo.TextSecondary
                )

                Spacer(Modifier.height(28.dp))
                EchoField(
                    icon = Icons.Rounded.Person,
                    label = "账号",
                    value = username,
                    onChange = { username = it },
                    hint = "4-20 位字母、数字或下划线",
                    imeAction = ImeAction.Next
                )
                Spacer(Modifier.height(14.dp))
                EchoField(
                    icon = Icons.Rounded.Lock,
                    label = "密码",
                    value = password,
                    onChange = { password = it },
                    hint = "6-32 位",
                    isPassword = true,
                    imeAction = if (register) ImeAction.Next else ImeAction.Done,
                    onDone = { submit() }
                )
                if (register) {
                    Spacer(Modifier.height(14.dp))
                    EchoField(
                        icon = Icons.Rounded.Face,
                        label = "昵称",
                        value = nickname,
                        onChange = { nickname = it },
                        hint = "展示在乐评区，2-20 字",
                        imeAction = ImeAction.Done,
                        onDone = { submit() }
                    )
                }

                if (error != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(Echo.Red)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(error!!, fontSize = 12.sp, color = Echo.Red)
                    }
                }

                Spacer(Modifier.height(26.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(
                            if (loading) Echo.Red.copy(alpha = 0.55f)
                            else Echo.Red
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { submit() },
                    contentAlignment = Alignment.Center
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(19.dp)
                        )
                    } else {
                        Text(
                            if (register) "注册并登录" else "登录",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (register) "已经有账号了？" else "还没有账号？",
                        fontSize = 13.sp,
                        color = Echo.TextSecondary
                    )
                    Text(
                        if (register) "去登录" else "立即注册",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Echo.Red,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                register = !register
                                error = null
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(34.dp))
            }
        }
    }
}

@Composable
private fun AuthTab(label: String, active: Boolean, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 13.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        color = if (active) Color.White else Echo.TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Echo.TextPrimary else Color.Transparent)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

@Composable
private fun EchoField(
    icon: ImageVector,
    label: String,
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    isPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    Column {
        Text(label, fontSize = 12.sp, color = Echo.TextSecondary)
        Spacer(Modifier.height(7.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(
                    width = 1.dp,
                    color = if (focused) Echo.Red else Color(0xFFE9E9EF),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                null,
                tint = if (focused) Echo.Red else Echo.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            // 撑满行高再用 CenterStart 对齐：BasicTextField 的高度由文字行高决定，
            // 若只给 weight(1f) 它会贴着 Box 顶部，光标看起来就偏上不居中
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        hint,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Echo.TextSecondary.copy(alpha = 0.62f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = Echo.TextPrimary
                    ),
                    cursorBrush = SolidColor(Echo.Red),
                    visualTransformation = if (isPassword && !visible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onDone() },
                        onGo = { onDone() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
            if (isPassword) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "隐藏密码" else "显示密码",
                    tint = Echo.TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { visible = !visible }
                )
            }
        }
    }
}
