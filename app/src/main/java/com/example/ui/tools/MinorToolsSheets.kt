package com.example.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.hardware.FeedbackSoundEngine
import com.example.hardware.LevelReading
import com.example.hardware.SpiritLevelSensor
import com.example.ui.components.LaserInputField
import com.example.ui.components.ToolHeaderBar
import com.example.ui.components.normalizeNumericInput
import com.example.ui.theme.DigitalDisplayStyle
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import com.example.viewmodel.PythagorasUiState
import com.example.viewmodel.QuickWallUiState
import com.example.viewmodel.StakeOutUiState
import com.example.viewmodel.ToolsViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

// ==================== 1. AUDIO STAKE-OUT ====================
@Composable
fun StakeOutToolSheet(
    state: StakeOutUiState,
    toolsVm: ToolsViewModel,
    currentLaserMeters: Double,
    audioEnabled: Boolean,
    feedbackEngine: FeedbackSoundEngine,
    onManualReadingChange: (Double) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val wade = LocalWadeColors.current
    val target = state.targetMeters
    val rem = currentLaserMeters % target
    val diff = min(rem, target - rem)
    val isHit = currentLaserMeters > 0.0 && diff < 0.025
    val proximity = if (currentLaserMeters <= 0.0) 0.1f else (1f - (diff / (target / 2.0)).toFloat().coerceIn(0f, 1f))
    val animatedFill by animateFloatAsState(targetValue = if (isHit) 1f else proximity.coerceAtLeast(0.08f), label = "stakeFill")
    val barColor by animateColorAsState(targetValue = if (isHit) wade.successGreen else wade.cyberBlue, label = "stakeColor")

    var lastHitState by remember { mutableStateOf(false) }
    LaunchedEffect(isHit) {
        if (isHit && !lastHitState) {
            feedbackEngine.playTargetHit(audioEnabled)
        }
        lastHitState = isHit
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ToolHeaderBar(
            title = stringResource(R.string.tool_stake_out),
            accentColor = wade.successGreen,
            onClose = onClose
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, wade.successGreen.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("المسافة الهدف (متر)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    BasicTextField(
                        value = state.targetMetersInput,
                        onValueChange = { v -> toolsVm.setStakeTarget(normalizeNumericInput(v, allowDecimal = true)) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.displayLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(wade.successGreen),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stake_target_input")
                    )
                }
            }

            // Proximity Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(3.dp, MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(24.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedFill)
                        .background(barColor)
                )
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isHit) "هدف مطابق تماماً" else "تحرك... (${String.format(Locale.US, "%.2f", currentLaserMeters)} m)",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, wade.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("محاكي المسافة اليدوي (سم)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                        Text(
                            "${String.format(Locale.US, "%.2f", state.manualSliderCm / 100f)} m",
                            style = DigitalTechnicalStyle,
                            color = wade.successGreen
                        )
                    }
                    Slider(
                        value = state.manualSliderCm,
                        onValueChange = { cm ->
                            toolsVm.setStakeSliderCm(cm)
                            onManualReadingChange((cm / 100.0))
                        },
                        valueRange = 0f..250f,
                        colors = SliderDefaults.colors(
                            thumbColor = wade.successGreen,
                            activeTrackColor = wade.successGreen
                        ),
                        modifier = Modifier.testTag("stake_sim_slider")
                    )
                }
            }
        }
    }
}

// ==================== 2. DIGITAL SPIRIT LEVEL ====================
@Composable
fun SpiritLevelToolSheet(
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val wade = LocalWadeColors.current
    val sensor = remember(context) { SpiritLevelSensor(context) }
    val reading by sensor.observeLevel().collectAsStateWithLifecycle(initialValue = LevelReading())

    val bubbleColor by animateColorAsState(
        targetValue = if (reading.isLevel) wade.successGreen else wade.dataYellow,
        label = "levelBubbleColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ToolHeaderBar(
            title = stringResource(R.string.tool_level),
            accentColor = wade.dataYellow,
            onClose = onClose
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (reading.isLevel) wade.successGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, bubbleColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = if (!reading.sensorAvailable) {
                        "حساس الميلان غير متوفر في هذا الجهاز"
                    } else if (reading.isLevel) {
                        "مستوى أفقي متوازن تماماً"
                    } else {
                        "الحساسات نشطة مباشرة"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = bubbleColor,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", abs(reading.pitchDegrees))}°",
                    style = MaterialTheme.typography.displayLarge,
                    color = bubbleColor,
                    modifier = Modifier.testTag("level_angle_text")
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "ميلان جانبي: ${String.format(Locale.US, "%.1f", reading.rollDegrees)}°",
                    style = DigitalTechnicalStyle,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            // Live Spirit Bubble Dial
            val dialBorder = wade.glassBorder
            val dialBg = MaterialTheme.colorScheme.surfaceContainerLow
            Canvas(
                modifier = Modifier
                    .size(230.dp)
                    .testTag("level_bubble_canvas")
            ) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = dialBg, radius = r, center = center)
                drawCircle(color = dialBorder, radius = r, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
                drawCircle(color = dialBorder, radius = r * 0.35f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))

                // Crosshairs
                drawLine(dialBorder, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 1.5.dp.toPx())
                drawLine(dialBorder, Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1.5.dp.toPx())

                val maxOffset = r - 28.dp.toPx()
                val dx = (reading.rollDegrees / 45f).coerceIn(-1f, 1f) * maxOffset
                val dy = (reading.pitchDegrees / 45f).coerceIn(-1f, 1f) * maxOffset
                val bubbleCenter = Offset(center.x + dx, center.y + dy)

                drawCircle(color = bubbleColor.copy(alpha = 0.25f), radius = 32.dp.toPx(), center = bubbleCenter)
                drawCircle(color = bubbleColor, radius = 20.dp.toPx(), center = bubbleCenter)
            }
        }
    }
}

// ==================== 3. PYTHAGORAS INDIRECT HEIGHT ====================
@Composable
fun PythagorasToolSheet(
    state: PythagorasUiState,
    toolsVm: ToolsViewModel,
    onSnipeLaser: () -> Double?,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val wade = LocalWadeColors.current

    fun snipeInto(setter: (String) -> Unit) {
        val v = onSnipeLaser()
        if (v != null) setter(String.format(Locale.US, "%.2f", v))
        else onShowMessage("فعّل الليزر أو وضع المحاكاة من زر البلوتوث")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ToolHeaderBar(
            title = stringResource(R.string.tool_pyth),
            accentColor = wade.pythPurple,
            onClose = onClose
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Color-coded Right Triangle Diagram
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, wade.glassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(28.dp)) {
                    val pBottomLeft = Offset(size.width * 0.12f, size.height * 0.88f)
                    val pBottomRight = Offset(size.width * 0.88f, size.height * 0.88f)
                    val pTopRight = Offset(size.width * 0.88f, size.height * 0.12f)

                    // Right angle marker
                    val sq = 18.dp.toPx()
                    drawLine(
                        Color.Gray.copy(alpha = 0.5f),
                        Offset(pBottomRight.x - sq, pBottomRight.y),
                        Offset(pBottomRight.x - sq, pBottomRight.y - sq),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawLine(
                        Color.Gray.copy(alpha = 0.5f),
                        Offset(pBottomRight.x - sq, pBottomRight.y - sq),
                        Offset(pBottomRight.x, pBottomRight.y - sq),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )

                    // Hypotenuse (Red)
                    drawLine(wade.errorRed, pBottomLeft, pTopRight, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                    // Base (Green)
                    drawLine(wade.successGreen, pBottomLeft, pBottomRight, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                    // Height (Purple)
                    drawLine(wade.pythPurple, pBottomRight, pTopRight, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            LaserInputField(
                value = state.hypotenuse,
                onValueChange = toolsVm::setPythHyp,
                placeholder = "الوتر المائل (الأحمر)",
                onSnipeClick = { snipeInto(toolsVm::setPythHyp) },
                accentColor = wade.errorRed,
                testTagPrefix = "pyth_hyp"
            )

            LaserInputField(
                value = state.base,
                onValueChange = toolsVm::setPythBase,
                placeholder = "القاعدة الأفقية (الأخضر)",
                onSnipeClick = { snipeInto(toolsVm::setPythBase) },
                accentColor = wade.successGreen,
                testTagPrefix = "pyth_base"
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, wade.pythPurple.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("الارتفاع المحسوب (البنفسجي)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.calculatedHeight?.let { "${String.format(Locale.US, "%.2f", it)} m" } ?: "0.00 m",
                        style = MaterialTheme.typography.displaySmall,
                        color = wade.pythPurple,
                        modifier = Modifier.testTag("pyth_result")
                    )
                }
            }
        }
    }
}

// ==================== 4. QUICK WALL AREA ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickWallToolSheet(
    state: QuickWallUiState,
    toolsVm: ToolsViewModel,
    onSnipeLaser: () -> Double?,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val wade = LocalWadeColors.current

    fun snipeInto(setter: (String) -> Unit) {
        val v = onSnipeLaser()
        if (v != null) setter(String.format(Locale.US, "%.2f", v))
        else onShowMessage("فعّل الليزر أو وضع المحاكاة من زر البلوتوث")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ToolHeaderBar(
            title = stringResource(R.string.tool_wall_area),
            accentColor = wade.wallPink,
            onClose = onClose,
            trailingContent = {
                IconButton(
                    onClick = toolsVm::clearQuickWalls,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("wa_clear_button")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_clear), tint = wade.errorRed)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الارتفاع الثابت للجدران (m)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    LaserInputField(
                        value = state.fixedHeight,
                        onValueChange = toolsVm::setQuickWallHeight,
                        placeholder = "الارتفاع",
                        onSnipeClick = { snipeInto(toolsVm::setQuickWallHeight) },
                        testTagPrefix = "wa_height"
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, wade.wallPink.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تراكم أطوال الجدران", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LaserInputField(
                            value = state.currentLengthInput,
                            onValueChange = toolsVm::setQuickWallLengthInput,
                            placeholder = "طول الجدار (m)",
                            onSnipeClick = { snipeInto(toolsVm::setQuickWallLengthInput) },
                            accentColor = wade.wallPink,
                            modifier = Modifier.weight(1f),
                            testTagPrefix = "wa_len"
                        )
                        Button(
                            onClick = {
                                if (!toolsVm.addQuickWallLength()) {
                                    onShowMessage("أدخل طولاً صحيحاً")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("wa_add_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة طول")
                        }
                    }

                    if (state.lengths.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.lengths.forEachIndexed { idx, len ->
                                Surface(
                                    onClick = { toolsVm.removeQuickWallLengthAt(idx) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = wade.cyberBlue.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "+ ${String.format(Locale.US, "%.2f", len)} m",
                                            style = DigitalTechnicalStyle,
                                            color = wade.cyberBlue
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "حذف الطول",
                                            tint = wade.cyberBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.5.dp, wade.cyberBlue.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("إجمالي مساحة الجدران", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    Text(
                        text = "${String.format(Locale.US, "%.2f", state.totalArea)} m²",
                        style = DigitalDisplayStyle,
                        color = wade.cyberBlue,
                        modifier = Modifier.testTag("wa_total_area")
                    )
                    if (state.totalArea > 0.0) {
                        Button(
                            onClick = {
                                val err = toolsVm.transferQuickWallToFullHouse()
                                if (err != null) {
                                    onShowMessage(err)
                                } else {
                                    onShowMessage("تم ترحيل الجدار المجمّع (${String.format(Locale.US, "%.2f", state.totalArea)} m²) إلى الذرعة الشاملة")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("wa_transfer_to_fh_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("إضافة إلى جدول الذرعة الشاملة")
                        }
                    }
                }
            }
        }
    }
}
