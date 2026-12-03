package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProjectDocument
import com.example.data.SiteNoteDocument
import com.example.data.UiState
import com.example.export.ImageCompressor
import com.example.export.PdfInvoiceGenerator
import com.example.ui.theme.DigitalDisplayStyle
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectDetailSheet(
    project: ProjectDocument,
    notesState: UiState<List<SiteNoteDocument>>,
    fallbackCurrency: String,
    onAddTextNote: (String) -> Unit,
    onAddImageNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wade = LocalWadeColors.current

    var activeTab by remember { mutableIntStateOf(0) }
    var noteDraft by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageCompressor.compressUriToBase64(context, uri)
                    .onSuccess { b64 -> onAddImageNote(b64) }
                    .onFailure { onShowMessage(it.localizedMessage ?: "تعذر معالجة الصورة") }
            }
        }
    }

    val rooms = remember(project) { project.parsedRooms() }
    val openings = remember(project) { project.parsedOpenings() }
    val materials = remember(project) { project.parsedMaterials() }
    val sketchLines = remember(project) { project.parsedSketchLines() }
    val notesList = (notesState as? UiState.Success)?.data ?: emptyList()
    val currency = project.currency.ifBlank { fallbackCurrency }
    val fmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, wade.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("proj_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "رجوع للرئيسية"
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = project.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        // Tabs: BOQ vs Photos & Notes
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("الكشفية (الكميات)", style = MaterialTheme.typography.titleSmall) },
                modifier = Modifier.testTag("proj_tab_boq")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("الصور والملاحظات (${notesList.size})", style = MaterialTheme.typography.titleSmall) },
                modifier = Modifier.testTag("proj_tab_chat")
            )
        }

        if (activeTab == 0) {
            // BOQ TAB
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (rooms.isEmpty() && materials.isEmpty() && sketchLines.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, wade.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لم يتم حفظ ذرعات أو مواد لهذا المشروع بعد. افتح أي أداة هندسية واختر هذا المشروع للحفظ.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                }

                // Measurements section
                if (rooms.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, wade.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Straighten, contentDescription = null, tint = wade.neonCyan, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("تفاصيل الذرعة", style = MaterialTheme.typography.titleMedium, color = wade.neonCyan)
                                }
                                HorizontalDivider(color = wade.glassBorder)

                                rooms.forEach { r ->
                                    val desc = if (r.type == "غرفة") {
                                        "غرفة (${r.length}×${r.width}) H:${r.height}"
                                    } else {
                                        "جدار (${r.length}×${r.width})"
                                    }
                                    val cnt = if (r.count > 1) " ×${r.count}" else ""
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("$desc$cnt", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${String.format(Locale.US, "%.2f", r.area)} m²",
                                            style = DigitalTechnicalStyle,
                                            color = wade.neonCyan
                                        )
                                    }
                                }

                                if (openings.isNotEmpty()) {
                                    Text("الخصومات (الفتحات):", style = MaterialTheme.typography.labelSmall, color = wade.errorRed)
                                    openings.forEach { o ->
                                        val cnt = if (o.count > 1) " ×${o.count}" else ""
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(wade.errorRed.copy(alpha = 0.1f))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("فتحة ${o.width}×${o.height}$cnt", style = MaterialTheme.typography.bodySmall, color = wade.errorRed)
                                            Text(
                                                "-${String.format(Locale.US, "%.2f", o.area)} m²",
                                                style = DigitalTechnicalStyle,
                                                color = wade.errorRed
                                            )
                                        }
                                    }
                                }

                                // Net Area Box
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = wade.successGreen.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, wade.successGreen.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("الصافي النهائي للمساحة", style = MaterialTheme.typography.labelSmall, color = wade.successGreen)
                                        Text(
                                            "${String.format(Locale.US, "%.2f", project.netArea)} m²",
                                            style = DigitalDisplayStyle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                if (project.totalCost > 0.0) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = wade.dataYellow.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("الكلفة الإجمالية: ", style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "${fmt.format(project.totalCost.toLong())} $currency",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = wade.dataYellow
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Materials section
                if (materials.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, wade.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = wade.dataYellow, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("المواد المحسوبة", style = MaterialTheme.typography.titleMedium, color = wade.dataYellow)
                                }
                                HorizontalDivider(color = wade.glassBorder)
                                materials.values.forEach { m ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(m.title, style = MaterialTheme.typography.labelMedium, color = wade.dataYellow)
                                            Text(m.summary, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Saved Sketch Preview
                if (sketchLines.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, wade.glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Architecture, contentDescription = null, tint = wade.cyberBlue, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("المخطط الهندسي المحفوظ (${sketchLines.size} أضلاع)", style = MaterialTheme.typography.titleMedium, color = wade.cyberBlue)
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                ) {
                                    sketchLines.forEach { line ->
                                        drawLine(
                                            color = wade.cyberBlue,
                                            start = Offset(line.x1 * size.width, line.y1 * size.height),
                                            end = Offset(line.x2 * size.width, line.y2 * size.height),
                                            strokeWidth = 3.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export Actions Footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, wade.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { PdfInvoiceGenerator.printOrSavePdf(context, project, currency) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("proj_save_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("طباعة PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { PdfInvoiceGenerator.sharePdfFile(context, project, currency) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("proj_share_pdf_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ملف PDF", maxLines = 1)
                    }
                    Button(
                        onClick = { PdfInvoiceGenerator.shareReport(context, project, notesList, currency) },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.successGreen, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(50.dp)
                            .testTag("proj_share_report_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إرسال التقرير", maxLines = 1)
                    }
                }
            }
        } else {
            // CHAT / NOTES & PHOTOS TAB
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (notesState) {
                    is UiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    is UiState.Error -> {
                        Text(
                            text = notesState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center).padding(20.dp)
                        )
                    }
                    is UiState.Success -> {
                        if (notesState.data.isEmpty()) {
                            Text(
                                text = "لا توجد ملاحظات أو صور بعد. أضف ملاحظة أو اختر صورة من الأسفل.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.align(Alignment.Center).padding(24.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(notesState.data, key = { it.id }) { note ->
                                    SiteNoteCard(
                                        note = note,
                                        onDelete = { onDeleteNote(note.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Chat Input Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, wade.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .testTag("proj_pick_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = stringResource(R.string.cd_pick_photo),
                            tint = wade.cyberBlue
                        )
                    }

                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        placeholder = { Text("اكتب ملاحظة الموقع...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("proj_note_input")
                    )

                    IconButton(
                        onClick = {
                            if (noteDraft.isNotBlank()) {
                                onAddTextNote(noteDraft)
                                noteDraft = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(wade.cyberBlue)
                            .testTag("proj_send_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_note),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteNoteCard(
    note: SiteNoteDocument,
    onDelete: () -> Unit
) {
    val wade = LocalWadeColors.current
    val timeLabel = remember(note.createdAt) {
        val date = note.createdAt?.toDate() ?: Date()
        SimpleDateFormat("HH:mm  dd/MM", Locale.US).format(date)
    }

    Surface(
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, wade.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (note.type == "image") {
                val bitmap = remember(note.content) { ImageCompressor.decodeBase64Bitmap(note.content) }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = note.caption.ifBlank { "صورة موقع" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                if (note.caption.isNotBlank()) {
                    Text(note.caption, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Text(note.content, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = wade.errorRed.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
