package com.mividaenorden.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import com.mividaenorden.app.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mividaenorden.app.ui.theme.LocalAppPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MainTab(val label: String, val icon: ImageVector) {
    HOY("Hoy", Icons.Rounded.Home),
    TAREAS("Tareas", Icons.Rounded.Checklist),
    PLAN("Plan", Icons.Rounded.EventNote),
    PROGRESO("Progreso", Icons.Rounded.BarChart),
    AJUSTES("Ajustes", Icons.Rounded.Settings)
}

@Composable
fun DottedBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val p = LocalAppPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 22.dp.toPx()
            val radius = 1.dp.toPx()
            var y = step / 2f
            while (y < size.height) {
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(
                        color = p.dot,
                        radius = radius,
                        center = Offset(x, y)
                    )
                    x += step
                }
                y += step
            }
        }
        content()
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderColor: Color? = null,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalAppPalette.current
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clip(RoundedCornerShape(cornerRadius)).clickable { onClick() }
                else Modifier
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor ?: p.card,
        border = BorderStroke(1.dp, borderColor ?: p.border)
    ) {
        Column(content = content)
    }
}

@Composable
fun FloatingBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(34.dp),
            color = Color(0xFF14131B),
            border = BorderStroke(1.dp, p.border),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(28.dp))
                            .background(if (isSelected) p.accentSoft else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) p.accentBright else p.textSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = if (isSelected) p.accentBright else p.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScallopedPercentBadge(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension * 0.48f
            val innerR = size.minDimension * 0.41f
            val lobes = 14
            val path = Path()
            val steps = lobes * 10
            for (i in 0..steps) {
                val angle = (2.0 * PI * i / steps)
                val r = if (i % 10 < 5) {
                    val t = (i % 10) / 5f
                    innerR + (outerR - innerR) * sin(t * PI).toFloat()
                } else {
                    val t = ((i % 10) - 5) / 5f
                    innerR + (outerR - innerR) * sin(t * PI).toFloat()
                }
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            val ringColor = if (percent >= 100) p.accent else if (percent > 0) p.accentBright.copy(alpha = 0.75f) else p.border
            drawPath(path = path, color = ringColor)
            drawCircle(
                color = Color(0xFF15141C),
                radius = size.minDimension * 0.34f,
                center = Offset(cx, cy)
            )
        }
        Text(
            text = "$percent%",
            color = p.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

fun iconForKey(key: String): ImageVector {
    return when (key) {
        "triceps" -> Icons.Rounded.FitnessCenter
        "pecho" -> Icons.Rounded.SportsMartialArts
        "biceps" -> Icons.Rounded.FitnessCenter
        "pierna" -> Icons.Rounded.DirectionsRun
        "yoga" -> Icons.Rounded.SelfImprovement
        else -> Icons.Rounded.AutoAwesome
    }
}

@Composable
fun HabitIconBadge(
    iconKey: String,
    size: Dp = 44.dp
) {
    val p = LocalAppPalette.current
    val drawableRes = when (iconKey) {
        "triceps" -> R.drawable.ic_workout_triceps
        "pecho" -> R.drawable.ic_workout_pecho
        "biceps" -> R.drawable.ic_workout_biceps
        "pierna" -> R.drawable.ic_workout_pierna
        else -> null
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(p.accentSoft, p.accent.copy(alpha = 0.28f))
                )
            )
            .border(1.dp, p.accentBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (drawableRes != null) {
            Icon(
                painter = painterResource(id = drawableRes),
                contentDescription = null,
                tint = p.accentBright,
                modifier = Modifier.size(size * 0.56f)
            )
        } else {
            Icon(
                imageVector = iconForKey(iconKey),
                contentDescription = null,
                tint = p.accentBright,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

@Composable
fun HabitCheckBox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false
) {
    val p = LocalAppPalette.current
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    checked -> p.accentSoft
                    locked -> p.cardElevated.copy(alpha = 0.65f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = 1.5.dp,
                color = when {
                    checked -> p.accent
                    locked -> p.border.copy(alpha = 0.5f)
                    else -> p.border
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completado",
                tint = p.accentBright,
                modifier = Modifier.size(18.dp)
            )
        } else if (locked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Bloqueado hasta su día",
                tint = p.textSecondary.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
