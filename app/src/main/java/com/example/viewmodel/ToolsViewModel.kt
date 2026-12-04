package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.DeductionMode
import com.example.data.MaterialCategory
import com.example.data.MaterialEstimate
import com.example.data.OpeningDeduction
import com.example.data.RoomMeasurement
import com.example.data.SketchLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

data class FullHouseUiState(
    val modeIsWall: Boolean = false,
    val fixedHeight: String = "",
    val roomLength: String = "",
    val roomWidth: String = "",
    val wallLength: String = "",
    val wallWidth: String = "",
    val multiplier: String = "1",
    val openingWidth: String = "",
    val openingHeight: String = "",
    val openingMultiplier: String = "1",
    val deductionMode: DeductionMode = DeductionMode.FULL,
    val unitPrice: String = "",
    val rooms: List<RoomMeasurement> = emptyList(),
    val openings: List<OpeningDeduction> = emptyList()
) {
    val grossArea: Double get() = rooms.sumOf { it.area }
    val openingsTotalArea: Double get() = openings.sumOf { it.area }
    val effectiveDeduction: Double
        get() = when (deductionMode) {
            DeductionMode.FULL -> openingsTotalArea
            DeductionMode.HALF -> openingsTotalArea / 2.0
            DeductionMode.NONE -> 0.0
        }
    val netArea: Double get() = max(0.0, grossArea - effectiveDeduction)
    val totalCost: Double get() = netArea * (unitPrice.toDoubleOrNull() ?: 0.0)
}

data class MaterialsUiState(
    val selectedCategory: MaterialCategory = MaterialCategory.BRICK,
    val brickWallThicknessCm: Int = 24,
    val lengthInput: String = "",
    val heightOrWidthInput: String = "",
    val paintLayers: Int = 2,
    val tileAreaSqm: Double = 0.36,
    val concreteThicknessMeters: String = "0.10",
    val lastResult: MaterialEstimate? = null
)

data class PythagorasUiState(
    val hypotenuse: String = "",
    val base: String = ""
) {
    val calculatedHeight: Double?
        get() {
            val h = hypotenuse.toDoubleOrNull() ?: return null
            val b = base.toDoubleOrNull() ?: return null
            return if (h > b && h > 0.0 && b >= 0.0) sqrt(h * h - b * b) else null
        }
}

data class QuickWallUiState(
    val fixedHeight: String = "",
    val currentLengthInput: String = "",
    val lengths: List<Double> = emptyList()
) {
    val totalArea: Double get() = lengths.sum() * (fixedHeight.toDoubleOrNull() ?: 0.0)
}

data class StakeOutUiState(
    val targetMetersInput: String = "0.60",
    val manualSliderCm: Float = 0f
) {
    val targetMeters: Double get() = (targetMetersInput.toDoubleOrNull() ?: 0.60).coerceAtLeast(0.05)
}

data class SketchUiState(
    val lines: List<SketchLine> = emptyList(),
    val snapEnabled: Boolean = true
)

class ToolsViewModel : ViewModel() {

    private val _fullHouse = MutableStateFlow(FullHouseUiState())
    val fullHouse: StateFlow<FullHouseUiState> = _fullHouse.asStateFlow()

    private val _materials = MutableStateFlow(MaterialsUiState())
    val materials: StateFlow<MaterialsUiState> = _materials.asStateFlow()

    private val _pythagoras = MutableStateFlow(PythagorasUiState())
    val pythagoras: StateFlow<PythagorasUiState> = _pythagoras.asStateFlow()

    private val _quickWall = MutableStateFlow(QuickWallUiState())
    val quickWall: StateFlow<QuickWallUiState> = _quickWall.asStateFlow()

    private val _stakeOut = MutableStateFlow(StakeOutUiState())
    val stakeOut: StateFlow<StakeOutUiState> = _stakeOut.asStateFlow()

    private val _sketch = MutableStateFlow(SketchUiState())
    val sketch: StateFlow<SketchUiState> = _sketch.asStateFlow()

    // --- 1. Full House ---
    fun setFhWallMode(isWall: Boolean) = _fullHouse.update { it.copy(modeIsWall = isWall) }
    fun setFhHeight(v: String) = _fullHouse.update { it.copy(fixedHeight = v) }
    fun setFhRoomLength(v: String) = _fullHouse.update { it.copy(roomLength = v) }
    fun setFhRoomWidth(v: String) = _fullHouse.update { it.copy(roomWidth = v) }
    fun setFhWallLength(v: String) = _fullHouse.update { it.copy(wallLength = v) }
    fun setFhWallWidth(v: String) = _fullHouse.update { it.copy(wallWidth = v) }
    fun setFhMultiplier(v: String) = _fullHouse.update { it.copy(multiplier = v) }
    fun setFhOpeningWidth(v: String) = _fullHouse.update { it.copy(openingWidth = v) }
    fun setFhOpeningHeight(v: String) = _fullHouse.update { it.copy(openingHeight = v) }
    fun setFhOpeningMultiplier(v: String) = _fullHouse.update { it.copy(openingMultiplier = v) }
    fun setFhDeductionMode(mode: DeductionMode) = _fullHouse.update { it.copy(deductionMode = mode) }
    fun setFhUnitPrice(v: String) = _fullHouse.update { it.copy(unitPrice = v) }

    fun addFullHouseItem(): String? {
        val st = _fullHouse.value
        val mult = (st.multiplier.toIntOrNull() ?: 1).coerceAtLeast(1)
        if (!st.modeIsWall) {
            val h = st.fixedHeight.toDoubleOrNull() ?: 0.0
            val l = st.roomLength.toDoubleOrNull() ?: 0.0
            val w = st.roomWidth.toDoubleOrNull() ?: 0.0
            if (h <= 0.0 || l <= 0.0 || w <= 0.0) return "يرجى إدخال الطول والعرض والارتفاع"
            val totalArea = ((2.0 * (l + w) * h) + (l * w)) * mult
            val item = RoomMeasurement("غرفة", l, w, h, mult, totalArea)
            _fullHouse.update {
                it.copy(
                    rooms = listOf(item) + it.rooms,
                    roomLength = "",
                    roomWidth = "",
                    multiplier = "1"
                )
            }
            return null
        } else {
            val l = st.wallLength.toDoubleOrNull() ?: 0.0
            val w = st.wallWidth.toDoubleOrNull() ?: 0.0
            if (l <= 0.0 || w <= 0.0) return "يرجى إدخال الطول والعرض للجدار"
            val totalArea = (l * w) * mult
            val item = RoomMeasurement("جدار", l, w, 0.0, mult, totalArea)
            _fullHouse.update {
                it.copy(
                    rooms = listOf(item) + it.rooms,
                    wallLength = "",
                    multiplier = "1"
                )
            }
            return null
        }
    }

    fun addFullHouseOpening(): String? {
        val st = _fullHouse.value
        val w = st.openingWidth.toDoubleOrNull() ?: 0.0
        val h = st.openingHeight.toDoubleOrNull() ?: 0.0
        val mult = (st.openingMultiplier.toIntOrNull() ?: 1).coerceAtLeast(1)
        if (w <= 0.0 || h <= 0.0) return "يرجى إدخال عرض وارتفاع الفتحة"
        val item = OpeningDeduction(w, h, mult, w * h * mult)
        _fullHouse.update {
            it.copy(
                openings = listOf(item) + it.openings,
                openingWidth = "",
                openingHeight = "",
                openingMultiplier = "1"
            )
        }
        return null
    }

    fun undoLastRoom(): Boolean {
        val list = _fullHouse.value.rooms
        if (list.isEmpty()) return false
        _fullHouse.update { it.copy(rooms = list.drop(1)) }
        return true
    }

    fun undoLastOpening(): Boolean {
        val list = _fullHouse.value.openings
        if (list.isEmpty()) return false
        _fullHouse.update { it.copy(openings = list.drop(1)) }
        return true
    }

    fun removeRoomAt(index: Int) {
        _fullHouse.update { st ->
            if (index !in st.rooms.indices) st
            else st.copy(rooms = st.rooms.toMutableList().apply { removeAt(index) })
        }
    }

    fun removeOpeningAt(index: Int) {
        _fullHouse.update { st ->
            if (index !in st.openings.indices) st
            else st.copy(openings = st.openings.toMutableList().apply { removeAt(index) })
        }
    }

    fun loadFullHouseFromProject(
        rooms: List<RoomMeasurement>,
        openings: List<OpeningDeduction>,
        deductionModeCode: String,
        unitPrice: Double
    ) {
        _fullHouse.update {
            it.copy(
                rooms = rooms,
                openings = openings,
                deductionMode = DeductionMode.fromCode(deductionModeCode),
                unitPrice = if (unitPrice > 0.0) {
                    if (unitPrice % 1.0 == 0.0) unitPrice.toLong().toString() else unitPrice.toString()
                } else it.unitPrice
            )
        }
    }

    fun resetFullHouse() {
        _fullHouse.update {
            it.copy(rooms = emptyList(), openings = emptyList(), roomLength = "", roomWidth = "", wallLength = "")
        }
    }

    // --- 2. Materials Estimator ---
    fun selectMaterialCategory(cat: MaterialCategory) =
        _materials.update { it.copy(selectedCategory = cat, lastResult = null) }
    fun setBrickThickness(cm: Int) = _materials.update { it.copy(brickWallThicknessCm = cm) }
    fun setMatLength(v: String) = _materials.update { it.copy(lengthInput = v) }
    fun setMatHeight(v: String) = _materials.update { it.copy(heightOrWidthInput = v) }
    fun setPaintLayers(layers: Int) = _materials.update { it.copy(paintLayers = layers) }
    fun setTileSize(areaSqm: Double) = _materials.update { it.copy(tileAreaSqm = areaSqm) }
    fun setConcreteThickness(v: String) = _materials.update { it.copy(concreteThicknessMeters = v) }

    fun calculateMaterial(wastePercent: Int): String? {
        val st = _materials.value
        val l = st.lengthInput.toDoubleOrNull() ?: 0.0
        val h = st.heightOrWidthInput.toDoubleOrNull() ?: 0.0
        if (l <= 0.0 || h <= 0.0) return "يرجى إدخال الطول والارتفاع/العرض"

        val area = l * h
        val wm = 1.0 + (wastePercent / 100.0)

        val estimate = when (st.selectedCategory) {
            MaterialCategory.BRICK -> {
                val perSqm = if (st.brickWallThicknessCm == 24) 110.0 else 55.0
                val bricks = ceil(area * perSqm * wm).toInt()
                val cementBags = ceil((bricks / 1000.0) * 3.0).toInt()
                val sandCubic = String.format(Locale.US, "%.1f", (bricks / 1000.0) * 0.5)
                MaterialEstimate(
                    categoryKey = MaterialCategory.BRICK.key,
                    title = "طابوق (${st.brickWallThicknessCm} سم)",
                    summary = "$bricks طابوقة | أسمنت: $cementBags كيس | رمل: $sandCubic m³",
                    primaryLabel = "عدد الطابوق (+تلف $wastePercent%)",
                    primaryValue = "$bricks طابوقة",
                    extraLines = listOf(
                        "أسمنت مطلوب" to "$cementBags كيس",
                        "رمل مطلوب" to "$sandCubic m³"
                    )
                )
            }
            MaterialCategory.BLOCK -> {
                val blocks = ceil(area * 12.5 * wm).toInt()
                val cementBags = ceil(area * 0.25).toInt()
                MaterialEstimate(
                    categoryKey = MaterialCategory.BLOCK.key,
                    title = "بلوك بناء",
                    summary = "$blocks بلوكة | أسمنت: $cementBags كيس",
                    primaryLabel = "العدد التقريبي (+تلف $wastePercent%)",
                    primaryValue = "$blocks بلوكة",
                    extraLines = listOf("أسمنت مقترح" to "$cementBags كيس")
                )
            }
            MaterialCategory.TILE -> {
                val pcs = ceil((area / st.tileAreaSqm) * wm).toInt()
                MaterialEstimate(
                    categoryKey = MaterialCategory.TILE.key,
                    title = "كاشي / سيراميك",
                    summary = "$pcs قطعة (مساحة ${String.format(Locale.US, "%.2f", area)} m²)",
                    primaryLabel = "عدد القطع (+تلف $wastePercent%)",
                    primaryValue = "$pcs قطعة",
                    extraLines = listOf("المساحة الصافية" to "${String.format(Locale.US, "%.2f", area)} m²")
                )
            }
            MaterialCategory.PAINT -> {
                val gallons = ceil(((area * st.paintLayers) / 35.0) * wm).toInt()
                MaterialEstimate(
                    categoryKey = MaterialCategory.PAINT.key,
                    title = "صبغ (${st.paintLayers} أوجه)",
                    summary = "$gallons غالون (5 لتر)",
                    primaryLabel = "عدد الغالونات (+تلف $wastePercent%)",
                    primaryValue = "$gallons غالون",
                    extraLines = listOf("المساحة المغطاة" to "${String.format(Locale.US, "%.2f", area)} m²")
                )
            }
            MaterialCategory.CONCRETE -> {
                val th = (st.concreteThicknessMeters.toDoubleOrNull() ?: 0.1).coerceAtLeast(0.01)
                val vol = area * th * wm
                val volStr = String.format(Locale.US, "%.2f", vol)
                val cement = ceil(vol * 7.0).toInt()
                val sand = String.format(Locale.US, "%.2f", vol * 0.45)
                val gravel = String.format(Locale.US, "%.2f", vol * 0.90)
                MaterialEstimate(
                    categoryKey = MaterialCategory.CONCRETE.key,
                    title = "خرسانة صب",
                    summary = "$volStr m³ | أسمنت: $cement كيس | رمل: $sand m³ | حصى: $gravel m³",
                    primaryLabel = "حجم الصب (+تلف $wastePercent%)",
                    primaryValue = "$volStr m³",
                    extraLines = listOf(
                        "أسمنت" to "$cement كيس",
                        "رمل" to "$sand m³",
                        "حصى" to "$gravel m³"
                    )
                )
            }
            MaterialCategory.GYPSUM -> {
                val tiles = ceil((area / 0.36) * wm).toInt()
                val mainT = ceil((ceil(h / 1.2) * l) / 3.6).toInt()
                val cross120 = ceil(area / 0.72).toInt()
                val cross60 = ceil(area / 0.36).toInt()
                val angle = ceil(((l + h) * 2.0) / 3.0).toInt()
                MaterialEstimate(
                    categoryKey = MaterialCategory.GYPSUM.key,
                    title = "سقوف ثانوية (60×60)",
                    summary = "$tiles بلاطة | Main T: $mainT | Cross120: $cross120 | زاوية: $angle",
                    primaryLabel = "البلاطات (+تلف $wastePercent%)",
                    primaryValue = "$tiles بلاطة",
                    extraLines = listOf(
                        "Main T (3.6m)" to "$mainT قطعة",
                        "Cross T (1.2m)" to "$cross120 قطعة",
                        "Cross T (0.6m)" to "$cross60 قطعة",
                        "زاوية جدار (3m)" to "$angle قطعة"
                    )
                )
            }
        }
        _materials.update { it.copy(lastResult = estimate) }
        return null
    }

    // --- 3. Pythagoras ---
    fun setPythHyp(v: String) = _pythagoras.update { it.copy(hypotenuse = v) }
    fun setPythBase(v: String) = _pythagoras.update { it.copy(base = v) }

    // --- 4. Quick Wall Area ---
    fun setQuickWallHeight(v: String) = _quickWall.update { it.copy(fixedHeight = v) }
    fun setQuickWallLengthInput(v: String) = _quickWall.update { it.copy(currentLengthInput = v) }
    fun addQuickWallLength(): Boolean {
        val len = _quickWall.value.currentLengthInput.toDoubleOrNull() ?: 0.0
        if (len <= 0.0) return false
        _quickWall.update { it.copy(lengths = it.lengths + len, currentLengthInput = "") }
        return true
    }
    fun removeQuickWallLengthAt(index: Int) {
        _quickWall.update { st ->
            if (index !in st.lengths.indices) st
            else st.copy(lengths = st.lengths.toMutableList().apply { removeAt(index) })
        }
    }
    fun transferQuickWallToFullHouse(): String? {
        val st = _quickWall.value
        val h = st.fixedHeight.toDoubleOrNull() ?: 0.0
        val totalLen = st.lengths.sum()
        if (h <= 0.0) return "يرجى إدخال ارتفاع الجدران أولاً"
        if (totalLen <= 0.0) return "يرجى إضافة طول جدار واحد على الأقل"
        val area = totalLen * h
        val item = RoomMeasurement("جدار", totalLen, h, 0.0, 1, area)
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
        return null
    }
    fun clearQuickWalls() = _quickWall.update { it.copy(lengths = emptyList(), currentLengthInput = "") }

    // --- 5. Stake Out ---
    fun setStakeTarget(v: String) = _stakeOut.update { it.copy(targetMetersInput = v) }
    fun setStakeSliderCm(cm: Float) = _stakeOut.update { it.copy(manualSliderCm = cm) }

    // --- 6. CAD Sketch ---
    fun addSketchLine(line: SketchLine) = _sketch.update { it.copy(lines = it.lines + line) }
    fun undoSketchLine() = _sketch.update { it.copy(lines = it.lines.dropLast(1)) }
    fun clearSketch() = _sketch.update { it.copy(lines = emptyList()) }
    fun toggleSketchSnap() = _sketch.update { it.copy(snapEnabled = !it.snapEnabled) }
    fun loadSketchLines(lines: List<SketchLine>) = _sketch.update { it.copy(lines = lines) }
}
