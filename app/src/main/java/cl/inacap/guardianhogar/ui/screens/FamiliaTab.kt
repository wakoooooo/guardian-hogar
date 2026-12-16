package cl.inacap.guardianhogar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.guardianhogar.data.Evento
import cl.inacap.guardianhogar.data.Member
import cl.inacap.guardianhogar.data.Role as UserRole
import cl.inacap.guardianhogar.ui.MainViewModel
import cl.inacap.guardianhogar.ui.components.AppButton
import cl.inacap.guardianhogar.ui.components.AppTextField
import cl.inacap.guardianhogar.ui.components.ButtonKind
import cl.inacap.guardianhogar.ui.components.Panel
import cl.inacap.guardianhogar.ui.components.SectionTitle
import cl.inacap.guardianhogar.ui.components.Segmented
import cl.inacap.guardianhogar.ui.components.pressScale
import cl.inacap.guardianhogar.ui.theme.CanarySoft
import cl.inacap.guardianhogar.ui.theme.Card
import cl.inacap.guardianhogar.ui.theme.Ink
import cl.inacap.guardianhogar.ui.theme.Ink2
import cl.inacap.guardianhogar.ui.theme.Ink3
import cl.inacap.guardianhogar.ui.theme.Line
import cl.inacap.guardianhogar.ui.theme.Paper
import cl.inacap.guardianhogar.ui.theme.Sunken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val cuando = SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es-CL"))

private val quickNotices = listOf("Voy camino a la casa", "Ya revisé la cocina", "Todo bien por aquí")

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FamiliaTab(vm: MainViewModel, member: Member) {
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val miembros by vm.miembros.collectAsStateWithLifecycle()
    var aviso by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    val admin = member.role == UserRole.ADMIN

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Panel {
                Text("Avisar a la familia", style = MaterialTheme.typography.titleMedium, color = Ink)
                Text("Les llega una notificación a todos los teléfonos.", style = MaterialTheme.typography.bodySmall, color = Ink3)
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickNotices.forEach { q -> NoticeChip(q) { vm.sendNotice(q) } }
                }
                Spacer(Modifier.height(12.dp))
                AppTextField(aviso, { aviso = it.take(80) }, "Escribe un mensaje")
                Spacer(Modifier.height(10.dp))
                AppButton("Enviar", { vm.sendNotice(aviso); aviso = "" }, Modifier.fillMaxWidth(), enabled = aviso.isNotBlank())
            }
        }
        item {
            SectionTitle("Personas del hogar", trailing = if (admin) ({
                AppButton("Agregar", { adding = true }, kind = ButtonKind.Secondary, height = 44.dp)
            }) else null)
        }
        item {
            Panel(padding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                miembros.forEachIndexed { i, m ->
                    if (i > 0) HorizontalDivider(color = Line, thickness = 1.dp)
                    MemberRow(m, isMe = m.email.equals(member.email, true))
                }
                if (miembros.isEmpty()) Text("Cargando…", color = Ink3, modifier = Modifier.padding(vertical = 10.dp))
            }
        }
        item { SectionTitle("Actividad reciente") }
        item {
            Text(
                "Queda un registro de cada acción y no se puede borrar.",
                style = MaterialTheme.typography.bodySmall, color = Ink3
            )
        }
        if (eventos.isEmpty()) item { Text("Sin actividad todavía.", color = Ink3) }
        items(eventos, key = { it.id }) { e -> EventRow(e) }
    }

    if (adding) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var email by remember { mutableStateOf("") }
        var nombre by remember { mutableStateOf("") }
        var role by remember { mutableIntStateOf(0) }
        ModalBottomSheet(
            onDismissRequest = { adding = false },
            sheetState = sheet,
            containerColor = Paper,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp).navigationBarsPadding().imePadding()) {
                Text("Agregar a alguien", style = MaterialTheme.typography.headlineSmall, color = Ink)
                Text(
                    "Podrá entrar con ese correo. Usa \"Administra\" solo para quien pueda controlar el extractor.",
                    style = MaterialTheme.typography.bodyMedium, color = Ink2
                )
                Spacer(Modifier.height(16.dp))
                AppTextField(nombre, { nombre = it }, "Nombre")
                Spacer(Modifier.height(8.dp))
                AppTextField(email, { email = it.trim() }, "Correo", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                Spacer(Modifier.height(12.dp))
                Segmented(listOf("Solo mira", "Administra"), role, { role = it })
                Spacer(Modifier.height(16.dp))
                AppButton(
                    "Agregar", {
                        vm.addMember(email, nombre, if (role == 1) UserRole.ADMIN else UserRole.OBSERVADOR)
                        adding = false
                    },
                    Modifier.fillMaxWidth(), enabled = email.isNotBlank()
                )
            }
        }
    }
}

@Composable
private fun NoticeChip(text: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .pressScale(source)
            .clip(CircleShape)
            .background(CanarySoft)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, style = MaterialTheme.typography.labelMedium, color = Ink) }
}

@Composable
private fun MemberRow(m: Member, isMe: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(Sunken).border(1.dp, Line, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text(m.nombre.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Ink) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(m.nombre + if (isMe) " (tú)" else "", style = MaterialTheme.typography.bodyLarge, color = Ink)
            Text(if (m.role == UserRole.ADMIN) "Administra la casa" else "Solo mira", style = MaterialTheme.typography.bodySmall, color = Ink3)
        }
    }
}

private fun friendlyType(tipo: String): String = when (tipo) {
    "COMANDO" -> "Usó el control"
    "ALARMA_ATENDIDA" -> "Atendió una alarma"
    "AVISO" -> "Envió un aviso"
    "MIEMBRO" -> "Cambió las personas del hogar"
    "SESION" -> "Sesión"
    else -> tipo.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}

@Composable
private fun EventRow(e: Evento) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(e.autorNombre, style = MaterialTheme.typography.titleSmall, color = Ink, modifier = Modifier.weight(1f))
            Text(cuando.format(Date(e.tsMs)), style = MaterialTheme.typography.labelSmall, color = Ink3)
        }
        Text("${friendlyType(e.tipo)}: ${e.detalle}", style = MaterialTheme.typography.bodyMedium, color = Ink2)
    }
}
