package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.CoupleDateTimePickerFlow
import com.example.util.TimeTogetherCalculator
import java.util.Calendar

@Composable
fun CoupleSetupScreen(
    defaultUserName: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onCreateCouple: (coupleName: String, partner1Name: String, partner2Name: String, startEpochMillis: Long) -> Unit,
    onJoinCouple: (inviteCode: String, myName: String) -> Unit,
    onSignOut: () -> Unit
) {
    var modeCreate by remember { mutableStateOf(true) }

    val initialDefaultStart = remember {
        Calendar.getInstance().apply {
            add(Calendar.MONTH, -6)
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    var coupleName by remember { mutableStateOf("Gabi & Jair") }
    var partner1Name by remember { mutableStateOf("Jair") }
    var partner2Name by remember { mutableStateOf("Gabi") }
    var startEpochMillis by remember { mutableLongStateOf(initialDefaultStart) }
    var showDateTimePicker by remember { mutableStateOf(false) }

    var inviteCode by remember { mutableStateOf("") }
    var joinMyName by remember { mutableStateOf("Gabi") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 520.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AlwaysUs",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("setup_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar sesión",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "El espacio de Gabi & Jair",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Si eres el primero en entrar, crea el espacio y comparte el código con el otro. Si ya tienen código, únete aquí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = modeCreate,
                        onClick = { modeCreate = true },
                        label = { Text("Crear espacio") },
                        leadingIcon = {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_create_chip")
                    )
                    FilterChip(
                        selected = !modeCreate,
                        onClick = { modeCreate = false },
                        label = { Text("Tengo el código") },
                        leadingIcon = {
                            Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_join_chip")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (modeCreate) {
                            OutlinedTextField(
                                value = coupleName,
                                onValueChange = { if (it.length <= 60) coupleName = it },
                                label = { Text("Título del espacio") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("couple_name_input")
                            )
                            OutlinedTextField(
                                value = partner1Name,
                                onValueChange = { if (it.length <= 40) partner1Name = it },
                                label = { Text("Tu nombre") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partner1_name_input")
                            )
                            OutlinedTextField(
                                value = partner2Name,
                                onValueChange = { if (it.length <= 40) partner2Name = it },
                                label = { Text("Nombre de tu pareja") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("partner2_name_input")
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Fecha y hora de inicio de Gabi & Jair",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = TimeTogetherCalculator.formatStartDateTime(startEpochMillis),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = { showDateTimePicker = true },
                                        modifier = Modifier.testTag("setup_pick_date_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Elegir fecha y hora")
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onCreateCouple(coupleName, partner1Name, partner2Name, startEpochMillis)
                                },
                                enabled = !isSubmitting && partner1Name.isNotBlank() && coupleName.isNotBlank(),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("create_couple_button")
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Abrir espacio de Gabi & Jair", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = inviteCode,
                                onValueChange = { input ->
                                    val filtered = input.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                    inviteCode = filtered
                                },
                                label = { Text("Código de invitación (6 caracteres)") },
                                placeholder = { Text("Ej. LOVE42") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invite_code_input")
                            )
                            OutlinedTextField(
                                value = joinMyName,
                                onValueChange = { if (it.length <= 40) joinMyName = it },
                                label = { Text("Tu nombre (Gabi o Jair)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_name_input")
                            )
                            Button(
                                onClick = { onJoinCouple(inviteCode, joinMyName) },
                                enabled = !isSubmitting && inviteCode.length == 6 && joinMyName.isNotBlank(),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("join_couple_button")
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Unirme a Gabi & Jair", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDateTimePicker) {
        CoupleDateTimePickerFlow(
            initialEpochMillis = startEpochMillis,
            onDismiss = { showDateTimePicker = false },
            onDateTimeSelected = { selectedMillis ->
                startEpochMillis = selectedMillis
                showDateTimePicker = false
            }
        )
    }
}
