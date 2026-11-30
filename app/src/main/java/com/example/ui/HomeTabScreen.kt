package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EngineeringTool
import com.example.data.ProjectDocument
import com.example.data.UiState
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import java.util.Locale

@Composable
fun HomeTabScreen(
    projectsState: UiState<List<ProjectDocument>>,
    onAddProjectClick: () -> Unit,
    onOpenProject: (ProjectDocument) -> Unit,
    onDeleteProject: (ProjectDocument) -> Unit,
    onOpenTool: (EngineeringTool) -> Unit
) {
    val wade = LocalWadeColors.current
    var searchQuery by remember { mutableStateOf("") }
    var projectToDelete by remember { mutableStateOf<ProjectDocument?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // PROJECTS CARD
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.glassBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(wade.cyberBlue, wade.neonCyan, wade.cyberBlue)
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.projects_title),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.projects_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                Surface(
                                    onClick = onAddProjectClick,
                                    shape = RoundedCornerShape(14.dp),
                                    color = wade.cyberBlue,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("add_project_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = stringResource(R.string.cd_add_project),
                                            tint = Color.White
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            when (projectsState) {
                                is UiState.Loading -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = wade.cyberBlue,
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                }
                                is UiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = projectsState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    val projects = projectsState.data
                                    if (projects.size > 3) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            placeholder = { Text("بحث عن مشروع...") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Search, contentDescription = null)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 10.dp)
                                                .testTag("project_search_input")
                                        )
                                    }
                                    val filtered = remember(projects, searchQuery) {
                                        if (searchQuery.isBlank()) projects
                                        else projects.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
                                    }
                                    if (filtered.isEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(1.dp, wade.glassBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 24.dp, horizontal = 16.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.FolderOpen,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = stringResource(R.string.no_projects),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.outline
                                                )
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            filtered.forEach { proj ->
                                                ProjectRowCard(
                                                    project = proj,
                                                    onClick = { onOpenProject(proj) },
                                                    onDeleteClick = { projectToDelete = proj }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TOOLS HEADER
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = wade.cyberBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.tools_section_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            // 6 ENGINEERING TOOLS
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolCardItem(
                        title = stringResource(R.string.tool_full_house),
                        subtitle = stringResource(R.string.tool_full_house_desc),
                        icon = Icons.Default.Straighten,
                        accent = wade.neonCyan,
                        testTag = "tool_full_house",
                        onClick = { onOpenTool(EngineeringTool.FULL_HOUSE) }
                    )
                    ToolCardItem(
                        title = stringResource(R.string.tool_materials),
                        subtitle = stringResource(R.string.tool_materials_desc),
                        icon = Icons.Default.Inventory2,
                        accent = wade.dataYellow,
                        testTag = "tool_materials",
                        onClick = { onOpenTool(EngineeringTool.MATERIALS) }
                    )
                    ToolCardItem(
                        title = stringResource(R.string.tool_stake_out),
                        subtitle = stringResource(R.string.tool_stake_out_desc),
                        icon = Icons.Default.MyLocation,
                        accent = wade.successGreen,
                        testTag = "tool_stake_out",
                        onClick = { onOpenTool(EngineeringTool.STAKE_OUT) }
                    )
                    ToolCardItem(
                        title = stringResource(R.string.tool_level),
                        subtitle = stringResource(R.string.tool_level_desc),
                        icon = Icons.Default.Balance,
                        accent = wade.dataYellow,
                        testTag = "tool_level",
                        onClick = { onOpenTool(EngineeringTool.LEVEL) }
                    )
                    ToolCardItem(
                        title = stringResource(R.string.tool_pyth),
                        subtitle = stringResource(R.string.tool_pyth_desc),
                        icon = Icons.Default.ChangeHistory,
                        accent = wade.pythPurple,
                        testTag = "tool_pyth",
                        onClick = { onOpenTool(EngineeringTool.PYTHAGORAS) }
                    )
                    ToolCardItem(
                        title = stringResource(R.string.tool_wall_area),
                        subtitle = stringResource(R.string.tool_wall_area_desc),
                        icon = Icons.Default.CropSquare,
                        accent = wade.wallPink,
                        testTag = "tool_wall_area",
                        onClick = { onOpenTool(EngineeringTool.WALL_AREA) }
                    )
                }
            }
        }
    }

    if (projectToDelete != null) {
        val target = projectToDelete!!
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("حذف المشروع؟") },
            text = { Text("سيتم حذف مشروع \"${target.name}\" وكافة قياساته وملاحظاته نهائياً من السحابة.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target)
                        projectToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = wade.errorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ProjectRowCard(
    project: ProjectDocument,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val wade = LocalWadeColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, wade.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_item_${project.id}")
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
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(wade.cyberBlue, Color(0xFF1D4ED8)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = project.name.trim().take(2),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = project.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        if (project.netArea > 0.0) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", project.netArea)} m²",
                                style = DigitalTechnicalStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                color = wade.successGreen
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_project_${project.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = wade.errorRed
                )
            }
        }
    }
}

@Composable
private fun ToolCardItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val wade = LocalWadeColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, wade.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
        }
    }
}
