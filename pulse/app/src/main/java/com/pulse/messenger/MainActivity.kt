
package com.pulse.messenger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PulseApp() }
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

private data class PulseMessage(val text: String, val mine: Boolean)

private enum class PulsePage { CHATS, PROFILE, SETTINGS }

@Composable
private fun PulseApp() {
    var darkTheme by remember { mutableStateOf(true) }
    var page by remember { mutableStateOf(PulsePage.CHATS) }
    var selectedChat by remember { mutableStateOf<PulseChat?>(null) }

    var profileName by remember { mutableStateOf("Пользователь Pulse") }
    var username by remember { mutableStateOf("pulse_user") }
    var bio by remember { mutableStateOf("Новый пользователь Pulse") }

    val chats = remember {
        mutableStateListOf(
            PulseChat(1, "Pulse Team", "Добро пожаловать в Pulse!", "12:45", "PT", true),
            PulseChat(2, "Александр", "Как дела?", "11:30", "А"),
            PulseChat(3, "Друзья", "До встречи!", "Вчера", "Д"),
            PulseChat(4, "Тестовый чат", "Проверка связи", "Пн", "Т")
        )
    }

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
            Modifier
                .fillMaxSize()
                .background(if (darkTheme) DarkBackground else LightBackground)
        ) {
            AnimatedContent(
                targetState = selectedChat,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "Navigation"
            ) { chat ->
                if (chat != null) {
                    ChatScreen(
                        chat, darkTheme, foreground, secondary,
                        onBack = { selectedChat = null }
                    )
                } else {
                    MainScreen(
                        page = page,
                        chats = chats,
                        darkTheme = darkTheme,
                        foreground = foreground,
                        secondary = secondary,
                        profileName = profileName,
                        username = username,
                        bio = bio,
                        onProfileNameChange = { profileName = it },
                        onUsernameChange = { username = it },
                        onBioChange = { bio = it },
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
    profileName: String,
    username: String,
    bio: String,
    onProfileNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onThemeChange: (Boolean) -> Unit,
    onPageChange: (PulsePage) -> Unit,
    onChatClick: (PulseChat) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "PULSE",
                    color = foreground,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                )
                Text(
                    when (page) {
                        PulsePage.CHATS -> "Твои разговоры"
                        PulsePage.PROFILE -> "Твой профиль"
                        PulsePage.SETTINGS -> "Настройки приложения"
                    },
                    color = secondary,
                    fontSize = 13.sp
                )
            }

            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Purple, Blue))),
                contentAlignment = Alignment.Center
            ) {
                Text("P", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(20.dp))

        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "Page"
        ) { current ->
            when (current) {
                PulsePage.CHATS -> ChatsPage(
                    chats, foreground, secondary, darkTheme, onChatClick
                )
                PulsePage.PROFILE -> ProfilePage(
                    foreground = foreground,
                    secondary = secondary,
                    darkTheme = darkTheme,
                    profileName = profileName,
                    username = username,
                    bio = bio,
                    onProfileNameChange = onProfileNameChange,
                    onUsernameChange = onUsernameChange,
                    onBioChange = onBioChange
                )
                PulsePage.SETTINGS -> SettingsPage(
                    foreground, secondary, darkTheme, onThemeChange
                )
            }
        }

        Spacer(Modifier.weight(1f))

        NavigationBar(
            containerColor = if (darkTheme) Color(0xFF211F32) else Color.White,
            modifier = Modifier.clip(
                RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            )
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

        Spacer(Modifier.height(12.dp))

        GlassPanel(darkTheme = darkTheme) {
            Text("Поиск чатов", color = secondary, fontSize = 13.sp)
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(chats, key = { it.id }) { chat ->
                GlassPanel(
                    darkTheme = darkTheme,
                    modifier = Modifier.clickable { onChatClick(chat) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(chat.initials, 44)

                        Spacer(Modifier.width(10.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                chat.name,
                                color = foreground,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                chat.message,
                                color = secondary,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(chat.time, color = secondary, fontSize = 10.sp)
                            Spacer(Modifier.height(7.dp))
                            if (chat.online) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF39D98A))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Avatar(initials: String, size: Int) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Purple, Blue))),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials.take(2).uppercase(),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size / 2.7).sp
        )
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
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад", tint = foreground)
            }
            Column(Modifier.weight(1f)) {
                Text(chat.name, color = foreground, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    if (chat.online) "В сети" else "Pulse Messenger",
                    color = if (chat.online) Color(0xFF39D98A) else secondary,
                    fontSize = 11.sp
                )
            }
        }

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 10.dp)
        ) {
            items(messages) { MessageBubble(it, darkTheme) }
        }

        GlassPanel(darkTheme, Modifier.padding(bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    cursorBrush = SolidColor(Purple),
                    textStyle = TextStyle(color = foreground, fontSize = 14.sp),
                    decorationBox = { inner ->
                        Box {
                            if (input.isEmpty()) {
                                Text("Сообщение...", color = secondary, fontSize = 14.sp)
                            }
                            inner()
                        }
                    }
                )

                Spacer(Modifier.width(9.dp))

                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Purple, Blue)))
                        .clickable {
                            val value = input.trim()
                            if (value.isNotEmpty()) {
                                messages.add(PulseMessage(value, true))
                                input = ""
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Отправить", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: PulseMessage, darkTheme: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.mine) Arrangement.End else Arrangement.Start
    ) {
        Box(
            Modifier
                .widthIn(max = 270.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 17.dp,
                        topEnd = 17.dp,
                        bottomStart = if (message.mine) 17.dp else 5.dp,
                        bottomEnd = if (message.mine) 5.dp else 17.dp
                    )
                )
                .background(
                    if (message.mine) {
                        Brush.linearGradient(listOf(Purple, Blue))
                    } else {
                        Brush.linearGradient(
                            if (darkTheme) listOf(Color(0xFF302D45), Color(0xFF25243A))
                            else listOf(Color.White, Color(0xFFEAE7F5))
                        )
                    }
                )
                .padding(horizontal = 13.dp, vertical = 9.dp)
        ) {
            Text(
                message.text,
                color = if (message.mine || darkTheme) Color.White else Color(0xFF252238),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ProfilePage(
    foreground: Color,
    secondary: Color,
    darkTheme: Boolean,
    profileName: String,
    username: String,
    bio: String,
    onProfileNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onBioChange: (String) -> Unit
) {
    var editing by remember { mutableStateOf(false) }

    var editedName by remember(profileName) { mutableStateOf(profileName) }
    var editedUsername by remember(username) { mutableStateOf(username) }
    var editedBio by remember(bio) { mutableStateOf(bio) }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))

        Avatar(
            initials = profileName.trim().take(1).ifEmpty { "P" },
            size = 104
        )

        Spacer(Modifier.height(14.dp))

        Text(
            profileName,
            color = foreground,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Text("@$username", color = secondary, fontSize = 13.sp)

        Spacer(Modifier.height(5.dp))

        Text(bio, color = secondary, fontSize = 13.sp)

        Spacer(Modifier.height(22.dp))

        GlassPanel(darkTheme = darkTheme) {
            if (editing) {
                Column {
                    Text("Редактирование профиля", color = foreground, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))

                    ProfileInput(
                        label = "Имя",
                        value = editedName,
                        onValueChange = { editedName = it },
                        foreground = foreground,
                        secondary = secondary
                    )

                    Spacer(Modifier.height(12.dp))

                    ProfileInput(
                        label = "Username",
                        value = editedUsername,
                        onValueChange = {
                            editedUsername = it
                                .removePrefix("@")
                                .filter { char -> char.isLetterOrDigit() || char == '_' }
                        },
                        foreground = foreground,
                        secondary = secondary
                    )

                    Spacer(Modifier.height(12.dp))

                    ProfileInput(
                        label = "О себе",
                        value = editedBio,
                        onValueChange = { editedBio = it },
                        foreground = foreground,
                        secondary = secondary
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (editedName.isNotBlank() && editedUsername.isNotBlank()) {
                                onProfileNameChange(editedName.trim())
                                onUsernameChange(editedUsername.trim())
                                onBioChange(editedBio.trim())
                                editing = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Сохранить изменения")
                    }

                    TextButton(
                        onClick = {
                            editedName = profileName
                            editedUsername = username
                            editedBio = bio
                            editing = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Отмена", color = secondary)
                    }
                }
            } else {
                Column {
                    InfoLine("Имя", profileName, foreground, secondary)
                    InfoLine("Username", "@$username", foreground, secondary)
                    InfoLine("О себе", bio.ifBlank { "Не указано" }, foreground, secondary)
                    InfoLine("ID", "Будет назначен сервером", foreground, secondary)

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            editedName = profileName
                            editedUsername = username
                            editedBio = bio
                            editing = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Редактировать профиль")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    foreground: Color,
    secondary: Color
) {
    Column {
        Text(label, color = secondary, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = foreground, fontSize = 15.sp),
            cursorBrush = SolidColor(Purple),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text("Введите $label", color = secondary, fontSize = 15.sp)
                    }
                    inner()
                }
            }
        )
        Spacer(Modifier.height(7.dp))
        HorizontalDivider(color = secondary.copy(alpha = 0.25f))
    }
}

@Composable
private fun InfoLine(
    title: String,
    value: String,
    foreground: Color,
    secondary: Color
) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(title, color = secondary, fontSize = 11.sp)
        Text(value, color = foreground, fontSize = 14.sp)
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
        Text("Внешний вид", color = foreground, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        GlassPanel(darkTheme = darkTheme) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.DarkMode, contentDescription = null, tint = Purple)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Тёмная тема", color = foreground, fontWeight = FontWeight.SemiBold)
                    Text("Переключение оформления", color = secondary, fontSize = 12.sp)
                }
                Switch(checked = darkTheme, onCheckedChange = onThemeChange)
            }
        }

        Spacer(Modifier.height(10.dp))

        GlassPanel(darkTheme = darkTheme) {
            Column {
                Text("Цветовая схема", color = foreground, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorDot(Purple)
                    ColorDot(Blue)
                    ColorDot(Color(0xFFEC4899))
                    ColorDot(Color(0xFF14B8A6))
                    ColorDot(Color(0xFFFFA726))
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    "Дополнительные темы появятся в следующих версиях.",
                    color = secondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        GlassPanel(darkTheme = darkTheme) {
            Column {
                Text("О приложении", color = foreground, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text("Pulse Messenger Alpha 1.0", color = secondary, fontSize = 13.sp)
                Text("Первая тестовая версия", color = secondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color) {
    Box(
        Modifier
            .size(29.dp)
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
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(19.dp))
            .background(panelColor)
            .animateContentSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        content = content
    )
}
