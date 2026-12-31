package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CouplePhoto
import com.example.data.CoupleSpace
import com.example.data.LoveLetter
import com.example.data.VisitedPlace
import com.example.ui.components.CoupleDateTimePickerFlow
import com.example.util.TimeTogetherCalculator
import kotlinx.coroutines.delay

@Composable
fun HomeCounterScreen(
    couple: CoupleSpace,
    photos: List<CouplePhoto>,
    letters: List<LoveLetter>,
    places: List<VisitedPlace>,
    currentUserId: String,
    onUpdateStartDate: (Long) -> Unit,
    onNavigateToAlbum: () -> Unit,
    onNavigateToLetters: () -> Unit,
    onNavigateToMap: () -> Unit,
    onCodeCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(couple.startEpochMillis) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val breakdown = remember(couple.startEpochMillis, nowMillis) {
        TimeTogetherCalculator.calculate(couple.startEpochMillis, nowMillis)
    }

    val heartTransition = rememberInfiniteTransition(label = "heart_pulse")
    val heartScale by heartTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_scale"
    )

    val unreadLetters = remember(letters, currentUserId) {
        letters.count { it.authorUid != currentUserId && !it.opened }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Time Together Counter Card (Minimalist with fine-line drawing)
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("time_counter_card")
                ) {
                    Column {
                        val lineColor = MaterialTheme.colorScheme.primary
                        val secondaryLineColor = MaterialTheme.colorScheme.secondary
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 20.dp, vertical = 20.dp)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(width = 110.dp, height = 74.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val sw = 1.6.dp.toPx()
                                val heartPath = Path().apply {
                                    val cx = w * 0.65f
                                    val cy = h * 0.54f
                                    val r = minOf(w, h) * 0.30f
                                    moveTo(cx, cy + r * 0.95f)
                                    cubicTo(
                                        cx - r * 1.35f, cy + r * 0.15f,
                                        cx - r * 1.15f, cy - r * 0.95f,
                                        cx, cy - r * 0.35f
                                    )
                                    cubicTo(
                                        cx + r * 1.15f, cy - r * 0.95f,
                                        cx + r * 1.35f, cy + r * 0.15f,
                                        cx, cy + r * 0.95f
                                    )
                                }
                                val arcPath = Path().apply {
                                    moveTo(w * 0.05f, h * 0.72f)
                                    cubicTo(
                                        w * 0.30f, h * 0.92f,
                                        w * 0.70f, h * 0.85f,
                                        w * 0.95f, h * 0.65f
                                    )
                                }
                                drawPath(
                                    path = arcPath,
                                    color = secondaryLineColor.copy(alpha = 0.25f),
                                    style = Stroke(width = sw * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawPath(
                                    path = heartPath,
                                    color = lineColor.copy(alpha = 0.22f),
                                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                                drawCircle(
                                    color = lineColor.copy(alpha = 0.28f),
                                    radius = 2.dp.toPx(),
                                    center = Offset(w * 0.32f, h * 0.28f)
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .scale(heartScale)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${couple.partner1Name.ifBlank { "Jair" }} & ${couple.partner2Name.ifBlank { "Gabi" }}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = "${breakdown.totalDays} días",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.counter_title),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Top row: Years, Months, Days
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TimeUnitTile(
                                    value = breakdown.years,
                                    label = if (breakdown.years == 1) "Año" else stringResource(R.string.years_label),
                                    highlighted = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("counter_years_tile")
                                )
                                TimeUnitTile(
                                    value = breakdown.months,
                                    label = if (breakdown.months == 1) "Mes" else stringResource(R.string.months_label),
                                    highlighted = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("counter_months_tile")
                                )
                                TimeUnitTile(
                                    value = breakdown.days,
                                    label = if (breakdown.days == 1) "Día" else stringResource(R.string.days_label),
                                    highlighted = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("counter_days_tile")
                                )
                            }

                            // Second row: Hours, Minutes + Live seconds pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TimeUnitTile(
                                    value = breakdown.hours,
                                    label = if (breakdown.hours == 1) "Hora" else stringResource(R.string.hours_label),
                                    highlighted = false,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("counter_hours_tile")
                                )
                                TimeUnitTile(
                                    value = breakdown.minutes,
                                    label = if (breakdown.minutes == 1) "Minuto" else stringResource(R.string.minutes_label),
                                    highlighted = false,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("counter_minutes_tile")
                                )
                                TimeUnitTile(
                                    value = breakdown.seconds,
                                    label = "Seg",
                                    highlighted = false,
                                    modifier = Modifier
                                        .weight(0.78f)
                                        .testTag("counter_seconds_tile")
                                )
                            }

                            // Start date & configure button
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Desde el",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = TimeTogetherCalculator.formatStartDateTime(couple.startEpochMillis),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = { showDatePicker = true },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("configure_start_date_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Cambiar",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Partner Invite Banner if only 1 member has joined so far
                if (couple.memberUids.size < 2) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Invita a tu pareja",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Comparte este código para sincronizar ambos teléfonos: ${couple.inviteCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            FilledTonalButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(couple.inviteCode))
                                    onCodeCopied()
                                },
                                modifier = Modifier.testTag("copy_invite_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copiar código",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(couple.inviteCode)
                            }
                        }
                    }
                }

                // Anniversary & Milestone Progress Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Aniversario #${breakdown.nextAnniversaryNumber}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Faltan ${breakdown.daysUntilNextAnniversary} días",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { breakdown.anniversaryProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Text(
                            text = "Próximo hito especial: ${breakdown.nextMilestoneLabel} (en ${breakdown.nextMilestoneDaysLeft} días)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick Overview Cards for Album, Letters & Map
                Text(
                    text = "La historia de Gabi & Jair",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryQuickCard(
                        icon = Icons.Filled.PhotoLibrary,
                        title = "Álbum",
                        value = "${photos.size}",
                        subtitle = if (photos.size == 1) "recuerdo" else "recuerdos",
                        onClick = onNavigateToAlbum,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_to_album_card")
                    )
                    SummaryQuickCard(
                        icon = Icons.Filled.Email,
                        title = "Cartas",
                        value = "${letters.size}",
                        subtitle = if (unreadLetters > 0) "$unreadLetters sin leer" else "mensajes",
                        onClick = onNavigateToLetters,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_to_letters_card")
                    )
                    SummaryQuickCard(
                        icon = Icons.Filled.Place,
                        title = "Mapa",
                        value = "${places.size}",
                        subtitle = if (places.size == 1) "lugar" else "lugares",
                        onClick = onNavigateToMap,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_to_map_card")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showDatePicker) {
        CoupleDateTimePickerFlow(
            initialEpochMillis = couple.startEpochMillis,
            onDismiss = { showDatePicker = false },
            onDateTimeSelected = { selectedMillis ->
                showDatePicker = false
                onUpdateStartDate(selectedMillis)
            }
        )
    }
}

@Composable
private fun TimeUnitTile(
    value: Int,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value.toString().padStart(2, '0'),
                style = if (highlighted) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryQuickCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
