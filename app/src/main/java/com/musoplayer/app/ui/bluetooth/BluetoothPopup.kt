package com.musoplayer.app.ui.bluetooth

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.musoplayer.app.R
import com.musoplayer.app.bluetooth.BluetoothConnectionEvents
import com.musoplayer.app.bluetooth.BluetoothEvent
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Battery levels for the popup. A value is null when the device does not report it.
 * Null shows "--" and an empty bar, never a made-up number.
 */
data class BatteryLevels(
    val full: Int? = null,
    val left: Int? = null,
    val right: Int? = null,
    val case: Int? = null,
)

/**
 * Hosts the Bluetooth connection popup above the whole app. Shows one popup at a time,
 * ignores repeated connect events for the same device, and closes it when that device disconnects.
 */
@Composable
fun BluetoothPopupHost() {
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        // Needed to show the device name on Android 12 and newer.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    // Register the receiver only while this composable is on screen.
    androidx.compose.runtime.DisposableEffect(Unit) {
        BluetoothConnectionEvents.register(context)
        onDispose { BluetoothConnectionEvents.unregister(context) }
    }

    var shown by remember { mutableStateOf<BluetoothEvent.Connected?>(null) }
    var closing by remember { mutableStateOf(false) }
    var startedAt by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        BluetoothConnectionEvents.events.collect { event ->
            when (event) {
                is BluetoothEvent.Connected -> {
                    val current = shown
                    // Same device already on screen: ignore the repeat event.
                    if (current != null && !closing && current.address == event.address) return@collect
                    shown = event
                    closing = false
                    startedAt = System.nanoTime()
                }
                is BluetoothEvent.Disconnected -> {
                    if (shown?.address == event.address) closing = true
                }
            }
        }
    }

    val device = shown ?: return
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // Keyed so a new connection restarts the popup, its timer and animations.
        key(device.address, startedAt) {
            BluetoothPopupCard(
                device = device,
                closing = closing,
                levels = BatteryLevels(),
                onRequestClose = { closing = true },
                onGone = {
                    shown = null
                    closing = false
                },
            )
        }
    }
}

@Composable
private fun BluetoothPopupCard(
    device: BluetoothEvent.Connected,
    closing: Boolean,
    levels: BatteryLevels,
    onRequestClose: () -> Unit,
    onGone: () -> Unit,
) {
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }
    val timer = remember { Animatable(1f) }
    val titleReveal = remember { Animatable(0f) }
    val productReveal = remember { Animatable(0f) }
    val currentOnRequestClose by rememberUpdatedState(onRequestClose)
    val currentOnGone by rememberUpdatedState(onGone)

    LaunchedEffect(closing) {
        if (!closing) {
            // Entry: scale 0.75 -> 1 with a soft spring, opacity 0 -> 1 in 500ms.
            launch { scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
            alpha.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
            // The 5 second timer starts only once the popup is fully visible.
            launch { titleReveal.animateTo(1f, tween(700)) }
            launch { productReveal.animateTo(1f, tween(600)) }
            timer.animateTo(0f, tween(5000, easing = LinearEasing))
            currentOnRequestClose()
        } else {
            // Exit: scale down slightly and fade out in 350ms, then remove.
            launch { scale.animateTo(0.95f, tween(350)) }
            alpha.animateTo(0f, tween(350))
            currentOnGone()
        }
    }

    val secondsLeft = ceil(timer.value * 5f).toInt().coerceIn(0, 5)
    val cardShape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            }
            .shadow(elevation = 24.dp, shape = cardShape, ambientColor = Color.White, spotColor = Color.White)
            .clip(cardShape)
            .background(Color(0xE6000000))
            .border(1.dp, Color(0x80FFFFFF), cardShape)
            .padding(18.dp),
    ) {
        // Header: Bluetooth badge, title, close button and 5s countdown.
        Row(verticalAlignment = Alignment.CenterVertically) {
            BluetoothBadge()
            Spacer(Modifier.width(12.dp))
            Box(Modifier.width(1.dp).height(44.dp).background(Color(0x66FFFFFF)))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Bluetooth Connected",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleReveal.value
                        translationX = (1f - titleReveal.value) * 16.dp.toPx()
                    },
                )
                Text(
                    "Your device is now connected",
                    color = Color(0xFFAAAAAA),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { onRequestClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
                Spacer(Modifier.height(6.dp))
                CountdownChip(progress = timer.value, seconds = secondsLeft)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Device name on the left, full charge on the right.
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Device Name", color = Color(0xFFAAAAAA), fontSize = 12.sp)
                Text(
                    device.name,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Filled.BatteryFull,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(8.dp))
            BatteryStat(label = "Full Charge", value = levels.full, alignEnd = true)
        }

        // Product area: the case with earbuds, with a soft white glow underneath.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.7f)
                    .height(36.dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0x59FFFFFF), Color.Transparent)),
                    ),
            )
            Image(
                painter = painterResource(R.drawable.bt_case_buds),
                contentDescription = "Earbuds and charging case",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = productReveal.value
                        alpha = p
                        scaleX = 0.92f + 0.08f * p
                        scaleY = 0.92f + 0.08f * p
                        translationY = (1f - p) * 24.dp.toPx()
                    },
            )
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x33FFFFFF)))
        Spacer(Modifier.height(14.dp))

        // L, R and case battery.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            EarbudStat(
                imageRes = R.drawable.bt_bud_left,
                label = "L Charge",
                value = levels.left,
                reveal = productReveal.value,
                modifier = Modifier.weight(1f),
            )
            EarbudStat(
                imageRes = R.drawable.bt_bud_right,
                label = "R Charge",
                value = levels.right,
                reveal = productReveal.value,
                modifier = Modifier.weight(1f),
            )
            CaseStat(
                label = "Case Charge",
                value = levels.case,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** A white Bluetooth symbol in a ring, with a pulse and a slow rotating light. */
@Composable
private fun BluetoothBadge() {
    val transition = rememberInfiniteTransition(label = "bt")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "rotate",
    )

    Canvas(modifier = Modifier.size(60.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val ringRadius = 26.dp.toPx()

        // Pulse ring that grows and fades.
        drawCircle(
            color = Color.White.copy(alpha = 0.6f * (1f - pulse)),
            radius = ringRadius * (1f + 0.5f * pulse),
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        // Solid ring.
        drawCircle(
            color = Color.White,
            radius = ringRadius,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        // Rotating light arc.
        drawArc(
            color = Color.White.copy(alpha = 0.9f),
            startAngle = rotation,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
            size = androidx.compose.ui.geometry.Size(ringRadius * 2f, ringRadius * 2f),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
        // Bluetooth rune on a 24 unit grid.
        val k = 15.dp.toPx() / 24f
        val ox = center.x - 12f * k
        val oy = center.y - 12f * k
        fun p(x: Float, y: Float) = Offset(ox + x * k, oy + y * k)
        val path = Path().apply {
            moveTo(p(7f, 7f).x, p(7f, 7f).y)
            lineTo(p(17f, 17f).x, p(17f, 17f).y)
            lineTo(p(12f, 22f).x, p(12f, 22f).y)
            lineTo(p(12f, 2f).x, p(12f, 2f).y)
            lineTo(p(17f, 7f).x, p(17f, 7f).y)
            lineTo(p(7f, 17f).x, p(7f, 17f).y)
        }
        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Small ring that drains over 5 seconds, with the seconds left in the middle. */
@Composable
private fun CountdownChip(progress: Float, seconds: Int) {
    Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 3.dp.toPx()
            drawArc(
                color = Color(0x33FFFFFF),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text("${seconds}s", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A battery number that counts up to its value, with a bar that fills to match. */
@Composable
private fun BatteryStat(label: String, value: Int?, alignEnd: Boolean = false) {
    val count = remember { Animatable(0f) }
    LaunchedEffect(value) {
        count.animateTo((value ?: 0).toFloat(), tween(900, easing = FastOutSlowInEasing))
    }
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(label, color = Color(0xFFAAAAAA), fontSize = 12.sp)
        Text(
            text = if (value == null) "--" else "${count.value.roundToInt()}%",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
        )
    }
}

@Composable
private fun EarbudStat(
    imageRes: Int,
    label: String,
    value: Int?,
    reveal: Float,
    modifier: Modifier = Modifier,
) {
    val count = remember { Animatable(0f) }
    LaunchedEffect(value) {
        count.animateTo((value ?: 0) / 100f, tween(900, easing = FastOutSlowInEasing))
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer {
                    alpha = reveal
                    translationY = (1f - reveal) * 16.dp.toPx()
                },
        )
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color(0xFFAAAAAA), fontSize = 12.sp)
        Text(
            text = if (value == null) "--" else "${(count.value * 100).roundToInt()}%",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Spacer(Modifier.height(6.dp))
        BatteryBar(fraction = count.value)
    }
}

@Composable
private fun CaseStat(label: String, value: Int?, modifier: Modifier = Modifier) {
    val count = remember { Animatable(0f) }
    LaunchedEffect(value) {
        count.animateTo((value ?: 0) / 100f, tween(900, easing = FastOutSlowInEasing))
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(modifier = Modifier.size(34.dp)) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(2.dp.toPx(), 8.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(size.width - 4.dp.toPx(), size.height - 16.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color(0xFFAAAAAA), fontSize = 12.sp)
        Text(
            text = if (value == null) "--" else "${(count.value * 100).roundToInt()}%",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
        )
        Spacer(Modifier.height(6.dp))
        BatteryBar(fraction = count.value)
    }
}

@Composable
private fun BatteryBar(fraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .height(4.dp)
            .clip(CircleShape)
            .background(Color(0x33FFFFFF)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}
