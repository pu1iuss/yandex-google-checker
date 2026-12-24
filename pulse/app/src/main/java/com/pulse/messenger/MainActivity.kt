package com.pulse.messenger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PulseApp()
        }
    }
}

private val Purple = Color(0xFF8B5CF6)
private val Blue = Color(0xFF4285F4)
private val DarkBackground = Color(0xFF10101C)
private val LightBackground = Color(0xFFF3F1FA)

private data class PulseChat(
    val id: Int,
    val name: String,
    val message: String,
    val time: String,
    val initials: String,
    val online: Boolean = false
)

private data class PulseMessage(
    val text: String,
    val mine: Boolean
)

private enum class PulsePage {
    CHATS,
    PROFILE,
    SETTINGS
}

@Composable
private fun PulseApp() {
    var darkTheme by remember { mutableStateOf(true) }
    var page by remember { mutableStateOf(PulsePage.CHATS) }
    var selectedChat by remember { mutableStateOf<PulseChat?>(null) }

    val chats = remember {
        mutableStateListOf(
            PulseChat(1, "Pulse Team", "Добро пожаловать в Pulse!", "12:45", "PT", true),
            PulseChat(2, "Александр", "Как дела?", "11:30", "А"),
            PulseChat(3, "Друзья", "До встречи!", "Вчера", "Д"),
            PulseChat(4, "Тестовый чат", "Проверка связи", "Пн", "Т")
        )
    }

    val background = if (darkTheme) DarkBackground else LightBackground
    val foreground = if (darkTheme) Color.White else Color(0xFF202033)
    val secondary = if (darkTheme) Color(0xFFB8B4C9) else Color(0xFF777287)

    MaterialTheme(
        colorScheme = if (darkTheme) {
            darkColorScheme(
                primary = Purple,
                secondary = Blue,
                background = DarkBackground,
                surface = Color(0xFF211F32),
                onBackground = Color.White,
                onSurface = Color.White
            )
        } else {
            lightColorScheme(
                primary = Purple,
                secondary = Blue,
                background = LightBackground,
                surface = Color.White,
                onBackground = Color(0xFF202033),
                onSurface = Color(0xFF202033)
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
        ) {
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .offset(x = 190.dp, y = (-100).dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Purple.copy(alpha = 0.30f),
                                Color.Transparent
                            )
                        )
                    )
            )

            AnimatedContent(
                targetState = selectedChat,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "Pulse navigation"
            ) { chat ->
                if (chat != null) {
                    ChatScreen(
                        chat = chat,
                        darkTheme = darkTheme,
                        foreground = foreground,
                        secondary = secondary,
                        onBack = { selectedChat = null }
                    )
                } else {
                    MainScreen(
                        page = page,
                        chats = chats,
                        darkTheme = darkTheme,
                        foreground = foreground,
                        secondary = secondary,
                        onThemeChange = { darkTheme = it },
                        onPageChange = { page = it },
                        onChatClick = { selectedChat = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun MainScreen(
    page: PulsePage,
    chats: List<PulseChat>,
    darkTheme: Boolean,
    foreground: Color,
    secondary: Color,
    onThemeChange: (Boolean) -> Unit,
    onPageChange: (PulsePage) -> Unit,
    onChatClick: (PulseChat) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PULSE",
                    color = foreground,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                )

                Text(
                    text = when (page) {
                        PulsePage.CHATS -> "Твои разговоры"
                        PulsePage.PROFILE -> "Твой профиль"
                        PulsePage.SETTINGS -> "Настройки приложения"
                    },
                    color = secondary,
                    fontSize = 13.sp
                )
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Purple, Blue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "P",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "Page"
        ) { currentPage ->
            when (currentPage) {
                PulsePage.CHATS -> ChatsPage(
                    chats = chats,
                    foreground = foreground,
                    secondary = secondary,
                    darkTheme = darkTheme,
                    onChatClick = onChatClick
                )

                PulsePage.PROFILE -> ProfilePage(
                    foreground = foreground,
                    secondary = secondary
                )

                PulsePage.SETTINGS -> SettingsPage(
                    foreground = foreground,
                    secondary = secondary,
                    darkTheme = darkTheme,
                    onThemeChange = onThemeChange
                )
            }
        }

        Spacer(Modifier.weight(1f))

        NavigationBar(
            containerColor = if (darkTheme) {
                Color(0xFF211F32).copy(alpha = 0.95f)
            } else {
                Color.White.copy(alpha = 0.95f)
            },
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
        ) {
            NavigationBarItem(
                selected = page == PulsePage.CHATS,
                onClick = { onPageChange(PulsePage.CHATS) },
                icon = { Icon(Icons.Default.Chat, contentDescription = "Чаты") },
                label = { Text("Чаты") }
            )

            NavigationBarItem(
                selected = page == PulsePage.PROFILE,
                onClick = { onPageChange(PulsePage.PROFILE) },
                icon = { Icon(Icons.Default.Person, contentDescription = "Профиль") },
                label = { Text("Профиль") }
            )

            NavigationBarItem(
                selected = page == PulsePage.SETTINGS,
                onClick = { onPageChange(PulsePage.SETTINGS) },
                icon = { Icon(Icons.Default.Settings, contentDescription = "Настройки") },
                label = { Text("Настройки") }
            )
        }
    }
}

@Composable
private fun ChatsPage(
    chats: List<PulseChat>,
    foreground: Color,
    secondary: Color,
    darkTheme: Boolean,
    onChatClick: (PulseChat) -> Unit
) {
    Column {
        Text(
            "Сообщения",
            color = foreground,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(14.dp))

        GlassPanel(darkTheme = darkTheme) {
            Text(
                "Поиск чатов",
                color = secondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(4.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(11.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(chats, key = { it.id }) { chat ->
                ChatItem(
                    chat = chat,
                    foreground = foreground,
                    secondary = secondary,
                    darkTheme = darkTheme,
                    onClick = { onChatClick(chat) }
                )
            }
        }
    }
}

@Composable
private fun ChatItem(
    chat: PulseChat,
    foreground: Color,
    secondary: Color,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    GlassPanel(
        darkTheme = darkTheme,
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(51.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Purple, Blue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    chat.initials,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }

            Spacer(Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    chat.name,
                    color = foreground,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    chat.message,
                    color = secondary,
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    chat.time,
                    color = secondary,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(8.dp))

                if (chat.online) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF39D98A))
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatScreen(
    chat: PulseChat,
    darkTheme: Boolean,
    foreground: Color,
    secondary: Color,
    onBack: () -> Unit
) {
    val messages = remember(chat.id) {
        mutableStateListOf(
            PulseMessage("Привет! Это тестовый чат Pulse.", false),
            PulseMessage("Проверяем интерфейс новой версии.", false),
            PulseMessage("Всё работает!", true)
        )
    }

    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Назад",
                    tint = foreground
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    chat.name,
                    color = foreground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Text(
                    if (chat.online) "В сети" else "Pulse Messenger",
                    color = if (chat.online) Color(0xFF39D98A) else secondary,
                    fontSize = 12.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages) { message ->
                MessageBubble(
                    message = message,
                    darkTheme = darkTheme
                )
            }
        }

        GlassPanel(
            darkTheme = darkTheme,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    cursorBrush = SolidColor(Purple),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = foreground,
                        fontSize = 15.sp
                    ),
                    decorationBox = { innerTextField ->
                        Box {
                            if (input.isEmpty()) {
                                Text(
                                    "Сообщение...",
                                    color = secondary,
                                    fontSize = 15.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Spacer(Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Purple, Blue))
                        )
                        .clickable {
                            val text = input.trim()
                            if (text.isNotEmpty()) {
                                messages.add(PulseMessage(text, true))
                                input = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Send,
                        contentDescription = "Отправить",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: PulseMessage,
    darkTheme: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.mine) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 19.dp,
                        topEnd = 19.dp,
                        bottomStart = if (message.mine) 19.dp else 5.dp,
                        bottomEnd = if (message.mine) 5.dp else 19.dp
                    )
                )
                .background(
                    if (message.mine) {
                        Brush.linearGradient(listOf(Purple, Blue))
                    } else {
                        Brush.linearGradient(
                            if (darkTheme) {
                                listOf(
                                    Color(0xFF302D45),
                                    Color(0xFF25243A)
                                )
                            } else {
                                listOf(Color.White, Color(0xFFEAE7F5))
                            }
                        )
                    }
                )
                .padding(horizontal = 15.dp, vertical = 11.dp)
        ) {
            Text(
                message.text,
                color = if (message.mine || darkTheme) {
                    Color.White
                } else {
                    Color(0xFF252238)
                },
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun ProfilePage(
    foreground: Color,
    secondary: Color
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(Purple, Blue))
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "P",
                color = Color.White,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "Пользователь Pulse",
            color = foreground,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(6.dp))

        Text(
            "@pulse_user",
            color = secondary,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(28.dp))

        GlassPanel {
            Column {
                InfoLine("Имя", "Пользователь Pulse", foreground, secondary)
                InfoLine("ID", "Будет назначен сервером", foreground, secondary)
                InfoLine("Статус", "Новый пользователь", foreground, secondary)
            }
        }
    }
}

@Composable
private fun InfoLine(
    title: String,
    value: String,
    foreground: Color,
    secondary: Color
) {
    Column(modifier = Modifier.padding(vertical = 9.dp)) {
        Text(title, color = secondary, fontSize = 12.sp)
        Text(value, color = foreground, fontSize = 15.sp)
    }
}

@Composable
private fun SettingsPage(
    foreground: Color,
    secondary: Color,
    darkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit
) {
    Column {
        Text(
            "Внешний вид",
            color = foreground,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(14.dp))

        GlassPanel(darkTheme = darkTheme) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = Purple
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Тёмная тема",
                        color = foreground,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Переключение оформления",
                        color = secondary,
                        fontSize = 12.sp
                    )
                }

                Switch(
                    checked = darkTheme,
                    onCheckedChange = onThemeChange
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassPanel(darkTheme = darkTheme) {
            Column {
                Text(
                    "Цветовая схема",
                    color = foreground,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorDot(Purple)
                    ColorDot(Blue)
                    ColorDot(Color(0xFFEC4899))
                    ColorDot(Color(0xFF14B8A6))
                    ColorDot(Color(0xFFFFA726))
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    "Дополнительные темы появятся в следующих версиях.",
                    color = secondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        GlassPanel(darkTheme = darkTheme) {
            Column {
                Text(
                    "О приложении",
                    color = foreground,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "Pulse Messenger Alpha 1.0",
                    color = secondary,
                    fontSize = 13.sp
                )
                Text(
                    "Первая тестовая версия",
                    color = secondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        modifier = Modifier
            .size(31.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun GlassPanel(
    darkTheme: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val panelColor = if (darkTheme) {
        Color(0xFF29263D).copy(alpha = 0.82f)
    } else {
        Color.White.copy(alpha = 0.82f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(panelColor)
            .animateContentSize()
            .padding(15.dp),
        content = content
    )
}
