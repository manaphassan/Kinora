package my.slotify.app.core.access

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import my.slotify.app.core.designsystem.component.KinoraLogo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import my.slotify.app.core.database.StudentEntity
import my.slotify.app.core.designsystem.theme.*
import my.slotify.app.core.security.PinManager
import my.slotify.app.core.time.rememberNow
import java.io.IOException

@Composable
fun FamilyLogin(access: PinAccess, students: List<StudentEntity>, managing: Boolean, close: () -> Unit = {}) {
    val en = LocalAppLanguage.current == AppLanguage.EN
    val profiles = buildMap {
        put(PinAccess.PRIMARY, if (en) "Parent 1" else "Abah")
        put(PinAccess.SECONDARY, if (en) "Parent 2" else "Mama")
        students.forEach { put("child:${it.id}", it.nickname.ifBlank { if (en) "Child" else "Anak" }) }
    }
    var enrolled by remember { mutableStateOf<Set<String>?>(null) }
    var chosen by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    LaunchedEffect(profiles.keys, revision) {
        failed = false
        try {
            enrolled = profiles.keys.filter { access.isEnrolled(it) }.toSet()
        } catch (_: IOException) {
            failed = true
        }
    }
    Surface(Modifier.fillMaxSize(), color = SlotifyColors.CanvasBase, contentColor = SlotifyColors.TextPrimary) {
        val ids = enrolled
        val setup = ids != null && PinAccess.PRIMARY !in ids
        val target = if (setup) PinAccess.PRIMARY else chosen?.takeIf { it in profiles }
        val back = { if (chosen != null) chosen = null else close() }
        BackHandler(enabled = managing || chosen != null, onBack = back)
        key(target) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    Modifier.widthIn(max = 440.dp).fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!setup && (managing || chosen != null)) {
                        IconButton(onClick = back) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, if (en) "Back" else "Kembali")
                        }
                    }
                    KinoraLogo(if (target == null && !managing) 180.dp else 128.dp)
                }
                if (target == null && !managing && ids != null && !failed) {
                    Text(
                        strings.appTagline, Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                        style = MaterialTheme.typography.bodyLarge, color = SlotifyColors.TextSecondary
                    )
                }
                when {
                    failed -> Button(onClick = { revision++ }) { Text(if (en) "Retry" else "Cuba lagi") }
                    ids == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    target != null -> PinForm(
                        access,
                        target,
                        profiles.getValue(target),
                        setup,
                        managing,
                        target in ids,
                        en
                    ) {
                        chosen = null
                        revision++
                    }

                    else -> ProfilePicker(profiles, ids, managing, en, { chosen = it }, close)
                }
            }
        }
    }
}

@Composable
private fun ProfilePicker(
    profiles: Map<String, String>, enrolled: Set<String>, managing: Boolean, en: Boolean,
    choose: (String) -> Unit, close: () -> Unit
) {
    val title = if (managing) {
        if (en) "Manage family PINs" else "Urus PIN keluarga"
    } else if (en) "Who's signing in?" else "Siapa yang masuk?"
    Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        val visible = profiles.entries.filter { managing || it.key in enrolled }
        visible.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (id, name) ->
                    Surface(
                        onClick = { choose(id) }, modifier = Modifier.weight(1f), shape = SlotifyShapes.Large,
                        border = BorderStroke(1.dp, SlotifyColors.BorderSubtle),
                        color = SlotifyColors.SurfaceCard, contentColor = SlotifyColors.TextPrimary
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FamilyAvatar(id, Modifier.size(68.dp))
                            Text(name, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                            if (managing) {
                                val action = if (id in enrolled) {
                                    if (en) "Reset PIN" else "Tukar PIN"
                                } else if (en) "Set PIN" else "Tetapkan PIN"
                                Text(
                                    action,
                                    color = SlotifyColors.TextSecondary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1 && visible.size > 1) Spacer(Modifier.weight(1f))
            }
        }
        if (managing) {
            Button(onClick = close, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (en) "Done" else "Selesai")
            }
        } else if (visible.size < profiles.size) {
            Text(
                if (en) "Parents can add PINs in the menu." else "Ibu bapa boleh menetapkan PIN lain melalui menu.",
                color = SlotifyColors.TextSecondary, style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun PinForm(
    access: PinAccess, id: String, name: String, setup: Boolean, managing: Boolean,
    enrolled: Boolean, en: Boolean, saved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pad = remember { LoginPad(setup || managing, setup && PinManager.isPinSet(context)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val str = strings
    val now by rememberNow()
    val greeting = when (now.hour) {
        in 5..11 -> if (en) "Good morning" else "Selamat pagi"
        in 12..13 -> if (en) "Good afternoon" else "Selamat tengah hari"
        in 14..18 -> if (en) "Good afternoon" else "Selamat petang"
        else -> if (en) "Good evening" else "Selamat malam"
    }
    val prompt = when (pad.step) {
        PinStep.LEGACY -> if (en) "Enter your existing rewards PIN" else "Masukkan PIN ganjaran sedia ada"
        PinStep.LOGIN -> if (en) "Enter your PIN" else "Masukkan PIN anda"
        PinStep.NEW -> if (en) "Create a new PIN · 4–6 digits" else "Tetapkan PIN baharu · 4–6 digit"
        PinStep.CONFIRM -> if (en) "Confirm the new PIN" else "Sahkan PIN baharu"
    }
    Column(Modifier.widthIn(max = 360.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FamilyAvatar(id, Modifier.size(60.dp))
            Column(Modifier.weight(1f)) {
                Text(if (managing) name else "$greeting, $name", style = MaterialTheme.typography.titleLarge)
                Text(
                    prompt,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = SlotifyColors.TextSecondary
                )
            }
        }
        if (setup && pad.step == PinStep.NEW) {
            Text(
                if (en) "First parent PIN. Keep it safe: no email recovery." else "PIN ibu bapa pertama. Simpan dengan selamat. Tiada pemulihan melalui e-mel.",
                style = MaterialTheme.typography.bodySmall, color = SlotifyColors.TextSecondary
            )
        }
        if (error.isNotEmpty()) Text(
            error,
            Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            color = MaterialTheme.colorScheme.error
        )
        PinKeypad(pad, en, !busy) { error = "" }
        Button(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = SlotifyShapes.Large,

            enabled = !busy && pad.ready,
            onClick = {
                if (busy) return@Button
                when (pad.next()) {
                    PinAction.MISMATCH -> error = str.pinMismatch
                    PinAction.INCOMPLETE, PinAction.ADVANCED -> error = ""
                    PinAction.SUBMIT -> {
                        busy = true
                        scope.launch {
                            val result = when {
                                setup -> access.setupPrimary(pad.digits, pad.proof)
                                !managing -> access.verify(id, pad.digits)
                                enrolled -> access.reset(id, pad.digits)
                                else -> access.enroll(id, pad.digits)
                            }
                            pad.reset()
                            busy = false
                            error = when (result) {
                                AccessResult.Success -> {
                                    if (managing) saved(); ""
                                }

                                is AccessResult.LockedOut -> str.pinLockedOut((result.remainingMs + 999) / 1000)
                                is AccessResult.Incorrect -> str.pinIncorrect
                                else -> if (en) "Could not verify. Try again." else "Gagal mengesahkan PIN. Cuba lagi."
                            }
                        }
                    }
                }
            }
        ) {
            Text(
                when (pad.step) {
                    PinStep.LOGIN -> if (en) "Sign in" else "Masuk"
                    PinStep.CONFIRM -> if (en) "Save PIN" else "Simpan PIN"
                    else -> if (en) "Continue" else "Seterusnya"
                }
            )
        }
    }
}

@Composable
private fun PinKeypad(pad: LoginPad, en: Boolean, enabled: Boolean, onEdit: () -> Unit) {
    val count = pad.digits.length
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics {
        contentDescription = if (en) "$count digits entered" else "$count digit dimasukkan"
        liveRegion = LiveRegionMode.Polite
    }, horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
        repeat(6) { index ->
            Box(
                Modifier.size(14.dp)
                    .background(
                        if (index < count) SlotifyColors.Brand else SlotifyColors.TextSecondary.copy(alpha = 0.4f),
                        CircleShape
                    )
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in listOf("123", "456", "789", "C0<")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (digit in row) {
                    val number = digit.isDigit()
                    Surface(
                        onClick = {
                            onEdit()
                            when (digit) {
                                'C' -> pad.clear()
                                '<' -> pad.delete()
                                else -> pad.enter(digit)
                            }
                        },
                        enabled = enabled && if (number) count < 6 else count > 0,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).semantics { role = Role.Button },
                        shape = SlotifyShapes.Large,
                        color = if (number) SlotifyColors.SurfaceCard else Color.Transparent,
                        contentColor = if (number) SlotifyColors.TextPrimary else SlotifyColors.Brand
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when (digit) {
                                'C' -> Text(
                                    if (en) "Clear" else "Kosongkan",
                                    style = MaterialTheme.typography.labelLarge
                                )

                                '<' -> Icon(
                                    Icons.AutoMirrored.Filled.Backspace,
                                    if (en) "Delete last digit" else "Padam digit terakhir"
                                )

                                else -> Text(digit.toString(), style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
