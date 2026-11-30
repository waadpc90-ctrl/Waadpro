package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProjectDocument
import com.example.data.SketchLine
import com.example.ui.components.LaserInputField
import com.example.ui.components.ProjectSelectorDropdown
import com.example.ui.theme.LocalWadeColors
import com.example.viewmodel.SketchUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin

@Composable
fun SketchTabScreen(
    sketchState: SketchUiState,
    projects: List<ProjectDocument>,
    currentLaserMeters: Double,
    onSnipeLaser: () -> Double?,
    onAddLine: (SketchLine) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onToggleSnap: () -> Unit,
    onLoadProjectSketch: (List<SketchLine>) -> Unit,
    onSaveSketchToProject: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val wade = LocalWadeColors.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var startNormalized by remember { mutableStateOf<Offset?>(null) }
    var pendingSegment by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var lengthInput by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, wade.glassBorder)
                ) {
                    IconButton(
                        onClick = {
                            if (startNormalized != null) startNormalized = null else onUndo()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sketch_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.cd_undo)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = wade.errorRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, wade.errorRed.copy(alpha = 0.3f))
                ) {
                    IconButton(
                        onClick = {
                            startNormalized = null
                            onClear()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sketch_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.cd_clear),
                            tint = wade.errorRed
                        )
                    }
                }
            }

            FilterChip(
                selected = sketchState.snapEnabled,
                onClick = onToggleSnap,
                label = { Text("تقييد الشبكة 45°/90°") },
                leadingIcon = {
                    Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.testTag("sketch_snap_toggle")
            )
        }

        // Drawing Canvas
        val labelColor = MaterialTheme.colorScheme.onSurface.toArgb()
        val labelBgColor = MaterialTheme.colorScheme.surfaceContainerHigh.toArgb()

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, wade.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(sketchState.snapEnabled, canvasSize, currentLaserMeters) {
                            detectTapGestures { tapOffset ->
                                if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                                val w = canvasSize.width.toFloat()
                                val h = canvasSize.height.toFloat()
                                val normTap = Offset(
                                    (tapOffset.x / w).coerceIn(0f, 1f),
                                    (tapOffset.y / h).coerceIn(0f, 1f)
                                )
                                val currentStart = startNormalized
                                if (currentStart == null) {
                                    startNormalized = normTap
                                } else {
                                    val snappedEnd = if (sketchState.snapEnabled) {
                                        val dx = (normTap.x - currentStart.x) * w
                                        val dy = (normTap.y - currentStart.y) * h
                                        val dist = hypot(dx, dy)
                                        val angle = atan2(dy.toDouble(), dx.toDouble())
                                        val snappedAngle = round(angle / (Math.PI / 4.0)) * (Math.PI / 4.0)
                                        Offset(
                                            (currentStart.x + (cos(snappedAngle).toFloat() * dist) / w).coerceIn(0.02f, 0.98f),
                                            (currentStart.y + (sin(snappedAngle).toFloat() * dist) / h).coerceIn(0.02f, 0.98f)
                                        )
                                    } else {
                                        normTap
                                    }
                                    pendingSegment = currentStart to snappedEnd
                                    lengthInput = if (currentLaserMeters > 0.0) {
                                        String.format(Locale.US, "%.2f", currentLaserMeters)
                                    } else {
                                        ""
                                    }
                                    startNormalized = null
                                }
                            }
                        }
                        .testTag("sketch_canvas")
                ) {
                    // Draw 24dp blueprint grid
                    val step = 24.dp.toPx()
                    val gridColor = wade.cyberBlue.copy(alpha = 0.12f)
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += step
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += step
                    }

                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelColor
                        textSize = 13.dp.toPx()
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelBgColor
                    }

                    sketchState.lines.forEach { line ->
                        val p1 = Offset(line.x1 * size.width, line.y1 * size.height)
                        val p2 = Offset(line.x2 * size.width, line.y2 * size.height)
                        drawLine(
                            color = wade.cyberBlue,
                            start = p1,
                            end = p2,
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(wade.neonCyan, radius = 5.dp.toPx(), center = p1)
                        drawCircle(wade.neonCyan, radius = 5.dp.toPx(), center = p2)

                        val mx = (p1.x + p2.x) / 2f
                        val my = (p1.y + p2.y) / 2f - 12.dp.toPx()
                        val label = "${String.format(Locale.US, "%.2f", line.lengthMeters)}m"
                        val textW = textPaint.measureText(label)
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            mx - textW / 2f - 10f,
                            my - 28f,
                            mx + textW / 2f + 10f,
                            my + 8f,
                            10f,
                            10f,
                            pillPaint
                        )
                        drawContext.canvas.nativeCanvas.drawText(label, mx, my - 4f, textPaint)
                    }

                    startNormalized?.let { st ->
                        val sp = Offset(st.x * size.width, st.y * size.height)
                        drawCircle(wade.errorRed, radius = 8.dp.toPx(), center = sp)
                        drawCircle(Color.White, radius = 3.dp.toPx(), center = sp)
                    }
                }

                // Total perimeter pill
                if (sketchState.lines.isNotEmpty()) {
                    val totalLen = sketchState.lines.sumOf { it.lengthMeters }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "المجموع: ${String.format(Locale.US, "%.2f", totalLen)} m",
                            style = MaterialTheme.typography.labelMedium,
                            color = wade.neonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Hint + Save to Project Row
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, wade.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (startNormalized == null) {
                        "انقر لتحديد نقطة البداية، ثم انقر لنقطة النهاية لإدخال الطول المقاس."
                    } else {
                        "تم تحديد نقطة البداية (الأحمر) — انقر الآن لتحديد نهاية الضلع."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProjectSelectorDropdown(
                        projects = projects,
                        selectedProjectId = selectedProjectId,
                        onSelectProject = { projId ->
                            selectedProjectId = projId
                            val existing = projects.firstOrNull { it.id == projId }?.parsedSketchLines().orEmpty()
                            if (existing.isNotEmpty() && sketchState.lines.isEmpty()) {
                                onLoadProjectSketch(existing)
                                onShowMessage("تم تحميل المخطط المحفوظ للمشروع")
                            }
                        },
                        placeholder = "ربط المخطط بمشروع...",
                        modifier = Modifier.weight(1f),
                        testTag = "sketch_project_selector"
                    )
                    Button(
                        onClick = {
                            val pid = selectedProjectId
                            if (pid.isNullOrBlank()) {
                                onShowMessage("يرجى اختيار مشروع أولاً")
                            } else if (sketchState.lines.isEmpty()) {
                                onShowMessage("ارسم خطاً واحداً على الأقل قبل الحفظ")
                            } else {
                                onSaveSketchToProject(pid)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sketch_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ")
                    }
                }
            }
        }
    }

    if (pendingSegment != null) {
        val (p1, p2) = pendingSegment!!
        AlertDialog(
            onDismissRequest = { pendingSegment = null },
            title = { Text("أدخل طول الضلع (بالمتر)") },
            text = {
                LaserInputField(
                    value = lengthInput,
                    onValueChange = { lengthInput = it },
                    placeholder = "الطول المقاس (m)",
                    onSnipeClick = {
                        val v = onSnipeLaser()
                        if (v != null) {
                            lengthInput = String.format(Locale.US, "%.2f", v)
                        } else {
                            onShowMessage("فعّل الليزر أو وضع المحاكاة من زر البلوتوث")
                        }
                    },
                    testTagPrefix = "sketch_length"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val len = lengthInput.toDoubleOrNull()
                        if (len != null && len > 0.0) {
                            onAddLine(SketchLine(p1.x, p1.y, p2.x, p2.y, len))
                            pendingSegment = null
                        } else {
                            onShowMessage("يرجى إدخال طول صحيح")
                        }
                    }
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSegment = null }) { Text("إلغاء") }
            }
        )
    }
}
