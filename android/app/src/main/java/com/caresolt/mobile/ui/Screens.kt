package com.caresolt.mobile.ui

import com.caresolt.mobile.data.groupSlotsByDate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val Teal = Color(0xFF087F8C)
private val Ink = Color(0xFF15323A)
private val Pale = Color(0xFFF3F8F8)
private val SoftTeal = Color(0xFFE5F3F3)
private val Muted = Color(0xFFF1F5F5)
private val CareColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    secondary = Teal,
    onSecondary = Color.White,
    background = Pale,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = SoftTeal,
    onSurfaceVariant = Ink
)

private enum class Tab(val key: String) { HOME("home"), BOOKINGS("bookings"), HELP("help") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareSoltPatientApp(vm: AppViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(Tab.HOME) }
    var showDirectory by remember { mutableStateOf(false) }
    val l = s.lang

    MaterialTheme(colorScheme = CareColors) {
        Scaffold(
            containerColor = Pale,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Teal, shape = CircleShape, modifier = Modifier.size(38.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = Color.White)
                                }
                            }
                            Column(Modifier.padding(start = 10.dp)) {
                                Text("Care Solt", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(t("tagline", l), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            }
                        }
                    },
                    actions = {
                        TextButton(onClick = vm::toggleLang) {
                            Icon(Icons.Default.Language, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (l == "en") "ಕನ್ನಡ" else "EN")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Pale)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    Tab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = {
                                tab = item
                                if (item == Tab.HOME) showDirectory = false
                            },
                            icon = {
                                Icon(
                                    when (item) {
                                        Tab.HOME -> Icons.Default.Home
                                        Tab.BOOKINGS -> Icons.Default.CalendarMonth
                                        Tab.HELP -> Icons.Default.Chat
                                    },
                                    contentDescription = null
                                )
                            },
                            label = { Text(t(item.key, l)) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.HOME -> HomeScreen(
                        s = s,
                        vm = vm,
                        showDirectory = showDirectory,
                        openDirectory = {
                            vm.openHospitals()
                            showDirectory = true
                        },
                        closeDirectory = { showDirectory = false },
                        goBookings = { tab = Tab.BOOKINGS }
                    )
                    Tab.BOOKINGS -> if (s.signedIn) {
                        BookingsScreen(s, vm, onBrowseHospitals = {
                            vm.openHospitals()
                            showDirectory = true
                            tab = Tab.HOME
                        })
                    } else AuthScreen(s, vm)
                    Tab.HELP -> HelpScreen(l)
                }
            }
        }
    }
}

@Composable
private fun Banner(s: UiState) {
    val message = s.error ?: s.message?.let { t(it, s.lang) }
    if (message != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SoftTeal),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(message, Modifier.padding(14.dp), color = Ink, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (s.busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Teal)
}

@Composable
fun AuthScreen(s: UiState, vm: AppViewModel) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var signup by remember { mutableStateOf(false) }
    val l = s.lang

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(t(if (signup) "sign_up" else "sign_in_title", l), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Banner(s)
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("email", l)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("password", l)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Button(
                    onClick = { if (signup) vm.signUp(email, password) else vm.signIn(email, password) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !s.busy && email.isNotBlank() && password.length >= 6
                ) {
                    Text(t(if (signup) "sign_up" else "sign_in", l))
                }
                if (!signup) TextButton(onClick = { vm.recover(email) }, enabled = email.isNotBlank() && !s.busy) {
                    Text(t("forgot", l))
                }
                TextButton(onClick = { signup = !signup; vm.clearMessage() }) {
                    Text(t(if (signup) "have_account" else "sign_up", l))
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    s: UiState,
    vm: AppViewModel,
    showDirectory: Boolean,
    openDirectory: () -> Unit,
    closeDirectory: () -> Unit,
    goBookings: () -> Unit
) {
    val l = s.lang
    var hospitalQuery by remember { mutableStateOf("") }

    if (!showDirectory) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Teal),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Text(t("hero_title", l), style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(t("hero_sub", l), color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = openDirectory,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Teal),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(t("book", l), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item {
                Text(t("quick_access", l), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            item {
                ActionCard(
                    icon = Icons.Default.LocalHospital,
                    title = t("browse_hospitals", l),
                    subtitle = t("hero_sub", l),
                    onClick = openDirectory
                )
            }
            item {
                ActionCard(
                    icon = Icons.Default.CalendarMonth,
                    title = t("my_bookings", l),
                    subtitle = t("no_bookings_body", l),
                    onClick = goBookings
                )
            }
            item { Banner(s) }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (s.stage == Stage.HOSPITALS) closeDirectory() else vm.back()
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = t("back", l), tint = Teal)
                }
                Text(
                    when (s.stage) {
                        Stage.HOSPITALS -> t("choose_hospital", l)
                        Stage.DEPARTMENTS -> s.hospital?.name ?: t("departments", l)
                        Stage.DOCTORS -> s.department?.name ?: t("doctors", l)
                        Stage.SLOTS -> s.doctor?.display ?: t("slots", l)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Banner(s)
            when (s.stage) {
                Stage.HOSPITALS -> {
                    OutlinedTextField(
                        value = hospitalQuery,
                        onValueChange = { hospitalQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(t("search_hospital", l)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true
                    )
                    PickList(
                        items = s.hospitals.filter { hospitalQuery.isBlank() || it.name.contains(hospitalQuery, ignoreCase = true) || (it.address ?: "").contains(hospitalQuery, ignoreCase = true) }.map { Triple(it.name, it.address ?: "", it) },
                        s = s,
                        retry = vm::loadHospitals,
                        onPick = vm::pickHospital,
                        modifier = Modifier.weight(1f)
                    )
                }
                Stage.DEPARTMENTS -> PickList(
                    items = s.departments.map { Triple(it.name, it.description ?: "", it) },
                    s = s,
                    retry = null,
                    onPick = vm::pickDepartment,
                    modifier = Modifier.weight(1f)
                )
                Stage.DOCTORS -> PickList(
                    items = s.doctors.map { Triple(it.display, it.specialization ?: it.qualification ?: "", it) },
                    s = s,
                    retry = null,
                    onPick = vm::pickDoctor,
                    modifier = Modifier.weight(1f)
                )
                Stage.SLOTS -> SlotPicker(s, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = SoftTeal, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = Teal)
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Teal)
        }
    }
}

@Composable
private fun <T> PickList(
    items: List<Triple<String, String, T>>,
    s: UiState,
    retry: (() -> Unit)?,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty() && !s.busy) {
        Column(modifier.fillMaxWidth().padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("empty", s.lang), color = Color.Gray)
            if (retry != null) TextButton(onClick = retry) { Text(t("retry", s.lang)) }
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        items(items) { (title, subtitle, value) ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onPick(value) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = SoftTeal, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(42.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Teal)
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotPicker(s: UiState, modifier: Modifier = Modifier) {
    val l = s.lang
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SoftTeal),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Teal)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(t("booking_paused_title", l), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(t("booking_paused_body", l), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(t("slots_read_only", l), style = MaterialTheme.typography.labelLarge, color = Color.Gray)
        val groups = groupSlotsByDate(s.slots)
        if (groups.isEmpty()) {
            Text(t("no_slots", l), color = Color.Gray, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 18.dp)
            ) {
                groups.forEach { group ->
                    item(key = "date-${group.date}") {
                        Text(
                            if (group.date == "date_unavailable") t("date_unavailable", l) else group.date,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(group.slots, key = { it.id }) { slot ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Muted)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = Color.Gray)
                                Text(
                                    listOfNotNull(slot.start?.take(5), slot.end?.take(5)).joinToString(" – ").ifBlank { t("time_unavailable", l) },
                                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Ink
                                )
                                Icon(Icons.Default.Lock, contentDescription = t("slots_read_only", l), tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookingsScreen(s: UiState, vm: AppViewModel, onBrowseHospitals: () -> Unit) {
    val l = s.lang
    LaunchedEffect(s.signedIn) { if (s.signedIn) vm.loadBookings() }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("my_bookings", l), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = vm::signOut) { Text(t("sign_out", l)) }
        }
        Banner(s)

        when {
            !s.busy && !s.patientProfileLinked -> EmptyState(
                icon = Icons.Default.PersonSearch,
                title = t("profile_not_linked_title", l),
                body = t("profile_not_linked_body", l)
            )
            !s.busy && s.bookings.isEmpty() -> EmptyState(
                icon = Icons.Default.CalendarMonth,
                title = t("no_bookings", l),
                body = t("no_bookings_body", l),
                actionLabel = t("browse_hospitals", l),
                onAction = onBrowseHospitals
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(s.bookings, key = { it.id }) { booking ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(booking.hospitalName ?: t("hospital_unknown", l), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(booking.doctorName ?: t("doctor_unknown", l), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                listOfNotNull(booking.date, booking.time?.take(5)).joinToString("  •  "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                            Surface(color = SoftTeal, shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = Teal)
                                    Text(
                                        booking.status?.replace('_', ' ') ?: t("status_unknown", l),
                                        modifier = Modifier.padding(start = 7.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(color = SoftTeal, shape = CircleShape, modifier = Modifier.size(58.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = Teal, modifier = Modifier.size(28.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

@Composable
fun HelpScreen(l: String) {
    val faqs = listOf("faq1q" to "faq1a", "faq2q" to "faq2a", "faq3q" to "faq3a")
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp)
    ) {
        item {
            Text(t("help_title", l), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(t("help_subtitle", l), color = Color.Gray)
        }
        items(faqs) { (question, answer) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(t(question, l), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(t(answer, l), style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftTeal)
            ) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(t("privacy_title", l), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(t("privacy_body", l), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
