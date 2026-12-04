package com.example.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MaterialCategory
import com.example.data.MaterialEstimate
import com.example.data.ProjectDocument
import com.example.ui.components.LaserInputField
import com.example.ui.components.ProjectSelectorDropdown
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.components.ToolHeaderBar
import com.example.ui.theme.DigitalDisplayStyle
import com.example.ui.theme.LocalWadeColors
import com.example.viewmodel.MaterialsUiState
import com.example.viewmodel.ToolsViewModel
import java.util.Locale

private val tileSizes = listOf(
    0.04 to "20×20 سم",
    0.09 to "30×30 سم",
    0.16 to "40×40 سم",
    0.25 to "50×50 سم",
    0.36 to "60×60 سم",
    0.64 to "80×80 سم",
    0.72 to "120×60 سم"
)

@Composable
fun MaterialsToolSheet(
    state: MaterialsUiState,
    toolsVm: ToolsViewModel,
    wastePercent: Int,
    projects: List<ProjectDocument>,
    onSnipeLaser: () -> Double?,
    onSaveMaterialToProject: (ProjectDocument, MaterialEstimate) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val wade = LocalWadeColors.current
    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }
    LaunchedEffect(projects) {
        if (selectedProjectId == null || projects.none { it.id == selectedProjectId }) {
            selectedProjectId = projects.firstOrNull()?.id
        }
    }
    var tileDropdownExpanded by remember { mutableStateOf(false) }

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
            title = stringResource(R.string.tool_materials),
            accentColor = wade.dataYellow,
            onClose = onClose,
            trailingContent = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = wade.dataYellow.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "تلف $wastePercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = wade.dataYellow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 6 Category Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MaterialCategory.entries.forEach { cat ->
                        val selected = state.selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { toolsVm.selectMaterialCategory(cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = wade.cyberBlue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("mat_tab_${cat.key}")
                        )
                    }
                }
            }

            // Inputs Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.selectedCategory == MaterialCategory.BRICK) {
                            SegmentedToggleRow(
                                options = listOf("جدار 12 سم", "جدار 24 سم"),
                                selectedIndex = if (state.brickWallThicknessCm == 24) 1 else 0,
                                onSelect = { toolsVm.setBrickThickness(if (it == 1) 24 else 12) },
                                activeColor = wade.dataYellow
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LaserInputField(
                                value = state.lengthInput,
                                onValueChange = toolsVm::setMatLength,
                                placeholder = "الطول (m)",
                                onSnipeClick = { snipeInto(toolsVm::setMatLength) },
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "mat_len"
                            )
                            LaserInputField(
                                value = state.heightOrWidthInput,
                                onValueChange = toolsVm::setMatHeight,
                                placeholder = "الارتفاع / العرض (m)",
                                onSnipeClick = { snipeInto(toolsVm::setMatHeight) },
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "mat_height"
                            )
                        }

                        when (state.selectedCategory) {
                            MaterialCategory.PAINT -> {
                                SegmentedToggleRow(
                                    options = listOf("صبغ وجهين (2)", "صبغ 3 أوجه (3)"),
                                    selectedIndex = if (state.paintLayers == 3) 1 else 0,
                                    onSelect = { toolsVm.setPaintLayers(if (it == 1) 3 else 2) },
                                    activeColor = wade.cyberBlue
                                )
                            }
                            MaterialCategory.TILE -> {
                                val currentLabel = tileSizes.firstOrNull { it.first == state.tileAreaSqm }?.second ?: "60×60 سم"
                                Box {
                                    Surface(
                                        onClick = { tileDropdownExpanded = true },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, wade.glassBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("tile_size_selector")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Text("قياس الكاشي: $currentLabel", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = tileDropdownExpanded,
                                        onDismissRequest = { tileDropdownExpanded = false }
                                    ) {
                                        tileSizes.forEach { (area, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    toolsVm.setTileSize(area)
                                                    tileDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            MaterialCategory.CONCRETE -> {
                                LaserInputField(
                                    value = state.concreteThicknessMeters,
                                    onValueChange = toolsVm::setConcreteThickness,
                                    placeholder = "سمك الصب بالمتر (مثال 0.15)",
                                    onSnipeClick = { snipeInto(toolsVm::setConcreteThickness) },
                                    testTagPrefix = "mat_conc_thick"
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }

            // Calculate CTA
            item {
                Button(
                    onClick = {
                        val err = toolsVm.calculateMaterial(wastePercent)
                        if (err != null) onShowMessage(err)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("mat_calc_button")
                ) {
                    Icon(Icons.Default.Calculate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("احسب الكمية", style = MaterialTheme.typography.titleMedium)
                }
            }

            // Result Card
            state.lastResult?.let { result ->
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.5.dp, wade.cyberBlue.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mat_result_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = wade.cyberBlue
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(result.primaryLabel, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = result.primaryValue,
                                    style = DigitalDisplayStyle,
                                    color = wade.dataYellow
                                )
                            }
                            if (result.extraLines.isNotEmpty()) {
                                HorizontalDivider(color = wade.glassBorder)
                                result.extraLines.forEach { (k, v) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                        Text(v, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Save to Project Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProjectSelectorDropdown(
                        projects = projects,
                        selectedProjectId = selectedProjectId,
                        onSelectProject = { selectedProjectId = it },
                        modifier = Modifier.weight(1f),
                        testTag = "mat_project_select"
                    )
                    Button(
                        onClick = {
                            val res = state.lastResult
                            val proj = projects.firstOrNull { it.id == selectedProjectId }
                            when {
                                res == null -> onShowMessage("احسب الكمية أولاً")
                                proj == null -> onShowMessage("الرجاء اختيار مشروع للحفظ")
                                else -> onSaveMaterialToProject(proj, res)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("mat_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ")
                    }
                }
            }
        }
    }
}
