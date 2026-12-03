package androidx.compose.material.icons.automirrored.filled

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

private fun autoMirroredIcon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
    materialIcon(name = name, autoMirror = true) { materialPath(pathBuilder = block) }

val Icons.AutoMirrored.Filled.Logout: ImageVector by lazy {
    autoMirroredIcon("AutoMirrored.Filled.Logout") {
        moveTo(17f, 7f)
        lineToRelative(-1.41f, 1.41f)
        lineTo(18.17f, 11f)
        horizontalLineTo(8f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(10.17f)
        lineToRelative(-2.58f, 2.58f)
        lineTo(17f, 17f)
        lineToRelative(5f, -5f)
        close()
        moveTo(4f, 5f)
        horizontalLineToRelative(8f)
        verticalLineTo(3f)
        horizontalLineTo(4f)
        curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f)
        verticalLineToRelative(14f)
        curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
        horizontalLineToRelative(8f)
        verticalLineToRelative(-2f)
        horizontalLineTo(4f)
        verticalLineTo(5f)
        close()
    }
}

val Icons.AutoMirrored.Filled.Undo: ImageVector by lazy {
    autoMirroredIcon("AutoMirrored.Filled.Undo") {
        moveTo(12.5f, 8f)
        curveToRelative(-2.65f, 0f, -5.05f, 0.99f, -6.9f, 2.6f)
        lineTo(2f, 7f)
        verticalLineToRelative(9f)
        horizontalLineToRelative(9f)
        lineToRelative(-3.62f, -3.62f)
        curveToRelative(1.39f, -1.16f, 3.16f, -1.88f, 5.12f, -1.88f)
        curveToRelative(3.54f, 0f, 6.55f, 2.31f, 7.6f, 5.5f)
        lineToRelative(2.37f, -0.78f)
        curveTo(21.08f, 11.03f, 17.15f, 8f, 12.5f, 8f)
        close()
    }
}

val Icons.AutoMirrored.Filled.VolumeOff: ImageVector by lazy {
    autoMirroredIcon("AutoMirrored.Filled.VolumeOff") {
        moveTo(16.5f, 12f)
        curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
        verticalLineToRelative(2.21f)
        lineToRelative(2.45f, 2.45f)
        curveToRelative(0.03f, -0.2f, 0.05f, -0.41f, 0.05f, -0.63f)
        close()
        moveTo(19f, 12f)
        curveToRelative(0f, 0.94f, -0.2f, 1.82f, -0.54f, 2.64f)
        lineToRelative(1.51f, 1.51f)
        curveTo(20.63f, 14.91f, 21f, 13.5f, 21f, 12f)
        curveToRelative(0f, -4.28f, -2.99f, -7.86f, -7f, -8.77f)
        verticalLineToRelative(2.06f)
        curveToRelative(2.89f, 0.86f, 5f, 3.54f, 5f, 6.71f)
        close()
        moveTo(4.27f, 3f)
        lineTo(3f, 4.27f)
        lineTo(7.73f, 9f)
        horizontalLineTo(3f)
        verticalLineToRelative(6f)
        horizontalLineToRelative(4f)
        lineToRelative(5f, 5f)
        verticalLineToRelative(-6.73f)
        lineToRelative(4.25f, 4.25f)
        curveToRelative(-0.67f, 0.52f, -1.42f, 0.93f, -2.25f, 1.18f)
        verticalLineToRelative(2.06f)
        curveToRelative(1.38f, -0.31f, 2.63f, -0.95f, 3.69f, -1.81f)
        lineTo(19.73f, 21f)
        lineTo(21f, 19.73f)
        lineToRelative(-9f, -9f)
        lineTo(4.27f, 3f)
        close()
        moveTo(12f, 4f)
        lineTo(9.91f, 6.09f)
        lineTo(12f, 8.18f)
        verticalLineTo(4f)
        close()
    }
}

val Icons.AutoMirrored.Filled.VolumeUp: ImageVector by lazy {
    autoMirroredIcon("AutoMirrored.Filled.VolumeUp") {
        moveTo(3f, 9f)
        verticalLineToRelative(6f)
        horizontalLineToRelative(4f)
        lineToRelative(5f, 5f)
        verticalLineTo(4f)
        lineTo(7f, 9f)
        horizontalLineTo(3f)
        close()
        moveTo(16.5f, 12f)
        curveToRelative(0f, -1.77f, -1.02f, -3.29f, -2.5f, -4.03f)
        verticalLineToRelative(8.05f)
        curveToRelative(1.48f, -0.73f, 2.5f, -2.25f, 2.5f, -4.02f)
        close()
        moveTo(14f, 3.23f)
        verticalLineToRelative(2.06f)
        curveToRelative(2.89f, 0.86f, 5f, 3.54f, 5f, 6.71f)
        reflectiveCurveToRelative(-2.11f, 5.85f, -5f, 6.71f)
        verticalLineToRelative(2.06f)
        curveToRelative(4.01f, -0.91f, 7f, -4.49f, 7f, -8.77f)
        reflectiveCurveToRelative(-2.99f, -7.86f, -7f, -8.77f)
        close()
    }
}
