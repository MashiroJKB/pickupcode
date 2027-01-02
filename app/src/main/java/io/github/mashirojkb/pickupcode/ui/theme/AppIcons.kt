package io.github.mashirojkb.pickupcode.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.PathFillType.Companion.EvenOdd
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 按需内联的精简 Material Rounded 矢量图标集（替代 25 MB+ 的 material-icons-extended 全量依赖）。
 * 全部路径严格保留 Material Symbols / Icons Rounded 官方 24dp 坐标规范。
 */
object AppIcons {

    // Core icons from material-icons-core (bundled with Material 3)
    val Add: ImageVector get() = Icons.Rounded.Add
    val Check: ImageVector get() = Icons.Rounded.Check
    val CheckCircle: ImageVector get() = Icons.Rounded.CheckCircle
    val Close: ImageVector get() = Icons.Rounded.Close
    val Edit: ImageVector get() = Icons.Rounded.Edit
    val Favorite: ImageVector get() = Icons.Rounded.Favorite
    val Home: ImageVector get() = Icons.Rounded.Home
    val Info: ImageVector get() = Icons.Rounded.Info
    val KeyboardArrowDown: ImageVector get() = Icons.Rounded.KeyboardArrowDown
    val Lock: ImageVector get() = Icons.Rounded.Lock
    val MoreVert: ImageVector get() = Icons.Rounded.MoreVert
    val Notifications: ImageVector get() = Icons.Rounded.Notifications
    val Person: ImageVector get() = Icons.Rounded.Person
    val PlayArrow: ImageVector get() = Icons.Rounded.PlayArrow
    val Search: ImageVector get() = Icons.Rounded.Search
    val Settings: ImageVector get() = Icons.Rounded.Settings
    val Share: ImageVector get() = Icons.Rounded.Share
    val ShoppingCart: ImageVector get() = Icons.Rounded.ShoppingCart
    val KeyboardArrowLeft: ImageVector get() = Icons.AutoMirrored.Rounded.KeyboardArrowLeft


    val AccessTime: ImageVector
        get() {
            if (_accessTime != null) return _accessTime!!
            _accessTime = materialIcon(name = "Rounded.AccessTime") {
            materialPath {
            moveTo(11.99f, 2.0f)
            curveTo(6.47f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
            curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
            reflectiveCurveTo(17.52f, 2.0f, 11.99f, 2.0f)
            close()
            moveTo(12.0f, 20.0f)
            curveToRelative(-4.42f, 0.0f, -8.0f, -3.58f, -8.0f, -8.0f)
            reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
            reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
            reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
            close()
            moveTo(11.78f, 7.0f)
            horizontalLineToRelative(-0.06f)
            curveToRelative(-0.4f, 0.0f, -0.72f, 0.32f, -0.72f, 0.72f)
            verticalLineToRelative(4.72f)
            curveToRelative(0.0f, 0.35f, 0.18f, 0.68f, 0.49f, 0.86f)
            lineToRelative(4.15f, 2.49f)
            curveToRelative(0.34f, 0.2f, 0.78f, 0.1f, 0.98f, -0.24f)
            curveToRelative(0.21f, -0.34f, 0.1f, -0.79f, -0.25f, -0.99f)
            lineToRelative(-3.87f, -2.3f)
            lineTo(12.5f, 7.72f)
            curveToRelative(0.0f, -0.4f, -0.32f, -0.72f, -0.72f, -0.72f)
            close()
            }
            }
            return _accessTime!!
        }
    private var _accessTime: ImageVector? = null

    val AdminPanelSettings: ImageVector
        get() {
            if (_adminPanelSettings != null) return _adminPanelSettings!!
            _adminPanelSettings = materialIcon(name = "Rounded.AdminPanelSettings") {
            materialPath {
            moveTo(17.0f, 11.0f)
            curveToRelative(0.34f, 0.0f, 0.67f, 0.04f, 1.0f, 0.09f)
            verticalLineTo(7.58f)
            curveToRelative(0.0f, -0.8f, -0.47f, -1.52f, -1.2f, -1.83f)
            lineToRelative(-5.5f, -2.4f)
            curveToRelative(-0.51f, -0.22f, -1.09f, -0.22f, -1.6f, 0.0f)
            lineToRelative(-5.5f, 2.4f)
            curveTo(3.47f, 6.07f, 3.0f, 6.79f, 3.0f, 7.58f)
            verticalLineToRelative(3.6f)
            curveToRelative(0.0f, 4.54f, 3.2f, 8.79f, 7.5f, 9.82f)
            curveToRelative(0.55f, -0.13f, 1.08f, -0.32f, 1.6f, -0.55f)
            curveTo(11.41f, 19.47f, 11.0f, 18.28f, 11.0f, 17.0f)
            curveTo(11.0f, 13.69f, 13.69f, 11.0f, 17.0f, 11.0f)
            close()
            }
            materialPath {
            moveTo(17.0f, 13.0f)
            curveToRelative(-2.21f, 0.0f, -4.0f, 1.79f, -4.0f, 4.0f)
            curveToRelative(0.0f, 2.21f, 1.79f, 4.0f, 4.0f, 4.0f)
            reflectiveCurveToRelative(4.0f, -1.79f, 4.0f, -4.0f)
            curveTo(21.0f, 14.79f, 19.21f, 13.0f, 17.0f, 13.0f)
            close()
            moveTo(17.0f, 14.38f)
            curveToRelative(0.62f, 0.0f, 1.12f, 0.51f, 1.12f, 1.12f)
            reflectiveCurveToRelative(-0.51f, 1.12f, -1.12f, 1.12f)
            reflectiveCurveToRelative(-1.12f, -0.51f, -1.12f, -1.12f)
            reflectiveCurveTo(16.38f, 14.38f, 17.0f, 14.38f)
            close()
            moveTo(17.0f, 19.75f)
            curveToRelative(-0.93f, 0.0f, -1.74f, -0.46f, -2.24f, -1.17f)
            curveToRelative(0.05f, -0.72f, 1.51f, -1.08f, 2.24f, -1.08f)
            reflectiveCurveToRelative(2.19f, 0.36f, 2.24f, 1.08f)
            curveTo(18.74f, 19.29f, 17.93f, 19.75f, 17.0f, 19.75f)
            close()
            }
            }
            return _adminPanelSettings!!
        }
    private var _adminPanelSettings: ImageVector? = null

    val AppShortcut: ImageVector
        get() {
            if (_appShortcut != null) return _appShortcut!!
            _appShortcut = materialIcon(name = "Rounded.AppShortcut") {
            materialPath {
            moveTo(17.0f, 18.0f)
            horizontalLineTo(7.0f)
            verticalLineTo(6.0f)
            horizontalLineToRelative(10.0f)
            verticalLineToRelative(1.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(3.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            horizontalLineTo(7.0f)
            curveTo(5.9f, 1.0f, 5.0f, 1.9f, 5.0f, 3.0f)
            verticalLineToRelative(18.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(10.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineTo(18.0f)
            close()
            }
            materialPath {
            moveTo(20.38f, 9.62f)
            lineToRelative(0.4f, 0.87f)
            curveToRelative(0.09f, 0.2f, 0.37f, 0.2f, 0.46f, 0.0f)
            lineToRelative(0.4f, -0.87f)
            lineToRelative(0.87f, -0.4f)
            curveToRelative(0.2f, -0.09f, 0.2f, -0.37f, 0.0f, -0.46f)
            lineToRelative(-0.87f, -0.4f)
            lineToRelative(-0.4f, -0.87f)
            curveToRelative(-0.09f, -0.2f, -0.37f, -0.2f, -0.46f, 0.0f)
            lineToRelative(-0.4f, 0.87f)
            lineToRelative(-0.87f, 0.4f)
            curveToRelative(-0.2f, 0.09f, -0.2f, 0.37f, 0.0f, 0.46f)
            lineTo(20.38f, 9.62f)
            close()
            }
            materialPath {
            moveTo(15.54f, 9.0f)
            lineToRelative(-0.79f, 1.75f)
            lineTo(13.0f, 11.54f)
            curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0.0f, 0.91f)
            lineToRelative(1.75f, 0.79f)
            lineTo(15.54f, 15.0f)
            curveToRelative(0.18f, 0.39f, 0.73f, 0.39f, 0.91f, 0.0f)
            lineToRelative(0.79f, -1.75f)
            lineTo(19.0f, 12.46f)
            curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0.0f, -0.91f)
            lineToRelative(-1.75f, -0.79f)
            lineTo(16.46f, 9.0f)
            curveTo(16.28f, 8.61f, 15.72f, 8.61f, 15.54f, 9.0f)
            close()
            }
            materialPath {
            moveTo(20.77f, 13.5f)
            lineToRelative(-0.4f, 0.87f)
            lineToRelative(-0.87f, 0.4f)
            curveToRelative(-0.2f, 0.09f, -0.2f, 0.37f, 0.0f, 0.46f)
            lineToRelative(0.87f, 0.4f)
            lineToRelative(0.4f, 0.87f)
            curveToRelative(0.09f, 0.2f, 0.37f, 0.2f, 0.46f, 0.0f)
            lineToRelative(0.4f, -0.87f)
            lineToRelative(0.87f, -0.4f)
            curveToRelative(0.2f, -0.09f, 0.2f, -0.37f, 0.0f, -0.46f)
            lineToRelative(-0.87f, -0.4f)
            lineToRelative(-0.4f, -0.87f)
            curveTo(21.14f, 13.31f, 20.86f, 13.31f, 20.77f, 13.5f)
            close()
            }
            }
            return _appShortcut!!
        }
    private var _appShortcut: ImageVector? = null

    val Apps: ImageVector
        get() {
            if (_apps != null) return _apps!!
            _apps = materialIcon(name = "Rounded.Apps") {
            materialPath {
            moveTo(4.0f, 8.0f)
            horizontalLineToRelative(4.0f)
            lineTo(8.0f, 4.0f)
            lineTo(4.0f, 4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(10.0f, 20.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(4.0f, 20.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            lineTo(4.0f, 16.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(4.0f, 14.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            lineTo(4.0f, 10.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(10.0f, 14.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(16.0f, 4.0f)
            verticalLineToRelative(4.0f)
            horizontalLineToRelative(4.0f)
            lineTo(20.0f, 4.0f)
            horizontalLineToRelative(-4.0f)
            close()
            moveTo(10.0f, 8.0f)
            horizontalLineToRelative(4.0f)
            lineTo(14.0f, 4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(16.0f, 14.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            moveTo(16.0f, 20.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(4.0f)
            close()
            }
            }
            return _apps!!
        }
    private var _apps: ImageVector? = null

    val AutoAwesome: ImageVector
        get() {
            if (_autoAwesome != null) return _autoAwesome!!
            _autoAwesome = materialIcon(name = "Rounded.AutoAwesome") {
            materialPath {
            moveTo(19.46f, 8.0f)
            lineToRelative(0.79f, -1.75f)
            lineTo(22.0f, 5.46f)
            curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0.0f, -0.91f)
            lineToRelative(-1.75f, -0.79f)
            lineTo(19.46f, 2.0f)
            curveToRelative(-0.18f, -0.39f, -0.73f, -0.39f, -0.91f, 0.0f)
            lineToRelative(-0.79f, 1.75f)
            lineTo(16.0f, 4.54f)
            curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0.0f, 0.91f)
            lineToRelative(1.75f, 0.79f)
            lineTo(18.54f, 8.0f)
            curveTo(18.72f, 8.39f, 19.28f, 8.39f, 19.46f, 8.0f)
            close()
            moveTo(11.5f, 9.5f)
            lineTo(9.91f, 6.0f)
            curveTo(9.56f, 5.22f, 8.44f, 5.22f, 8.09f, 6.0f)
            lineTo(6.5f, 9.5f)
            lineTo(3.0f, 11.09f)
            curveToRelative(-0.78f, 0.36f, -0.78f, 1.47f, 0.0f, 1.82f)
            lineToRelative(3.5f, 1.59f)
            lineTo(8.09f, 18.0f)
            curveToRelative(0.36f, 0.78f, 1.47f, 0.78f, 1.82f, 0.0f)
            lineToRelative(1.59f, -3.5f)
            lineToRelative(3.5f, -1.59f)
            curveToRelative(0.78f, -0.36f, 0.78f, -1.47f, 0.0f, -1.82f)
            lineTo(11.5f, 9.5f)
            close()
            moveTo(18.54f, 16.0f)
            lineToRelative(-0.79f, 1.75f)
            lineTo(16.0f, 18.54f)
            curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0.0f, 0.91f)
            lineToRelative(1.75f, 0.79f)
            lineTo(18.54f, 22.0f)
            curveToRelative(0.18f, 0.39f, 0.73f, 0.39f, 0.91f, 0.0f)
            lineToRelative(0.79f, -1.75f)
            lineTo(22.0f, 19.46f)
            curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0.0f, -0.91f)
            lineToRelative(-1.75f, -0.79f)
            lineTo(19.46f, 16.0f)
            curveTo(19.28f, 15.61f, 18.72f, 15.61f, 18.54f, 16.0f)
            close()
            }
            }
            return _autoAwesome!!
        }
    private var _autoAwesome: ImageVector? = null

    val Backup: ImageVector
        get() {
            if (_backup != null) return _backup!!
            _backup = materialIcon(name = "Rounded.Backup") {
            materialPath {
            moveTo(19.0f, 11.0f)
            curveToRelative(0.0f, -3.87f, -3.13f, -7.0f, -7.0f, -7.0f)
            curveTo(8.78f, 4.0f, 6.07f, 6.18f, 5.26f, 9.15f)
            curveTo(2.82f, 9.71f, 1.0f, 11.89f, 1.0f, 14.5f)
            curveTo(1.0f, 17.54f, 3.46f, 20.0f, 6.5f, 20.0f)
            curveToRelative(1.76f, 0.0f, 10.25f, 0.0f, 12.0f, 0.0f)
            lineToRelative(0.0f, 0.0f)
            curveToRelative(2.49f, -0.01f, 4.5f, -2.03f, 4.5f, -4.52f)
            curveTo(23.0f, 13.15f, 21.25f, 11.26f, 19.0f, 11.0f)
            close()
            moveTo(13.0f, 13.0f)
            verticalLineToRelative(2.0f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            horizontalLineToRelative(0.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineTo(9.21f)
            curveToRelative(-0.45f, 0.0f, -0.67f, -0.54f, -0.35f, -0.85f)
            lineToRelative(2.79f, -2.79f)
            curveToRelative(0.2f, -0.2f, 0.51f, -0.2f, 0.71f, 0.0f)
            lineToRelative(2.79f, 2.79f)
            curveToRelative(0.31f, 0.31f, 0.09f, 0.85f, -0.35f, 0.85f)
            horizontalLineTo(13.0f)
            close()
            }
            }
            return _backup!!
        }
    private var _backup: ImageVector? = null

    val BatteryChargingFull: ImageVector
        get() {
            if (_batteryChargingFull != null) return _batteryChargingFull!!
            _batteryChargingFull = materialIcon(name = "Rounded.BatteryChargingFull") {
            materialPath {
            moveTo(15.67f, 4.0f)
            lineTo(14.0f, 4.0f)
            lineTo(14.0f, 3.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-2.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(1.0f)
            lineTo(8.33f, 4.0f)
            curveTo(7.6f, 4.0f, 7.0f, 4.6f, 7.0f, 5.33f)
            verticalLineToRelative(15.33f)
            curveTo(7.0f, 21.4f, 7.6f, 22.0f, 8.34f, 22.0f)
            horizontalLineToRelative(7.32f)
            curveToRelative(0.74f, 0.0f, 1.34f, -0.6f, 1.34f, -1.33f)
            lineTo(17.0f, 5.33f)
            curveTo(17.0f, 4.6f, 16.4f, 4.0f, 15.67f, 4.0f)
            close()
            moveTo(14.61f, 13.24f)
            lineToRelative(-2.67f, 5.0f)
            curveToRelative(-0.24f, 0.45f, -0.94f, 0.28f, -0.94f, -0.24f)
            verticalLineToRelative(-3.5f)
            lineTo(9.83f, 14.5f)
            curveToRelative(-0.38f, 0.0f, -0.62f, -0.4f, -0.44f, -0.74f)
            lineToRelative(2.67f, -5.0f)
            curveToRelative(0.24f, -0.45f, 0.94f, -0.28f, 0.94f, 0.24f)
            verticalLineToRelative(3.5f)
            horizontalLineToRelative(1.17f)
            curveToRelative(0.37f, 0.0f, 0.62f, 0.4f, 0.44f, 0.74f)
            close()
            }
            }
            return _batteryChargingFull!!
        }
    private var _batteryChargingFull: ImageVector? = null

    val Block: ImageVector
        get() {
            if (_block != null) return _block!!
            _block = materialIcon(name = "Rounded.Block") {
            materialPath {
            moveTo(12.0f, 2.0f)
            curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
            reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
            reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
            close()
            moveTo(4.0f, 12.0f)
            curveToRelative(0.0f, -4.42f, 3.58f, -8.0f, 8.0f, -8.0f)
            curveToRelative(1.85f, 0.0f, 3.55f, 0.63f, 4.9f, 1.69f)
            lineTo(5.69f, 16.9f)
            curveTo(4.63f, 15.55f, 4.0f, 13.85f, 4.0f, 12.0f)
            close()
            moveTo(12.0f, 20.0f)
            curveToRelative(-1.85f, 0.0f, -3.55f, -0.63f, -4.9f, -1.69f)
            lineTo(18.31f, 7.1f)
            curveTo(19.37f, 8.45f, 20.0f, 10.15f, 20.0f, 12.0f)
            curveToRelative(0.0f, 4.42f, -3.58f, 8.0f, -8.0f, 8.0f)
            close()
            }
            }
            return _block!!
        }
    private var _block: ImageVector? = null

    val Bolt: ImageVector
        get() {
            if (_bolt != null) return _bolt!!
            _bolt = materialIcon(name = "Rounded.Bolt") {
            materialPath {
            moveTo(10.67f, 21.0f)
            lineTo(10.67f, 21.0f)
            curveToRelative(-0.35f, 0.0f, -0.62f, -0.31f, -0.57f, -0.66f)
            lineTo(11.0f, 14.0f)
            horizontalLineTo(7.5f)
            curveToRelative(-0.88f, 0.0f, -0.33f, -0.75f, -0.31f, -0.78f)
            curveToRelative(1.26f, -2.23f, 3.15f, -5.53f, 5.65f, -9.93f)
            curveToRelative(0.1f, -0.18f, 0.3f, -0.29f, 0.5f, -0.29f)
            horizontalLineToRelative(0.0f)
            curveToRelative(0.35f, 0.0f, 0.62f, 0.31f, 0.57f, 0.66f)
            lineTo(13.01f, 10.0f)
            horizontalLineToRelative(3.51f)
            curveToRelative(0.4f, 0.0f, 0.62f, 0.19f, 0.4f, 0.66f)
            curveToRelative(-3.29f, 5.74f, -5.2f, 9.09f, -5.75f, 10.05f)
            curveTo(11.07f, 20.89f, 10.88f, 21.0f, 10.67f, 21.0f)
            close()
            }
            }
            return _bolt!!
        }
    private var _bolt: ImageVector? = null

    val CallSplit: ImageVector
        get() {
            if (_callSplit != null) return _callSplit!!
            _callSplit = materialIcon(name = "Rounded.CallSplit") {
            materialPath {
            moveTo(14.85f, 4.85f)
            lineToRelative(1.44f, 1.44f)
            lineToRelative(-2.88f, 2.88f)
            lineToRelative(1.42f, 1.42f)
            lineToRelative(2.88f, -2.88f)
            lineToRelative(1.44f, 1.44f)
            curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.36f)
            verticalLineTo(4.5f)
            curveToRelative(0.0f, -0.28f, -0.22f, -0.5f, -0.5f, -0.5f)
            horizontalLineToRelative(-4.29f)
            curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.36f, 0.85f)
            close()
            moveTo(8.79f, 4.0f)
            horizontalLineTo(4.5f)
            curveToRelative(-0.28f, 0.0f, -0.5f, 0.22f, -0.5f, 0.5f)
            verticalLineToRelative(4.29f)
            curveToRelative(0.0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
            lineTo(6.29f, 7.7f)
            lineTo(11.0f, 12.4f)
            verticalLineTo(19.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-7.0f)
            curveToRelative(0.0f, -0.26f, -0.11f, -0.52f, -0.29f, -0.71f)
            lineToRelative(-5.0f, -5.01f)
            lineToRelative(1.44f, -1.44f)
            curveToRelative(0.31f, -0.3f, 0.09f, -0.84f, -0.36f, -0.84f)
            close()
            }
            }
            return _callSplit!!
        }
    private var _callSplit: ImageVector? = null

    val ChevronRight: ImageVector
        get() {
            if (_chevronRight != null) return _chevronRight!!
            _chevronRight = materialIcon(name = "Rounded.ChevronRight") {
            materialPath {
            moveTo(9.29f, 6.71f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineTo(13.17f, 12.0f)
            lineToRelative(-3.88f, 3.88f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(4.59f, -4.59f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            lineTo(10.7f, 6.7f)
            curveToRelative(-0.38f, -0.38f, -1.02f, -0.38f, -1.41f, 0.01f)
            close()
            }
            }
            return _chevronRight!!
        }
    private var _chevronRight: ImageVector? = null

    val CloudDownload: ImageVector
        get() {
            if (_cloudDownload != null) return _cloudDownload!!
            _cloudDownload = materialIcon(name = "Rounded.CloudDownload") {
            materialPath {
            moveTo(19.35f, 10.04f)
            curveTo(18.67f, 6.59f, 15.64f, 4.0f, 12.0f, 4.0f)
            curveTo(9.11f, 4.0f, 6.6f, 5.64f, 5.35f, 8.04f)
            curveTo(2.34f, 8.36f, 0.0f, 10.91f, 0.0f, 14.0f)
            curveToRelative(0.0f, 3.31f, 2.69f, 6.0f, 6.0f, 6.0f)
            horizontalLineToRelative(13.0f)
            curveToRelative(2.76f, 0.0f, 5.0f, -2.24f, 5.0f, -5.0f)
            curveToRelative(0.0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
            close()
            moveTo(17.0f, 13.0f)
            lineToRelative(-4.65f, 4.65f)
            curveToRelative(-0.2f, 0.2f, -0.51f, 0.2f, -0.71f, 0.0f)
            lineTo(7.0f, 13.0f)
            horizontalLineToRelative(3.0f)
            verticalLineTo(9.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(4.0f)
            horizontalLineToRelative(3.0f)
            close()
            }
            }
            return _cloudDownload!!
        }
    private var _cloudDownload: ImageVector? = null

    val CloudUpload: ImageVector
        get() {
            if (_cloudUpload != null) return _cloudUpload!!
            _cloudUpload = materialIcon(name = "Rounded.CloudUpload") {
            materialPath {
            moveTo(19.35f, 10.04f)
            curveTo(18.67f, 6.59f, 15.64f, 4.0f, 12.0f, 4.0f)
            curveTo(9.11f, 4.0f, 6.6f, 5.64f, 5.35f, 8.04f)
            curveTo(2.34f, 8.36f, 0.0f, 10.91f, 0.0f, 14.0f)
            curveToRelative(0.0f, 3.31f, 2.69f, 6.0f, 6.0f, 6.0f)
            horizontalLineToRelative(13.0f)
            curveToRelative(2.76f, 0.0f, 5.0f, -2.24f, 5.0f, -5.0f)
            curveToRelative(0.0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
            close()
            moveTo(14.0f, 13.0f)
            verticalLineToRelative(4.0f)
            horizontalLineToRelative(-4.0f)
            verticalLineToRelative(-4.0f)
            horizontalLineTo(7.0f)
            lineToRelative(4.65f, -4.65f)
            curveToRelative(0.2f, -0.2f, 0.51f, -0.2f, 0.71f, 0.0f)
            lineTo(17.0f, 13.0f)
            horizontalLineToRelative(-3.0f)
            close()
            }
            }
            return _cloudUpload!!
        }
    private var _cloudUpload: ImageVector? = null

    val Code: ImageVector
        get() {
            if (_code != null) return _code!!
            _code = materialIcon(name = "Rounded.Code") {
            materialPath {
            moveTo(8.7f, 15.9f)
            lineTo(4.8f, 12.0f)
            lineToRelative(3.9f, -3.9f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.01f, 0.0f, -1.4f)
            curveToRelative(-0.39f, -0.39f, -1.01f, -0.39f, -1.4f, 0.0f)
            lineToRelative(-4.59f, 4.59f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(4.59f, 4.6f)
            curveToRelative(0.39f, 0.39f, 1.01f, 0.39f, 1.4f, 0.0f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.01f, 0.0f, -1.4f)
            close()
            moveTo(15.3f, 15.9f)
            lineToRelative(3.9f, -3.9f)
            lineToRelative(-3.9f, -3.9f)
            curveToRelative(-0.39f, -0.39f, -0.39f, -1.01f, 0.0f, -1.4f)
            curveToRelative(0.39f, -0.39f, 1.01f, -0.39f, 1.4f, 0.0f)
            lineToRelative(4.59f, 4.59f)
            curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(-4.59f, 4.6f)
            curveToRelative(-0.39f, 0.39f, -1.01f, 0.39f, -1.4f, 0.0f)
            curveToRelative(-0.39f, -0.39f, -0.39f, -1.01f, 0.0f, -1.4f)
            close()
            }
            }
            return _code!!
        }
    private var _code: ImageVector? = null

    val ContentCopy: ImageVector
        get() {
            if (_contentCopy != null) return _contentCopy!!
            _contentCopy = materialIcon(name = "Rounded.ContentCopy") {
            materialPath {
            moveTo(15.0f, 20.0f)
            horizontalLineTo(5.0f)
            verticalLineTo(7.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(0.0f)
            curveTo(3.45f, 6.0f, 3.0f, 6.45f, 3.0f, 7.0f)
            verticalLineToRelative(13.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(10.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(0.0f)
            curveTo(16.0f, 20.45f, 15.55f, 20.0f, 15.0f, 20.0f)
            close()
            moveTo(20.0f, 16.0f)
            verticalLineTo(4.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            horizontalLineTo(9.0f)
            curveTo(7.9f, 2.0f, 7.0f, 2.9f, 7.0f, 4.0f)
            verticalLineToRelative(12.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(9.0f)
            curveTo(19.1f, 18.0f, 20.0f, 17.1f, 20.0f, 16.0f)
            close()
            moveTo(18.0f, 16.0f)
            horizontalLineTo(9.0f)
            verticalLineTo(4.0f)
            horizontalLineToRelative(9.0f)
            verticalLineTo(16.0f)
            close()
            }
            }
            return _contentCopy!!
        }
    private var _contentCopy: ImageVector? = null

    val ContentPaste: ImageVector
        get() {
            if (_contentPaste != null) return _contentPaste!!
            _contentPaste = materialIcon(name = "Rounded.ContentPaste") {
            materialPath {
            moveTo(19.0f, 2.0f)
            horizontalLineToRelative(-4.18f)
            curveTo(14.4f, 0.84f, 13.3f, 0.0f, 12.0f, 0.0f)
            reflectiveCurveTo(9.6f, 0.84f, 9.18f, 2.0f)
            lineTo(5.0f, 2.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(16.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(21.0f, 4.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            moveTo(12.0f, 2.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
            reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
            reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
            close()
            moveTo(18.0f, 20.0f)
            lineTo(6.0f, 20.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            lineTo(5.0f, 5.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(1.0f)
            verticalLineToRelative(1.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(6.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(17.0f, 4.0f)
            horizontalLineToRelative(1.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            close()
            }
            }
            return _contentPaste!!
        }
    private var _contentPaste: ImageVector? = null

    val DeleteOutline: ImageVector
        get() {
            if (_deleteOutline != null) return _deleteOutline!!
            _deleteOutline = materialIcon(name = "Rounded.DeleteOutline") {
            materialPath {
            moveTo(6.0f, 19.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(8.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(18.0f, 9.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            lineTo(8.0f, 7.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(10.0f)
            close()
            moveTo(9.0f, 9.0f)
            horizontalLineToRelative(6.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(8.0f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            lineTo(9.0f, 19.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineToRelative(-8.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            close()
            moveTo(15.5f, 4.0f)
            lineToRelative(-0.71f, -0.71f)
            curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
            lineTo(9.91f, 3.0f)
            curveToRelative(-0.26f, 0.0f, -0.52f, 0.11f, -0.7f, 0.29f)
            lineTo(8.5f, 4.0f)
            lineTo(6.0f, 4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(12.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-2.5f)
            close()
            }
            }
            return _deleteOutline!!
        }
    private var _deleteOutline: ImageVector? = null

    val DeleteSweep: ImageVector
        get() {
            if (_deleteSweep != null) return _deleteSweep!!
            _deleteSweep = materialIcon(name = "Rounded.DeleteSweep") {
            materialPath {
            moveTo(16.0f, 16.0f)
            horizontalLineToRelative(2.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
            horizontalLineToRelative(-2.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
            close()
            moveTo(16.0f, 8.0f)
            horizontalLineToRelative(5.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
            horizontalLineToRelative(-5.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
            close()
            moveTo(16.0f, 12.0f)
            horizontalLineToRelative(4.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            reflectiveCurveToRelative(-0.45f, 1.0f, -1.0f, 1.0f)
            horizontalLineToRelative(-4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
            close()
            moveTo(3.0f, 18.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(6.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(13.0f, 8.0f)
            lineTo(3.0f, 8.0f)
            verticalLineToRelative(10.0f)
            close()
            moveTo(13.0f, 5.0f)
            horizontalLineToRelative(-2.0f)
            lineToRelative(-0.71f, -0.71f)
            curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
            lineTo(6.41f, 4.0f)
            curveToRelative(-0.26f, 0.0f, -0.52f, 0.11f, -0.7f, 0.29f)
            lineTo(5.0f, 5.0f)
            lineTo(3.0f, 5.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(10.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            close()
            }
            }
            return _deleteSweep!!
        }
    private var _deleteSweep: ImageVector? = null

    val DoneAll: ImageVector
        get() {
            if (_doneAll != null) return _doneAll!!
            _doneAll = materialIcon(name = "Rounded.DoneAll") {
            materialPath {
            moveTo(17.3f, 6.3f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineToRelative(-5.64f, 5.64f)
            lineToRelative(1.41f, 1.41f)
            lineTo(17.3f, 7.7f)
            curveToRelative(0.38f, -0.38f, 0.38f, -1.02f, 0.0f, -1.4f)
            close()
            moveTo(21.54f, 6.29f)
            lineToRelative(-9.88f, 9.88f)
            lineToRelative(-3.48f, -3.47f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(4.18f, 4.18f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineTo(22.95f, 7.71f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            horizontalLineToRelative(-0.01f)
            curveToRelative(-0.38f, -0.4f, -1.01f, -0.4f, -1.4f, -0.01f)
            close()
            moveTo(1.12f, 14.12f)
            lineTo(5.3f, 18.3f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(0.7f, -0.7f)
            lineToRelative(-4.88f, -4.9f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0.0f, 1.42f)
            close()
            }
            }
            return _doneAll!!
        }
    private var _doneAll: ImageVector? = null

    val Download: ImageVector
        get() {
            if (_download != null) return _download!!
            _download = materialIcon(name = "Rounded.Download") {
            materialPath {
            moveTo(16.59f, 9.0f)
            horizontalLineTo(15.0f)
            verticalLineTo(4.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(5.0f)
            horizontalLineTo(7.41f)
            curveToRelative(-0.89f, 0.0f, -1.34f, 1.08f, -0.71f, 1.71f)
            lineToRelative(4.59f, 4.59f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(4.59f, -4.59f)
            curveToRelative(0.63f, -0.63f, 0.19f, -1.71f, -0.7f, -1.71f)
            close()
            moveTo(5.0f, 19.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(12.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(6.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            close()
            }
            }
            return _download!!
        }
    private var _download: ImageVector? = null

    val EditNote: ImageVector
        get() {
            if (_editNote != null) return _editNote!!
            _editNote = materialIcon(name = "Rounded.EditNote") {
            materialPath {
            moveTo(14.0f, 11.0f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            horizontalLineTo(4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            reflectiveCurveToRelative(0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(9.0f)
            curveTo(13.55f, 10.0f, 14.0f, 10.45f, 14.0f, 11.0f)
            close()
            moveTo(3.0f, 7.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(9.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(4.0f)
            curveTo(3.45f, 6.0f, 3.0f, 6.45f, 3.0f, 7.0f)
            close()
            moveTo(10.0f, 15.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(5.0f)
            curveTo(9.55f, 16.0f, 10.0f, 15.55f, 10.0f, 15.0f)
            close()
            moveTo(18.01f, 12.87f)
            lineToRelative(0.71f, -0.71f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineToRelative(0.71f, 0.71f)
            curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(-0.71f, 0.71f)
            lineTo(18.01f, 12.87f)
            close()
            moveTo(17.3f, 13.58f)
            lineToRelative(-5.16f, 5.16f)
            curveTo(12.05f, 18.83f, 12.0f, 18.95f, 12.0f, 19.09f)
            verticalLineToRelative(1.41f)
            curveToRelative(0.0f, 0.28f, 0.22f, 0.5f, 0.5f, 0.5f)
            horizontalLineToRelative(1.41f)
            curveToRelative(0.13f, 0.0f, 0.26f, -0.05f, 0.35f, -0.15f)
            lineToRelative(5.16f, -5.16f)
            lineTo(17.3f, 13.58f)
            close()
            }
            }
            return _editNote!!
        }
    private var _editNote: ImageVector? = null

    val FileDownload: ImageVector
        get() {
            if (_fileDownload != null) return _fileDownload!!
            _fileDownload = materialIcon(name = "Rounded.FileDownload") {
            materialPath {
            moveTo(16.59f, 9.0f)
            horizontalLineTo(15.0f)
            verticalLineTo(4.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-4.0f)
            curveTo(9.45f, 3.0f, 9.0f, 3.45f, 9.0f, 4.0f)
            verticalLineToRelative(5.0f)
            horizontalLineTo(7.41f)
            curveToRelative(-0.89f, 0.0f, -1.34f, 1.08f, -0.71f, 1.71f)
            lineToRelative(4.59f, 4.59f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(4.59f, -4.59f)
            curveTo(17.92f, 10.08f, 17.48f, 9.0f, 16.59f, 9.0f)
            close()
            moveTo(5.0f, 19.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(12.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(6.0f)
            curveTo(5.45f, 18.0f, 5.0f, 18.45f, 5.0f, 19.0f)
            close()
            }
            }
            return _fileDownload!!
        }
    private var _fileDownload: ImageVector? = null

    val FileUpload: ImageVector
        get() {
            if (_fileUpload != null) return _fileUpload!!
            _fileUpload = materialIcon(name = "Rounded.FileUpload") {
            materialPath {
            moveTo(7.4f, 10.0f)
            horizontalLineToRelative(1.59f)
            verticalLineToRelative(5.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(4.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-5.0f)
            horizontalLineToRelative(1.59f)
            curveToRelative(0.89f, 0.0f, 1.34f, -1.08f, 0.71f, -1.71f)
            lineTo(12.7f, 3.7f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineTo(6.7f, 8.29f)
            curveTo(6.07f, 8.92f, 6.51f, 10.0f, 7.4f, 10.0f)
            close()
            moveTo(5.0f, 19.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(12.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(6.0f)
            curveTo(5.45f, 18.0f, 5.0f, 18.45f, 5.0f, 19.0f)
            close()
            }
            }
            return _fileUpload!!
        }
    private var _fileUpload: ImageVector? = null

    val Feedback: ImageVector
        get() {
            if (_feedback != null) return _feedback!!
            _feedback = materialIcon(name = "Rounded.Feedback") {
                materialPath {
                    moveTo(20.0f, 2.0f)
                    horizontalLineTo(4.01f)
                    curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
                    verticalLineToRelative(18.0f)
                    lineTo(6.0f, 18.0f)
                    horizontalLineToRelative(14.0f)
                    curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
                    verticalLineTo(4.0f)
                    curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                    close()
                    moveTo(13.0f, 14.0f)
                    horizontalLineToRelative(-2.0f)
                    verticalLineToRelative(-2.0f)
                    horizontalLineToRelative(2.0f)
                    verticalLineToRelative(2.0f)
                    close()
                    moveTo(13.0f, 9.0f)
                    curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
                    reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
                    verticalLineTo(7.0f)
                    curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
                    reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
                    verticalLineToRelative(2.0f)
                    close()
                }
            }
            return _feedback!!
        }
    private var _feedback: ImageVector? = null

    val HelpOutline: ImageVector
        get() {
            if (_helpOutline != null) return _helpOutline!!
            _helpOutline = materialIcon(name = "Rounded.HelpOutline") {
            materialPath {
            moveTo(12.0f, 2.0f)
            curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
            reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
            reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
            close()
            moveTo(12.0f, 20.0f)
            curveToRelative(-4.41f, 0.0f, -8.0f, -3.59f, -8.0f, -8.0f)
            reflectiveCurveToRelative(3.59f, -8.0f, 8.0f, -8.0f)
            reflectiveCurveToRelative(8.0f, 3.59f, 8.0f, 8.0f)
            reflectiveCurveToRelative(-3.59f, 8.0f, -8.0f, 8.0f)
            close()
            moveTo(11.0f, 16.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            moveTo(12.61f, 6.04f)
            curveToRelative(-2.06f, -0.3f, -3.88f, 0.97f, -4.43f, 2.79f)
            curveToRelative(-0.18f, 0.58f, 0.26f, 1.17f, 0.87f, 1.17f)
            horizontalLineToRelative(0.2f)
            curveToRelative(0.41f, 0.0f, 0.74f, -0.29f, 0.88f, -0.67f)
            curveToRelative(0.32f, -0.89f, 1.27f, -1.5f, 2.3f, -1.28f)
            curveToRelative(0.95f, 0.2f, 1.65f, 1.13f, 1.57f, 2.1f)
            curveToRelative(-0.1f, 1.34f, -1.62f, 1.63f, -2.45f, 2.88f)
            curveToRelative(0.0f, 0.01f, -0.01f, 0.01f, -0.01f, 0.02f)
            curveToRelative(-0.01f, 0.02f, -0.02f, 0.03f, -0.03f, 0.05f)
            curveToRelative(-0.09f, 0.15f, -0.18f, 0.32f, -0.25f, 0.5f)
            curveToRelative(-0.01f, 0.03f, -0.03f, 0.05f, -0.04f, 0.08f)
            curveToRelative(-0.01f, 0.02f, -0.01f, 0.04f, -0.02f, 0.07f)
            curveToRelative(-0.12f, 0.34f, -0.2f, 0.75f, -0.2f, 1.25f)
            horizontalLineToRelative(2.0f)
            curveToRelative(0.0f, -0.42f, 0.11f, -0.77f, 0.28f, -1.07f)
            curveToRelative(0.02f, -0.03f, 0.03f, -0.06f, 0.05f, -0.09f)
            curveToRelative(0.08f, -0.14f, 0.18f, -0.27f, 0.28f, -0.39f)
            curveToRelative(0.01f, -0.01f, 0.02f, -0.03f, 0.03f, -0.04f)
            curveToRelative(0.1f, -0.12f, 0.21f, -0.23f, 0.33f, -0.34f)
            curveToRelative(0.96f, -0.91f, 2.26f, -1.65f, 1.99f, -3.56f)
            curveToRelative(-0.24f, -1.74f, -1.61f, -3.21f, -3.35f, -3.47f)
            close()
            }
            }
            return _helpOutline!!
        }
    private var _helpOutline: ImageVector? = null

    val History: ImageVector
        get() {
            if (_history != null) return _history!!
            _history = materialIcon(name = "Rounded.History") {
            materialPath {
            moveTo(13.26f, 3.0f)
            curveTo(8.17f, 2.86f, 4.0f, 6.95f, 4.0f, 12.0f)
            lineTo(2.21f, 12.0f)
            curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.35f, 0.85f)
            lineToRelative(2.79f, 2.8f)
            curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0.0f)
            lineToRelative(2.79f, -2.8f)
            curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
            lineTo(6.0f, 12.0f)
            curveToRelative(0.0f, -3.9f, 3.18f, -7.05f, 7.1f, -7.0f)
            curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
            curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7.0f, 7.1f)
            curveToRelative(-1.61f, 0.0f, -3.1f, -0.55f, -4.28f, -1.48f)
            curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
            curveToRelative(-0.42f, 0.42f, -0.39f, 1.13f, 0.08f, 1.49f)
            curveTo(9.0f, 20.29f, 10.91f, 21.0f, 13.0f, 21.0f)
            curveToRelative(5.05f, 0.0f, 9.14f, -4.17f, 9.0f, -9.26f)
            curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
            close()
            moveTo(12.75f, 8.0f)
            curveToRelative(-0.41f, 0.0f, -0.75f, 0.34f, -0.75f, 0.75f)
            verticalLineToRelative(3.68f)
            curveToRelative(0.0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
            lineToRelative(3.12f, 1.85f)
            curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
            curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
            lineToRelative(-2.88f, -1.71f)
            verticalLineToRelative(-3.4f)
            curveToRelative(0.0f, -0.4f, -0.34f, -0.74f, -0.75f, -0.74f)
            close()
            }
            }
            return _history!!
        }
    private var _history: ImageVector? = null

    val Image: ImageVector
        get() {
            if (_image != null) return _image!!
            _image = materialIcon(name = "Rounded.Image") {
            materialPath {
            moveTo(21.0f, 19.0f)
            verticalLineTo(5.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            horizontalLineTo(5.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            close()
            moveTo(8.9f, 13.98f)
            lineToRelative(2.1f, 2.53f)
            lineToRelative(3.1f, -3.99f)
            curveToRelative(0.2f, -0.26f, 0.6f, -0.26f, 0.8f, 0.01f)
            lineToRelative(3.51f, 4.68f)
            curveToRelative(0.25f, 0.33f, 0.01f, 0.8f, -0.4f, 0.8f)
            horizontalLineTo(6.02f)
            curveToRelative(-0.42f, 0.0f, -0.65f, -0.48f, -0.39f, -0.81f)
            lineTo(8.12f, 14.0f)
            curveToRelative(0.19f, -0.26f, 0.57f, -0.27f, 0.78f, -0.02f)
            close()
            }
            }
            return _image!!
        }
    private var _image: ImageVector? = null

    val Inventory2: ImageVector
        get() {
            if (_inventory2 != null) return _inventory2!!
            _inventory2 = materialIcon(name = "Rounded.Inventory2") {
            materialPath {
            moveTo(20.0f, 2.0f)
            horizontalLineTo(4.0f)
            curveTo(3.0f, 2.0f, 2.0f, 2.9f, 2.0f, 4.0f)
            verticalLineToRelative(3.01f)
            curveTo(2.0f, 7.73f, 2.43f, 8.35f, 3.0f, 8.7f)
            verticalLineTo(20.0f)
            curveToRelative(0.0f, 1.1f, 1.1f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(0.9f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineTo(8.7f)
            curveToRelative(0.57f, -0.35f, 1.0f, -0.97f, 1.0f, -1.69f)
            verticalLineTo(4.0f)
            curveTo(22.0f, 2.9f, 21.0f, 2.0f, 20.0f, 2.0f)
            close()
            moveTo(14.0f, 14.0f)
            horizontalLineToRelative(-4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(4.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(0.0f)
            curveTo(15.0f, 13.55f, 14.55f, 14.0f, 14.0f, 14.0f)
            close()
            moveTo(20.0f, 7.0f)
            horizontalLineTo(4.0f)
            verticalLineTo(4.0f)
            horizontalLineToRelative(16.0f)
            verticalLineTo(7.0f)
            close()
            }
            }
            return _inventory2!!
        }
    private var _inventory2: ImageVector? = null

    val Layers: ImageVector
        get() {
            if (_layers != null) return _layers!!
            _layers = materialIcon(name = "Rounded.Layers") {
            materialPath {
            moveTo(12.6f, 18.06f)
            curveToRelative(-0.36f, 0.28f, -0.87f, 0.28f, -1.23f, 0.0f)
            lineToRelative(-6.15f, -4.78f)
            curveToRelative(-0.36f, -0.28f, -0.86f, -0.28f, -1.22f, 0.0f)
            curveToRelative(-0.51f, 0.4f, -0.51f, 1.17f, 0.0f, 1.57f)
            lineToRelative(6.76f, 5.26f)
            curveToRelative(0.72f, 0.56f, 1.73f, 0.56f, 2.46f, 0.0f)
            lineToRelative(6.76f, -5.26f)
            curveToRelative(0.51f, -0.4f, 0.51f, -1.17f, 0.0f, -1.57f)
            lineToRelative(-0.01f, -0.01f)
            curveToRelative(-0.36f, -0.28f, -0.86f, -0.28f, -1.22f, 0.0f)
            lineToRelative(-6.15f, 4.79f)
            close()
            moveTo(13.23f, 15.04f)
            lineToRelative(6.76f, -5.26f)
            curveToRelative(0.51f, -0.4f, 0.51f, -1.18f, 0.0f, -1.58f)
            lineToRelative(-6.76f, -5.26f)
            curveToRelative(-0.72f, -0.56f, -1.73f, -0.56f, -2.46f, 0.0f)
            lineTo(4.01f, 8.21f)
            curveToRelative(-0.51f, 0.4f, -0.51f, 1.18f, 0.0f, 1.58f)
            lineToRelative(6.76f, 5.26f)
            curveToRelative(0.72f, 0.56f, 1.74f, 0.56f, 2.46f, -0.01f)
            close()
            }
            }
            return _layers!!
        }
    private var _layers: ImageVector? = null

    val MarkEmailRead: ImageVector
        get() {
            if (_markEmailRead != null) return _markEmailRead!!
            _markEmailRead = materialIcon(name = "Rounded.MarkEmailRead") {
            materialPath {
            moveTo(18.05f, 21.29f)
            curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0.0f)
            lineToRelative(-2.12f, -2.12f)
            curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
            horizontalLineToRelative(0.0f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineToRelative(1.41f, 1.41f)
            lineToRelative(3.54f, -3.54f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineToRelative(0.0f, 0.0f)
            curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
            lineTo(18.05f, 21.29f)
            close()
            moveTo(12.08f, 20.0f)
            horizontalLineTo(4.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, -0.9f, -2.0f, -2.0f)
            verticalLineTo(6.0f)
            curveToRelative(0.0f, -1.1f, 0.9f, -2.0f, 2.0f, -2.0f)
            horizontalLineToRelative(16.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, 0.9f, 2.0f, 2.0f)
            verticalLineToRelative(6.68f)
            curveTo(21.09f, 12.25f, 20.08f, 12.0f, 19.0f, 12.0f)
            curveToRelative(-3.87f, 0.0f, -7.0f, 3.13f, -7.0f, 7.0f)
            curveTo(12.0f, 19.34f, 12.03f, 19.67f, 12.08f, 20.0f)
            close()
            moveTo(11.47f, 12.67f)
            curveToRelative(0.32f, 0.2f, 0.74f, 0.2f, 1.06f, 0.0f)
            lineToRelative(7.07f, -4.42f)
            curveTo(19.85f, 8.09f, 20.0f, 7.82f, 20.0f, 7.53f)
            curveToRelative(0.0f, -0.67f, -0.73f, -1.07f, -1.3f, -0.72f)
            lineTo(12.0f, 11.0f)
            lineTo(5.3f, 6.81f)
            curveTo(4.73f, 6.46f, 4.0f, 6.86f, 4.0f, 7.53f)
            curveToRelative(0.0f, 0.29f, 0.15f, 0.56f, 0.4f, 0.72f)
            lineTo(11.47f, 12.67f)
            close()
            }
            }
            return _markEmailRead!!
        }
    private var _markEmailRead: ImageVector? = null

    val NotificationsActive: ImageVector
        get() {
            if (_notificationsActive != null) return _notificationsActive!!
            _notificationsActive = materialIcon(name = "Rounded.NotificationsActive") {
            materialPath {
            moveTo(18.0f, 16.0f)
            verticalLineToRelative(-5.0f)
            curveToRelative(0.0f, -3.07f, -1.64f, -5.64f, -4.5f, -6.32f)
            lineTo(13.5f, 4.0f)
            curveToRelative(0.0f, -0.83f, -0.68f, -1.5f, -1.51f, -1.5f)
            reflectiveCurveTo(10.5f, 3.17f, 10.5f, 4.0f)
            verticalLineToRelative(0.68f)
            curveTo(7.63f, 5.36f, 6.0f, 7.92f, 6.0f, 11.0f)
            verticalLineToRelative(5.0f)
            lineToRelative(-1.3f, 1.29f)
            curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
            horizontalLineToRelative(13.17f)
            curveToRelative(0.89f, 0.0f, 1.34f, -1.08f, 0.71f, -1.71f)
            lineTo(18.0f, 16.0f)
            close()
            moveTo(11.99f, 22.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            horizontalLineToRelative(-4.0f)
            curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
            close()
            moveTo(6.77f, 4.73f)
            curveToRelative(0.42f, -0.38f, 0.43f, -1.03f, 0.03f, -1.43f)
            curveToRelative(-0.38f, -0.38f, -1.0f, -0.39f, -1.39f, -0.02f)
            curveTo(3.7f, 4.84f, 2.52f, 6.96f, 2.14f, 9.34f)
            curveToRelative(-0.09f, 0.61f, 0.38f, 1.16f, 1.0f, 1.16f)
            curveToRelative(0.48f, 0.0f, 0.9f, -0.35f, 0.98f, -0.83f)
            curveToRelative(0.3f, -1.94f, 1.26f, -3.67f, 2.65f, -4.94f)
            close()
            moveTo(18.6f, 3.28f)
            curveToRelative(-0.4f, -0.37f, -1.02f, -0.36f, -1.4f, 0.02f)
            curveToRelative(-0.4f, 0.4f, -0.38f, 1.04f, 0.03f, 1.42f)
            curveToRelative(1.38f, 1.27f, 2.35f, 3.0f, 2.65f, 4.94f)
            curveToRelative(0.07f, 0.48f, 0.49f, 0.83f, 0.98f, 0.83f)
            curveToRelative(0.61f, 0.0f, 1.09f, -0.55f, 0.99f, -1.16f)
            curveToRelative(-0.38f, -2.37f, -1.55f, -4.48f, -3.25f, -6.05f)
            close()
            }
            }
            return _notificationsActive!!
        }
    private var _notificationsActive: ImageVector? = null

    val NotificationsOff: ImageVector
        get() {
            if (_notificationsOff != null) return _notificationsOff!!
            _notificationsOff = materialIcon(name = "Rounded.NotificationsOff") {
            materialPath {
            moveTo(12.0f, 22.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            horizontalLineToRelative(-4.0f)
            curveToRelative(0.0f, 1.1f, 0.89f, 2.0f, 2.0f, 2.0f)
            close()
            moveTo(18.0f, 11.0f)
            curveToRelative(0.0f, -3.07f, -1.64f, -5.64f, -4.5f, -6.32f)
            lineTo(13.5f, 4.0f)
            curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
            reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
            verticalLineToRelative(0.68f)
            curveToRelative(-0.24f, 0.06f, -0.47f, 0.15f, -0.69f, 0.23f)
            lineTo(18.0f, 13.1f)
            lineTo(18.0f, 11.0f)
            close()
            moveTo(5.41f, 3.35f)
            lineTo(4.0f, 4.76f)
            lineToRelative(2.81f, 2.81f)
            curveTo(6.29f, 8.57f, 6.0f, 9.73f, 6.0f, 11.0f)
            verticalLineToRelative(5.0f)
            lineToRelative(-1.29f, 1.29f)
            curveToRelative(-0.63f, 0.63f, -0.19f, 1.71f, 0.7f, 1.71f)
            horizontalLineToRelative(12.83f)
            lineToRelative(1.74f, 1.74f)
            lineToRelative(1.41f, -1.41f)
            lineTo(5.41f, 3.35f)
            close()
            }
            }
            return _notificationsOff!!
        }
    private var _notificationsOff: ImageVector? = null

    val Palette: ImageVector
        get() {
            if (_palette != null) return _palette!!
            _palette = materialIcon(name = "Rounded.Palette") {
            materialPath {
            moveTo(12.0f, 2.0f)
            curveTo(6.49f, 2.0f, 2.0f, 6.49f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.49f, 10.0f, 10.0f, 10.0f)
            curveToRelative(1.38f, 0.0f, 2.5f, -1.12f, 2.5f, -2.5f)
            curveToRelative(0.0f, -0.61f, -0.23f, -1.2f, -0.64f, -1.67f)
            curveToRelative(-0.08f, -0.1f, -0.13f, -0.21f, -0.13f, -0.33f)
            curveToRelative(0.0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
            horizontalLineTo(16.0f)
            curveToRelative(3.31f, 0.0f, 6.0f, -2.69f, 6.0f, -6.0f)
            curveTo(22.0f, 6.04f, 17.51f, 2.0f, 12.0f, 2.0f)
            close()
            moveTo(17.5f, 13.0f)
            curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
            curveToRelative(0.0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f)
            reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
            curveTo(19.0f, 12.33f, 18.33f, 13.0f, 17.5f, 13.0f)
            close()
            moveTo(14.5f, 9.0f)
            curveTo(13.67f, 9.0f, 13.0f, 8.33f, 13.0f, 7.5f)
            curveTo(13.0f, 6.67f, 13.67f, 6.0f, 14.5f, 6.0f)
            reflectiveCurveTo(16.0f, 6.67f, 16.0f, 7.5f)
            curveTo(16.0f, 8.33f, 15.33f, 9.0f, 14.5f, 9.0f)
            close()
            moveTo(5.0f, 11.5f)
            curveTo(5.0f, 10.67f, 5.67f, 10.0f, 6.5f, 10.0f)
            reflectiveCurveTo(8.0f, 10.67f, 8.0f, 11.5f)
            curveTo(8.0f, 12.33f, 7.33f, 13.0f, 6.5f, 13.0f)
            reflectiveCurveTo(5.0f, 12.33f, 5.0f, 11.5f)
            close()
            moveTo(11.0f, 7.5f)
            curveTo(11.0f, 8.33f, 10.33f, 9.0f, 9.5f, 9.0f)
            reflectiveCurveTo(8.0f, 8.33f, 8.0f, 7.5f)
            curveTo(8.0f, 6.67f, 8.67f, 6.0f, 9.5f, 6.0f)
            reflectiveCurveTo(11.0f, 6.67f, 11.0f, 7.5f)
            close()
            }
            }
            return _palette!!
        }
    private var _palette: ImageVector? = null

    val Public: ImageVector
        get() {
            if (_public != null) return _public!!
            _public = materialIcon(name = "Rounded.Public") {
            materialPath {
            moveTo(12.0f, 2.0f)
            curveTo(6.48f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
            reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
            reflectiveCurveTo(17.52f, 2.0f, 12.0f, 2.0f)
            close()
            moveTo(11.0f, 19.93f)
            curveToRelative(-3.95f, -0.49f, -7.0f, -3.85f, -7.0f, -7.93f)
            curveToRelative(0.0f, -0.62f, 0.08f, -1.21f, 0.21f, -1.79f)
            lineTo(9.0f, 15.0f)
            verticalLineToRelative(1.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            verticalLineToRelative(1.93f)
            close()
            moveTo(17.9f, 17.39f)
            curveToRelative(-0.26f, -0.81f, -1.0f, -1.39f, -1.9f, -1.39f)
            horizontalLineToRelative(-1.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            lineTo(8.0f, 12.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            lineTo(11.0f, 7.0f)
            horizontalLineToRelative(2.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-0.41f)
            curveToRelative(2.93f, 1.19f, 5.0f, 4.06f, 5.0f, 7.41f)
            curveToRelative(0.0f, 2.08f, -0.8f, 3.97f, -2.1f, 5.39f)
            close()
            }
            }
            return _public!!
        }
    private var _public: ImageVector? = null

    val QrCode2: ImageVector
        get() {
            if (_qrCode2 != null) return _qrCode2!!
            _qrCode2 = materialIcon(name = "Rounded.QrCode2") {
            materialPath {
            moveTo(15.0f, 21.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(21.0f)
            close()
            moveTo(13.0f, 14.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(14.0f)
            close()
            moveTo(21.0f, 12.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(4.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(12.0f)
            close()
            moveTo(19.0f, 10.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(10.0f)
            close()
            moveTo(7.0f, 12.0f)
            horizontalLineTo(5.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(12.0f)
            close()
            moveTo(5.0f, 10.0f)
            horizontalLineTo(3.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(10.0f)
            close()
            moveTo(12.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(3.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineTo(5.0f)
            close()
            moveTo(4.5f, 4.5f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(3.0f)
            verticalLineToRelative(-3.0f)
            horizontalLineTo(4.5f)
            close()
            moveTo(8.0f, 9.0f)
            horizontalLineTo(4.0f)
            curveTo(3.45f, 9.0f, 3.0f, 8.55f, 3.0f, 8.0f)
            verticalLineTo(4.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(4.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(4.0f)
            curveTo(9.0f, 8.55f, 8.55f, 9.0f, 8.0f, 9.0f)
            close()
            moveTo(4.5f, 16.5f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(3.0f)
            verticalLineToRelative(-3.0f)
            horizontalLineTo(4.5f)
            close()
            moveTo(8.0f, 21.0f)
            horizontalLineTo(4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineToRelative(-4.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(4.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(4.0f)
            curveTo(9.0f, 20.55f, 8.55f, 21.0f, 8.0f, 21.0f)
            close()
            moveTo(16.5f, 4.5f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(3.0f)
            verticalLineToRelative(-3.0f)
            horizontalLineTo(16.5f)
            close()
            moveTo(20.0f, 9.0f)
            horizontalLineToRelative(-4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineTo(4.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(4.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(4.0f)
            curveTo(21.0f, 8.55f, 20.55f, 9.0f, 20.0f, 9.0f)
            close()
            moveTo(19.0f, 19.0f)
            verticalLineToRelative(-3.0f)
            lineToRelative(-4.0f, 0.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(4.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineTo(19.0f)
            close()
            moveTo(17.0f, 12.0f)
            lineToRelative(-4.0f, 0.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(4.0f)
            verticalLineTo(12.0f)
            close()
            moveTo(13.0f, 10.0f)
            horizontalLineTo(7.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(10.0f)
            close()
            moveTo(14.0f, 9.0f)
            verticalLineTo(7.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineTo(5.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(4.0f)
            lineTo(14.0f, 9.0f)
            close()
            moveTo(6.75f, 5.25f)
            horizontalLineToRelative(-1.5f)
            verticalLineToRelative(1.5f)
            horizontalLineToRelative(1.5f)
            verticalLineTo(5.25f)
            close()
            moveTo(6.75f, 17.25f)
            horizontalLineToRelative(-1.5f)
            verticalLineToRelative(1.5f)
            horizontalLineToRelative(1.5f)
            verticalLineTo(17.25f)
            close()
            moveTo(18.75f, 5.25f)
            horizontalLineToRelative(-1.5f)
            verticalLineToRelative(1.5f)
            horizontalLineToRelative(1.5f)
            verticalLineTo(5.25f)
            close()
            }
            }
            return _qrCode2!!
        }
    private var _qrCode2: ImageVector? = null

    val QrCodeScanner: ImageVector
        get() {
            if (_qrCodeScanner != null) return _qrCodeScanner!!
            _qrCodeScanner = materialIcon(name = "Rounded.QrCodeScanner") {
            materialPath {
            moveTo(9.5f, 6.5f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(-3.0f)
            verticalLineToRelative(-3.0f)
            horizontalLineTo(9.5f)
            moveTo(11.0f, 5.0f)
            horizontalLineTo(5.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(6.0f)
            verticalLineTo(5.0f)
            lineTo(11.0f, 5.0f)
            close()
            moveTo(9.5f, 14.5f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(-3.0f)
            verticalLineToRelative(-3.0f)
            horizontalLineTo(9.5f)
            moveTo(11.0f, 13.0f)
            horizontalLineTo(5.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(6.0f)
            verticalLineTo(13.0f)
            lineTo(11.0f, 13.0f)
            close()
            moveTo(17.5f, 6.5f)
            verticalLineToRelative(3.0f)
            horizontalLineToRelative(-3.0f)
            verticalLineToRelative(-3.0f)
            horizontalLineTo(17.5f)
            moveTo(19.0f, 5.0f)
            horizontalLineToRelative(-6.0f)
            verticalLineToRelative(6.0f)
            horizontalLineToRelative(6.0f)
            verticalLineTo(5.0f)
            lineTo(19.0f, 5.0f)
            close()
            moveTo(13.0f, 13.0f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1.5f)
            horizontalLineTo(13.0f)
            verticalLineTo(13.0f)
            close()
            moveTo(14.5f, 14.5f)
            horizontalLineTo(16.0f)
            verticalLineTo(16.0f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(14.5f)
            close()
            moveTo(16.0f, 13.0f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1.5f)
            horizontalLineTo(16.0f)
            verticalLineTo(13.0f)
            close()
            moveTo(13.0f, 16.0f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1.5f)
            horizontalLineTo(13.0f)
            verticalLineTo(16.0f)
            close()
            moveTo(14.5f, 17.5f)
            horizontalLineTo(16.0f)
            verticalLineTo(19.0f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(17.5f)
            close()
            moveTo(16.0f, 16.0f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(1.5f)
            horizontalLineTo(16.0f)
            verticalLineTo(16.0f)
            close()
            moveTo(17.5f, 14.5f)
            horizontalLineTo(19.0f)
            verticalLineTo(16.0f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(14.5f)
            close()
            moveTo(17.5f, 17.5f)
            horizontalLineTo(19.0f)
            verticalLineTo(19.0f)
            horizontalLineToRelative(-1.5f)
            verticalLineTo(17.5f)
            close()
            moveTo(21.0f, 7.0f)
            lineTo(21.0f, 7.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineTo(4.0f)
            horizontalLineToRelative(-2.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            curveTo(22.0f, 6.55f, 21.55f, 7.0f, 21.0f, 7.0f)
            close()
            moveTo(22.0f, 21.0f)
            verticalLineToRelative(-3.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(0.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(3.0f)
            curveTo(21.55f, 22.0f, 22.0f, 21.55f, 22.0f, 21.0f)
            close()
            moveTo(3.0f, 22.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(4.0f)
            verticalLineToRelative(-2.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(0.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(3.0f)
            curveTo(2.0f, 21.55f, 2.45f, 22.0f, 3.0f, 22.0f)
            close()
            moveTo(2.0f, 3.0f)
            verticalLineToRelative(3.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(0.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineTo(4.0f)
            horizontalLineToRelative(2.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(3.0f)
            curveTo(2.45f, 2.0f, 2.0f, 2.45f, 2.0f, 3.0f)
            close()
            }
            }
            return _qrCodeScanner!!
        }
    private var _qrCodeScanner: ImageVector? = null

    val RestartAlt: ImageVector
        get() {
            if (_restartAlt != null) return _restartAlt!!
            _restartAlt = materialIcon(name = "Rounded.RestartAlt") {
            materialPath {
            moveTo(12.0f, 5.0f)
            verticalLineTo(3.21f)
            curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
            lineTo(8.35f, 5.65f)
            curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0.0f, 0.71f)
            lineToRelative(2.79f, 2.79f)
            curveTo(11.46f, 9.46f, 12.0f, 9.24f, 12.0f, 8.79f)
            verticalLineTo(7.0f)
            curveToRelative(3.31f, 0.0f, 6.0f, 2.69f, 6.0f, 6.0f)
            curveToRelative(0.0f, 2.72f, -1.83f, 5.02f, -4.31f, 5.75f)
            curveTo(13.27f, 18.87f, 13.0f, 19.27f, 13.0f, 19.7f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, 0.65f, 0.62f, 1.16f, 1.25f, 0.97f)
            curveTo(17.57f, 19.7f, 20.0f, 16.64f, 20.0f, 13.0f)
            curveTo(20.0f, 8.58f, 16.42f, 5.0f, 12.0f, 5.0f)
            close()
            }
            materialPath {
            moveTo(6.0f, 13.0f)
            curveToRelative(0.0f, -1.34f, 0.44f, -2.58f, 1.19f, -3.59f)
            curveToRelative(0.3f, -0.4f, 0.26f, -0.95f, -0.09f, -1.31f)
            lineToRelative(0.0f, 0.0f)
            curveTo(6.68f, 7.68f, 5.96f, 7.72f, 5.6f, 8.2f)
            curveTo(4.6f, 9.54f, 4.0f, 11.2f, 4.0f, 13.0f)
            curveToRelative(0.0f, 3.64f, 2.43f, 6.7f, 5.75f, 7.67f)
            curveTo(10.38f, 20.86f, 11.0f, 20.35f, 11.0f, 19.7f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, -0.43f, -0.27f, -0.83f, -0.69f, -0.95f)
            curveTo(7.83f, 18.02f, 6.0f, 15.72f, 6.0f, 13.0f)
            close()
            }
            }
            return _restartAlt!!
        }
    private var _restartAlt: ImageVector? = null

    val Rule: ImageVector
        get() {
            if (_rule != null) return _rule!!
            _rule = materialIcon(name = "Rounded.Rule") {
            materialPath {
            moveTo(15.83f, 10.29f)
            lineToRelative(-2.12f, -2.12f)
            curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
            lineToRelative(0.0f, 0.0f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineToRelative(1.41f, 1.41f)
            lineToRelative(3.54f, -3.54f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineToRelative(0.0f, 0.0f)
            curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(-4.24f, 4.24f)
            curveTo(16.85f, 10.68f, 16.22f, 10.68f, 15.83f, 10.29f)
            close()
            moveTo(10.0f, 7.0f)
            horizontalLineTo(3.0f)
            curveTo(2.45f, 7.0f, 2.0f, 7.45f, 2.0f, 8.0f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(7.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(0.0f)
            curveTo(11.0f, 7.45f, 10.55f, 7.0f, 10.0f, 7.0f)
            close()
            moveTo(20.29f, 12.71f)
            lineTo(20.29f, 12.71f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineTo(17.0f, 14.59f)
            lineToRelative(-1.88f, -1.88f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineToRelative(0.0f, 0.0f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineTo(15.59f, 16.0f)
            lineToRelative(-1.88f, 1.88f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(0.0f, 0.0f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineTo(17.0f, 17.41f)
            lineToRelative(1.88f, 1.88f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(0.0f, 0.0f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            lineTo(18.41f, 16.0f)
            lineToRelative(1.88f, -1.88f)
            curveTo(20.68f, 13.73f, 20.68f, 13.1f, 20.29f, 12.71f)
            close()
            moveTo(10.0f, 15.0f)
            horizontalLineTo(3.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(0.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(7.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(0.0f)
            curveTo(11.0f, 15.45f, 10.55f, 15.0f, 10.0f, 15.0f)
            close()
            }
            }
            return _rule!!
        }
    private var _rule: ImageVector? = null

    val SaveAlt: ImageVector
        get() {
            if (_saveAlt != null) return _saveAlt!!
            _saveAlt = materialIcon(name = "Rounded.SaveAlt") {
            materialPath {
            moveTo(19.0f, 13.0f)
            verticalLineToRelative(5.0f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            lineTo(6.0f, 19.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineToRelative(-5.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(6.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-6.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            close()
            moveTo(13.0f, 12.67f)
            lineToRelative(1.88f, -1.88f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(-3.59f, 3.59f)
            curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0.0f)
            lineTo(7.7f, 12.2f)
            curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineTo(11.0f, 12.67f)
            lineTo(11.0f, 4.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(8.67f)
            close()
            }
            }
            return _saveAlt!!
        }
    private var _saveAlt: ImageVector? = null

    val Schedule: ImageVector
        get() {
            if (_schedule != null) return _schedule!!
            _schedule = materialIcon(name = "Rounded.Schedule") {
            materialPath {
            moveTo(11.99f, 2.0f)
            curveTo(6.47f, 2.0f, 2.0f, 6.48f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
            curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
            reflectiveCurveTo(17.52f, 2.0f, 11.99f, 2.0f)
            close()
            moveTo(12.0f, 20.0f)
            curveToRelative(-4.42f, 0.0f, -8.0f, -3.58f, -8.0f, -8.0f)
            reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
            reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
            reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
            close()
            moveTo(11.78f, 7.0f)
            horizontalLineToRelative(-0.06f)
            curveToRelative(-0.4f, 0.0f, -0.72f, 0.32f, -0.72f, 0.72f)
            verticalLineToRelative(4.72f)
            curveToRelative(0.0f, 0.35f, 0.18f, 0.68f, 0.49f, 0.86f)
            lineToRelative(4.15f, 2.49f)
            curveToRelative(0.34f, 0.2f, 0.78f, 0.1f, 0.98f, -0.24f)
            curveToRelative(0.21f, -0.34f, 0.1f, -0.79f, -0.25f, -0.99f)
            lineToRelative(-3.87f, -2.3f)
            lineTo(12.5f, 7.72f)
            curveToRelative(0.0f, -0.4f, -0.32f, -0.72f, -0.72f, -0.72f)
            close()
            }
            }
            return _schedule!!
        }
    private var _schedule: ImageVector? = null

    val Security: ImageVector
        get() {
            if (_security != null) return _security!!
            _security = materialIcon(name = "Rounded.Security") {
            materialPath {
            moveTo(11.19f, 1.36f)
            lineToRelative(-7.0f, 3.11f)
            curveTo(3.47f, 4.79f, 3.0f, 5.51f, 3.0f, 6.3f)
            verticalLineTo(11.0f)
            curveToRelative(0.0f, 5.55f, 3.84f, 10.74f, 9.0f, 12.0f)
            curveToRelative(5.16f, -1.26f, 9.0f, -6.45f, 9.0f, -12.0f)
            verticalLineTo(6.3f)
            curveToRelative(0.0f, -0.79f, -0.47f, -1.51f, -1.19f, -1.83f)
            lineToRelative(-7.0f, -3.11f)
            curveToRelative(-0.51f, -0.23f, -1.11f, -0.23f, -1.62f, 0.0f)
            close()
            moveTo(12.0f, 11.99f)
            horizontalLineToRelative(7.0f)
            curveToRelative(-0.53f, 4.12f, -3.28f, 7.79f, -7.0f, 8.94f)
            verticalLineTo(12.0f)
            horizontalLineTo(5.0f)
            verticalLineTo(6.3f)
            lineToRelative(7.0f, -3.11f)
            verticalLineToRelative(8.8f)
            close()
            }
            }
            return _security!!
        }
    private var _security: ImageVector? = null

    val Shuffle: ImageVector
        get() {
            if (_shuffle != null) return _shuffle!!
            _shuffle = materialIcon(name = "Rounded.Shuffle") {
            materialPath {
            moveTo(10.59f, 9.17f)
            lineTo(6.12f, 4.7f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(4.46f, 4.46f)
            lineToRelative(1.42f, -1.4f)
            close()
            moveTo(15.35f, 4.85f)
            lineToRelative(1.19f, 1.19f)
            lineTo(4.7f, 17.88f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineTo(17.96f, 7.46f)
            lineToRelative(1.19f, 1.19f)
            curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.36f)
            lineTo(20.0f, 4.5f)
            curveToRelative(0.0f, -0.28f, -0.22f, -0.5f, -0.5f, -0.5f)
            horizontalLineToRelative(-3.79f)
            curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.36f, 0.85f)
            close()
            moveTo(14.83f, 13.41f)
            lineToRelative(-1.41f, 1.41f)
            lineToRelative(3.13f, 3.13f)
            lineToRelative(-1.2f, 1.2f)
            curveToRelative(-0.31f, 0.31f, -0.09f, 0.85f, 0.36f, 0.85f)
            horizontalLineToRelative(3.79f)
            curveToRelative(0.28f, 0.0f, 0.5f, -0.22f, 0.5f, -0.5f)
            verticalLineToRelative(-3.79f)
            curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
            lineToRelative(-1.19f, 1.19f)
            lineToRelative(-3.13f, -3.14f)
            close()
            }
            }
            return _shuffle!!
        }
    private var _shuffle: ImageVector? = null

    val Smartphone: ImageVector
        get() {
            if (_smartphone != null) return _smartphone!!
            _smartphone = materialIcon(name = "Rounded.Smartphone") {
            materialPath {
            moveTo(17.0f, 1.01f)
            lineTo(7.0f, 1.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(18.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(10.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineTo(3.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -1.99f, -2.0f, -1.99f)
            close()
            moveTo(17.0f, 19.0f)
            horizontalLineTo(7.0f)
            verticalLineTo(5.0f)
            horizontalLineToRelative(10.0f)
            verticalLineToRelative(14.0f)
            close()
            }
            }
            return _smartphone!!
        }
    private var _smartphone: ImageVector? = null

    val Sms: ImageVector
        get() {
            if (_sms != null) return _sms!!
            _sms = materialIcon(name = "Rounded.Sms") {
            materialPath {
            moveTo(20.0f, 2.0f)
            lineTo(4.0f, 2.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(18.0f)
            lineToRelative(4.0f, -4.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            lineTo(22.0f, 4.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            moveTo(9.0f, 11.0f)
            lineTo(7.0f, 11.0f)
            lineTo(7.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(13.0f, 11.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(11.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(17.0f, 11.0f)
            horizontalLineToRelative(-2.0f)
            lineTo(15.0f, 9.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            }
            }
            return _sms!!
        }
    private var _sms: ImageVector? = null

    val Storage: ImageVector
        get() {
            if (_storage != null) return _storage!!
            _storage = materialIcon(name = "Rounded.Storage") {
            materialPath {
            moveTo(4.0f, 20.0f)
            horizontalLineToRelative(16.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
            lineTo(4.0f, 16.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            reflectiveCurveToRelative(0.9f, 2.0f, 2.0f, 2.0f)
            close()
            moveTo(4.0f, 17.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(4.0f, 19.0f)
            verticalLineToRelative(-2.0f)
            close()
            moveTo(2.0f, 6.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(16.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
            lineTo(4.0f, 4.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            close()
            moveTo(6.0f, 7.0f)
            lineTo(4.0f, 7.0f)
            lineTo(4.0f, 5.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            close()
            moveTo(4.0f, 14.0f)
            horizontalLineToRelative(16.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
            lineTo(4.0f, 10.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            reflectiveCurveToRelative(0.9f, 2.0f, 2.0f, 2.0f)
            close()
            moveTo(4.0f, 11.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            lineTo(4.0f, 13.0f)
            verticalLineToRelative(-2.0f)
            close()
            }
            }
            return _storage!!
        }
    private var _storage: ImageVector? = null

    val Storefront: ImageVector
        get() {
            if (_storefront != null) return _storefront!!
            _storefront = materialIcon(name = "Rounded.Storefront") {
            materialPath {
            moveTo(21.9f, 7.89f)
            lineToRelative(-1.05f, -3.37f)
            curveToRelative(-0.22f, -0.9f, -1.0f, -1.52f, -1.91f, -1.52f)
            horizontalLineTo(5.05f)
            curveToRelative(-0.9f, 0.0f, -1.69f, 0.63f, -1.9f, 1.52f)
            lineTo(2.1f, 7.89f)
            curveTo(1.64f, 9.86f, 2.95f, 11.0f, 3.0f, 11.06f)
            verticalLineTo(19.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-7.94f)
            curveTo(22.12f, 9.94f, 22.09f, 8.65f, 21.9f, 7.89f)
            close()
            moveTo(13.0f, 5.0f)
            horizontalLineToRelative(1.96f)
            lineToRelative(0.54f, 3.52f)
            curveTo(15.59f, 9.23f, 15.11f, 10.0f, 14.22f, 10.0f)
            curveTo(13.55f, 10.0f, 13.0f, 9.41f, 13.0f, 8.69f)
            verticalLineTo(5.0f)
            close()
            moveTo(6.44f, 8.86f)
            curveTo(6.36f, 9.51f, 5.84f, 10.0f, 5.23f, 10.0f)
            curveTo(4.3f, 10.0f, 3.88f, 9.03f, 4.04f, 8.36f)
            lineTo(5.05f, 5.0f)
            horizontalLineToRelative(1.97f)
            lineTo(6.44f, 8.86f)
            close()
            moveTo(11.0f, 8.69f)
            curveTo(11.0f, 9.41f, 10.45f, 10.0f, 9.71f, 10.0f)
            curveToRelative(-0.75f, 0.0f, -1.3f, -0.7f, -1.22f, -1.48f)
            lineTo(9.04f, 5.0f)
            horizontalLineTo(11.0f)
            verticalLineTo(8.69f)
            close()
            moveTo(18.77f, 10.0f)
            curveToRelative(-0.61f, 0.0f, -1.14f, -0.49f, -1.21f, -1.14f)
            lineTo(16.98f, 5.0f)
            lineToRelative(1.93f, -0.01f)
            lineToRelative(1.05f, 3.37f)
            curveTo(20.12f, 9.03f, 19.71f, 10.0f, 18.77f, 10.0f)
            close()
            }
            }
            return _storefront!!
        }
    private var _storefront: ImageVector? = null

    val SwapHoriz: ImageVector
        get() {
            if (_swapHoriz != null) return _swapHoriz!!
            _swapHoriz = materialIcon(name = "Rounded.SwapHoriz") {
            materialPath {
            moveTo(6.14f, 11.86f)
            lineToRelative(-2.78f, 2.79f)
            curveToRelative(-0.19f, 0.2f, -0.19f, 0.51f, 0.0f, 0.71f)
            lineToRelative(2.78f, 2.79f)
            curveToRelative(0.31f, 0.32f, 0.85f, 0.09f, 0.85f, -0.35f)
            lineTo(6.99f, 16.0f)
            lineTo(13.0f, 16.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            lineTo(6.99f, 14.0f)
            verticalLineToRelative(-1.79f)
            curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
            close()
            moveTo(20.65f, 8.65f)
            lineToRelative(-2.78f, -2.79f)
            curveToRelative(-0.31f, -0.32f, -0.85f, -0.09f, -0.85f, 0.35f)
            lineTo(17.02f, 8.0f)
            lineTo(11.0f, 8.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(6.01f)
            verticalLineToRelative(1.79f)
            curveToRelative(0.0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
            lineToRelative(2.78f, -2.79f)
            curveToRelative(0.2f, -0.19f, 0.2f, -0.51f, 0.01f, -0.7f)
            close()
            }
            }
            return _swapHoriz!!
        }
    private var _swapHoriz: ImageVector? = null

    val Sync: ImageVector
        get() {
            if (_sync != null) return _sync!!
            _sync = materialIcon(name = "Rounded.Sync") {
            materialPath {
            moveTo(12.0f, 4.0f)
            lineTo(12.0f, 2.21f)
            curveToRelative(0.0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
            lineToRelative(-2.8f, 2.79f)
            curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0.0f, 0.71f)
            lineToRelative(2.79f, 2.79f)
            curveToRelative(0.32f, 0.31f, 0.86f, 0.09f, 0.86f, -0.36f)
            lineTo(12.0f, 6.0f)
            curveToRelative(3.31f, 0.0f, 6.0f, 2.69f, 6.0f, 6.0f)
            curveToRelative(0.0f, 0.79f, -0.15f, 1.56f, -0.44f, 2.25f)
            curveToRelative(-0.15f, 0.36f, -0.04f, 0.77f, 0.23f, 1.04f)
            curveToRelative(0.51f, 0.51f, 1.37f, 0.33f, 1.64f, -0.34f)
            curveToRelative(0.37f, -0.91f, 0.57f, -1.91f, 0.57f, -2.95f)
            curveToRelative(0.0f, -4.42f, -3.58f, -8.0f, -8.0f, -8.0f)
            close()
            moveTo(12.0f, 18.0f)
            curveToRelative(-3.31f, 0.0f, -6.0f, -2.69f, -6.0f, -6.0f)
            curveToRelative(0.0f, -0.79f, 0.15f, -1.56f, 0.44f, -2.25f)
            curveToRelative(0.15f, -0.36f, 0.04f, -0.77f, -0.23f, -1.04f)
            curveToRelative(-0.51f, -0.51f, -1.37f, -0.33f, -1.64f, 0.34f)
            curveTo(4.2f, 9.96f, 4.0f, 10.96f, 4.0f, 12.0f)
            curveToRelative(0.0f, 4.42f, 3.58f, 8.0f, 8.0f, 8.0f)
            verticalLineToRelative(1.79f)
            curveToRelative(0.0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
            lineToRelative(2.79f, -2.79f)
            curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0.0f, -0.71f)
            lineToRelative(-2.79f, -2.79f)
            curveToRelative(-0.31f, -0.31f, -0.85f, -0.09f, -0.85f, 0.36f)
            lineTo(12.0f, 18.0f)
            close()
            }
            }
            return _sync!!
        }
    private var _sync: ImageVector? = null

    val SystemUpdateAlt: ImageVector
        get() {
            if (_systemUpdateAlt != null) return _systemUpdateAlt!!
            _systemUpdateAlt = materialIcon(name = "Rounded.SystemUpdateAlt") {
            materialPath {
            moveTo(12.35f, 15.65f)
            lineToRelative(2.79f, -2.79f)
            curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.35f, -0.85f)
            horizontalLineTo(13.0f)
            verticalLineTo(4.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(8.0f)
            horizontalLineTo(9.21f)
            curveToRelative(-0.45f, 0.0f, -0.67f, 0.54f, -0.35f, 0.85f)
            lineToRelative(2.79f, 2.79f)
            curveToRelative(0.19f, 0.2f, 0.51f, 0.2f, 0.7f, 0.01f)
            close()
            moveTo(21.0f, 3.0f)
            horizontalLineToRelative(-5.01f)
            curveToRelative(-0.54f, 0.0f, -0.99f, 0.45f, -0.99f, 0.99f)
            curveToRelative(0.0f, 0.55f, 0.45f, 0.99f, 0.99f, 0.99f)
            horizontalLineTo(20.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineToRelative(12.03f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            horizontalLineTo(4.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineTo(5.99f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(4.01f)
            curveToRelative(0.54f, 0.0f, 0.99f, -0.45f, 0.99f, -0.99f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -0.99f, -1.0f)
            horizontalLineTo(3.0f)
            curveToRelative(-1.1f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(18.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineTo(5.0f)
            curveToRelative(0.0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
            close()
            }
            }
            return _systemUpdateAlt!!
        }
    private var _systemUpdateAlt: ImageVector? = null

    val Timer: ImageVector
        get() {
            if (_timer != null) return _timer!!
            _timer = materialIcon(name = "Rounded.Timer") {
            materialPath {
            moveTo(10.0f, 3.0f)
            horizontalLineToRelative(4.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-4.0f)
            curveTo(9.45f, 1.0f, 9.0f, 1.45f, 9.0f, 2.0f)
            curveTo(9.0f, 2.55f, 9.45f, 3.0f, 10.0f, 3.0f)
            close()
            }
            materialPath {
            moveTo(19.03f, 7.39f)
            lineToRelative(0.75f, -0.75f)
            curveToRelative(0.38f, -0.38f, 0.39f, -1.01f, 0.0f, -1.4f)
            curveToRelative(0.0f, 0.0f, -0.01f, -0.01f, -0.01f, -0.01f)
            curveToRelative(-0.39f, -0.39f, -1.01f, -0.38f, -1.4f, 0.0f)
            lineToRelative(-0.75f, 0.75f)
            curveTo(16.07f, 4.74f, 14.12f, 4.0f, 12.0f, 4.0f)
            curveToRelative(-4.8f, 0.0f, -8.88f, 3.96f, -9.0f, 8.76f)
            curveTo(2.87f, 17.84f, 6.94f, 22.0f, 12.0f, 22.0f)
            curveToRelative(4.98f, 0.0f, 9.0f, -4.03f, 9.0f, -9.0f)
            curveTo(21.0f, 10.88f, 20.26f, 8.93f, 19.03f, 7.39f)
            close()
            moveTo(13.0f, 13.0f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineTo(9.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            reflectiveCurveToRelative(1.0f, 0.45f, 1.0f, 1.0f)
            verticalLineTo(13.0f)
            close()
            }
            }
            return _timer!!
        }
    private var _timer: ImageVector? = null

    val TouchApp: ImageVector
        get() {
            if (_touchApp != null) return _touchApp!!
            _touchApp = materialIcon(name = "Rounded.TouchApp") {
            materialPath {
            moveTo(8.79f, 9.24f)
            verticalLineTo(5.5f)
            curveToRelative(0.0f, -1.38f, 1.12f, -2.5f, 2.5f, -2.5f)
            reflectiveCurveToRelative(2.5f, 1.12f, 2.5f, 2.5f)
            verticalLineToRelative(3.74f)
            curveToRelative(1.21f, -0.81f, 2.0f, -2.18f, 2.0f, -3.74f)
            curveToRelative(0.0f, -2.49f, -2.01f, -4.5f, -4.5f, -4.5f)
            reflectiveCurveToRelative(-4.5f, 2.01f, -4.5f, 4.5f)
            curveTo(6.79f, 7.06f, 7.58f, 8.43f, 8.79f, 9.24f)
            close()
            moveTo(14.29f, 11.71f)
            curveToRelative(-0.28f, -0.14f, -0.58f, -0.21f, -0.89f, -0.21f)
            horizontalLineToRelative(-0.61f)
            verticalLineToRelative(-6.0f)
            curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
            reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
            verticalLineToRelative(10.74f)
            lineToRelative(-3.44f, -0.72f)
            curveToRelative(-0.37f, -0.08f, -0.76f, 0.04f, -1.03f, 0.31f)
            curveToRelative(-0.43f, 0.44f, -0.43f, 1.14f, 0.0f, 1.58f)
            lineToRelative(4.01f, 4.01f)
            curveTo(9.71f, 21.79f, 10.22f, 22.0f, 10.75f, 22.0f)
            horizontalLineToRelative(6.1f)
            curveToRelative(1.0f, 0.0f, 1.84f, -0.73f, 1.98f, -1.72f)
            lineToRelative(0.63f, -4.47f)
            curveToRelative(0.12f, -0.85f, -0.32f, -1.69f, -1.09f, -2.07f)
            lineTo(14.29f, 11.71f)
            close()
            }
            }
            return _touchApp!!
        }
    private var _touchApp: ImageVector? = null

    val Tune: ImageVector
        get() {
            if (_tune != null) return _tune!!
            _tune = materialIcon(name = "Rounded.Tune") {
            materialPath {
            moveTo(3.0f, 18.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(5.0f)
            verticalLineToRelative(-2.0f)
            lineTo(4.0f, 17.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            close()
            moveTo(3.0f, 6.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(9.0f)
            lineTo(13.0f, 5.0f)
            lineTo(4.0f, 5.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            close()
            moveTo(13.0f, 20.0f)
            verticalLineToRelative(-1.0f)
            horizontalLineToRelative(7.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-7.0f)
            verticalLineToRelative(-1.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(4.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
            close()
            moveTo(7.0f, 10.0f)
            verticalLineToRelative(1.0f)
            lineTo(4.0f, 11.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            reflectiveCurveToRelative(0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(3.0f)
            verticalLineToRelative(1.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-4.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            close()
            moveTo(21.0f, 12.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-9.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(9.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            close()
            moveTo(16.0f, 9.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            lineTo(17.0f, 7.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-3.0f)
            lineTo(17.0f, 4.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(4.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            close()
            }
            }
            return _tune!!
        }
    private var _tune: ImageVector? = null

    val UnfoldLess: ImageVector
        get() {
            if (_unfoldLess != null) return _unfoldLess!!
            _unfoldLess = materialIcon(name = "Rounded.UnfoldLess") {
            materialPath {
            moveTo(8.12f, 19.3f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineTo(12.0f, 16.83f)
            lineToRelative(2.47f, 2.47f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            lineToRelative(-3.17f, -3.17f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineToRelative(-3.17f, 3.17f)
            curveToRelative(-0.4f, 0.38f, -0.4f, 1.02f, -0.01f, 1.41f)
            close()
            moveTo(15.88f, 4.7f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineTo(12.0f, 7.17f)
            lineTo(9.53f, 4.7f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.03f, 0.0f, 1.42f)
            lineToRelative(3.17f, 3.17f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(3.17f, -3.17f)
            curveToRelative(0.4f, -0.39f, 0.4f, -1.03f, 0.01f, -1.42f)
            close()
            }
            }
            return _unfoldLess!!
        }
    private var _unfoldLess: ImageVector? = null

    val UnfoldMore: ImageVector
        get() {
            if (_unfoldMore != null) return _unfoldMore!!
            _unfoldMore = materialIcon(name = "Rounded.UnfoldMore") {
            materialPath {
            moveTo(12.0f, 5.83f)
            lineToRelative(2.46f, 2.46f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            lineTo(12.7f, 3.7f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineTo(8.12f, 6.88f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineTo(12.0f, 5.83f)
            close()
            moveTo(12.0f, 18.17f)
            lineToRelative(-2.46f, -2.46f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(3.17f, 3.18f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(3.17f, -3.17f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineTo(12.0f, 18.17f)
            close()
            }
            }
            return _unfoldMore!!
        }
    private var _unfoldMore: ImageVector? = null

    val VerifiedUser: ImageVector
        get() {
            if (_verifiedUser != null) return _verifiedUser!!
            _verifiedUser = materialIcon(name = "Rounded.VerifiedUser") {
            materialPath {
            moveTo(11.19f, 1.36f)
            lineToRelative(-7.0f, 3.11f)
            curveTo(3.47f, 4.79f, 3.0f, 5.51f, 3.0f, 6.3f)
            lineTo(3.0f, 11.0f)
            curveToRelative(0.0f, 5.55f, 3.84f, 10.74f, 9.0f, 12.0f)
            curveToRelative(5.16f, -1.26f, 9.0f, -6.45f, 9.0f, -12.0f)
            lineTo(21.0f, 6.3f)
            curveToRelative(0.0f, -0.79f, -0.47f, -1.51f, -1.19f, -1.83f)
            lineToRelative(-7.0f, -3.11f)
            curveToRelative(-0.51f, -0.23f, -1.11f, -0.23f, -1.62f, 0.0f)
            close()
            moveTo(9.29f, 16.29f)
            lineTo(6.7f, 13.7f)
            curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineTo(10.0f, 14.17f)
            lineToRelative(5.88f, -5.88f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(-6.59f, 6.59f)
            curveToRelative(-0.38f, 0.39f, -1.02f, 0.39f, -1.41f, 0.0f)
            close()
            }
            }
            return _verifiedUser!!
        }
    private var _verifiedUser: ImageVector? = null

    val VisibilityOff: ImageVector
        get() {
            if (_visibilityOff != null) return _visibilityOff!!
            _visibilityOff = materialIcon(name = "Rounded.VisibilityOff") {
            materialPath {
            moveTo(12.0f, 6.5f)
            curveToRelative(2.76f, 0.0f, 5.0f, 2.24f, 5.0f, 5.0f)
            curveToRelative(0.0f, 0.51f, -0.1f, 1.0f, -0.24f, 1.46f)
            lineToRelative(3.06f, 3.06f)
            curveToRelative(1.39f, -1.23f, 2.49f, -2.77f, 3.18f, -4.53f)
            curveTo(21.27f, 7.11f, 17.0f, 4.0f, 12.0f, 4.0f)
            curveToRelative(-1.27f, 0.0f, -2.49f, 0.2f, -3.64f, 0.57f)
            lineToRelative(2.17f, 2.17f)
            curveToRelative(0.47f, -0.14f, 0.96f, -0.24f, 1.47f, -0.24f)
            close()
            moveTo(2.71f, 3.16f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(1.97f, 1.97f)
            curveTo(3.06f, 7.83f, 1.77f, 9.53f, 1.0f, 11.5f)
            curveTo(2.73f, 15.89f, 7.0f, 19.0f, 12.0f, 19.0f)
            curveToRelative(1.52f, 0.0f, 2.97f, -0.3f, 4.31f, -0.82f)
            lineToRelative(2.72f, 2.72f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            lineTo(4.13f, 3.16f)
            curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.42f, 0.0f)
            close()
            moveTo(12.0f, 16.5f)
            curveToRelative(-2.76f, 0.0f, -5.0f, -2.24f, -5.0f, -5.0f)
            curveToRelative(0.0f, -0.77f, 0.18f, -1.5f, 0.49f, -2.14f)
            lineToRelative(1.57f, 1.57f)
            curveToRelative(-0.03f, 0.18f, -0.06f, 0.37f, -0.06f, 0.57f)
            curveToRelative(0.0f, 1.66f, 1.34f, 3.0f, 3.0f, 3.0f)
            curveToRelative(0.2f, 0.0f, 0.38f, -0.03f, 0.57f, -0.07f)
            lineTo(14.14f, 16.0f)
            curveToRelative(-0.65f, 0.32f, -1.37f, 0.5f, -2.14f, 0.5f)
            close()
            moveTo(14.97f, 11.17f)
            curveToRelative(-0.15f, -1.4f, -1.25f, -2.49f, -2.64f, -2.64f)
            lineToRelative(2.64f, 2.64f)
            close()
            }
            }
            return _visibilityOff!!
        }
    private var _visibilityOff: ImageVector? = null

    val WarningAmber: ImageVector
        get() {
            if (_warningAmber != null) return _warningAmber!!
            _warningAmber = materialIcon(name = "Rounded.WarningAmber") {
            materialPath {
            moveTo(12.0f, 5.99f)
            lineTo(19.53f, 19.0f)
            lineTo(4.47f, 19.0f)
            lineTo(12.0f, 5.99f)
            moveTo(2.74f, 18.0f)
            curveToRelative(-0.77f, 1.33f, 0.19f, 3.0f, 1.73f, 3.0f)
            horizontalLineToRelative(15.06f)
            curveToRelative(1.54f, 0.0f, 2.5f, -1.67f, 1.73f, -3.0f)
            lineTo(13.73f, 4.99f)
            curveToRelative(-0.77f, -1.33f, -2.69f, -1.33f, -3.46f, 0.0f)
            lineTo(2.74f, 18.0f)
            close()
            moveTo(11.0f, 11.0f)
            verticalLineToRelative(2.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-2.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            close()
            moveTo(11.0f, 16.0f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(-2.0f)
            close()
            }
            }
            return _warningAmber!!
        }
    private var _warningAmber: ImageVector? = null

    val Widgets: ImageVector
        get() {
            if (_widgets != null) return _widgets!!
            _widgets = materialIcon(name = "Rounded.Widgets") {
            materialPath {
            moveTo(13.0f, 14.0f)
            verticalLineToRelative(6.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(6.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-6.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-6.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            close()
            moveTo(4.0f, 21.0f)
            horizontalLineToRelative(6.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-6.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            lineTo(4.0f, 13.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(6.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            close()
            moveTo(3.0f, 4.0f)
            verticalLineToRelative(6.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(6.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            lineTo(11.0f, 4.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            lineTo(4.0f, 3.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            close()
            moveTo(15.95f, 2.4f)
            lineTo(11.7f, 6.64f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            lineToRelative(4.25f, 4.25f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineToRelative(4.25f, -4.25f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            lineTo(17.37f, 2.4f)
            curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.42f, 0.0f)
            close()
            }
            }
            return _widgets!!
        }
    private var _widgets: ImageVector? = null

    val ArrowForwardIos: ImageVector
        get() {
            if (_arrowForwardIos != null) return _arrowForwardIos!!
            _arrowForwardIos = materialIcon(name = "AutoMirrored.Rounded.ArrowForwardIos", autoMirror = true) {
            materialPath {
            moveTo(7.38f, 21.01f)
            curveToRelative(0.49f, 0.49f, 1.28f, 0.49f, 1.77f, 0.0f)
            lineToRelative(8.31f, -8.31f)
            curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0.0f, -1.41f)
            lineTo(9.15f, 2.98f)
            curveToRelative(-0.49f, -0.49f, -1.28f, -0.49f, -1.77f, 0.0f)
            reflectiveCurveToRelative(-0.49f, 1.28f, 0.0f, 1.77f)
            lineTo(14.62f, 12.0f)
            lineToRelative(-7.25f, 7.25f)
            curveToRelative(-0.48f, 0.48f, -0.48f, 1.28f, 0.01f, 1.76f)
            close()
            }
            }
            return _arrowForwardIos!!
        }
    private var _arrowForwardIos: ImageVector? = null

    val FactCheck: ImageVector
        get() {
            if (_factCheck != null) return _factCheck!!
            _factCheck = materialIcon(name = "AutoMirrored.Rounded.FactCheck", autoMirror = true) {
            materialPath(pathFillType = EvenOdd) {
            moveTo(20.0f, 3.0f)
            horizontalLineTo(4.0f)
            curveTo(2.9f, 3.0f, 2.0f, 3.9f, 2.0f, 5.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(16.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineTo(5.0f)
            curveTo(22.0f, 3.9f, 21.1f, 3.0f, 20.0f, 3.0f)
            close()
            moveTo(9.0f, 17.0f)
            horizontalLineTo(6.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            curveTo(10.0f, 16.55f, 9.55f, 17.0f, 9.0f, 17.0f)
            close()
            moveTo(9.0f, 13.0f)
            horizontalLineTo(6.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            curveTo(10.0f, 12.55f, 9.55f, 13.0f, 9.0f, 13.0f)
            close()
            moveTo(9.0f, 9.0f)
            horizontalLineTo(6.0f)
            curveTo(5.45f, 9.0f, 5.0f, 8.55f, 5.0f, 8.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(3.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, 0.45f, 1.0f, 1.0f)
            curveTo(10.0f, 8.55f, 9.55f, 9.0f, 9.0f, 9.0f)
            close()
            moveTo(18.7f, 11.12f)
            lineToRelative(-3.17f, 3.17f)
            curveToRelative(-0.39f, 0.39f, -1.03f, 0.39f, -1.42f, 0.0f)
            lineToRelative(-1.41f, -1.42f)
            curveToRelative(-0.39f, -0.39f, -0.39f, -1.02f, 0.0f, -1.41f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineToRelative(0.71f, 0.71f)
            lineToRelative(2.47f, -2.47f)
            curveToRelative(0.39f, -0.39f, 1.02f, -0.39f, 1.41f, 0.0f)
            lineToRelative(0.01f, 0.01f)
            curveTo(19.09f, 10.1f, 19.09f, 10.74f, 18.7f, 11.12f)
            close()
            }
            }
            return _factCheck!!
        }
    private var _factCheck: ImageVector? = null

    val OpenInNew: ImageVector
        get() {
            if (_openInNew != null) return _openInNew!!
            _openInNew = materialIcon(name = "AutoMirrored.Rounded.OpenInNew", autoMirror = true) {
            materialPath {
            moveTo(18.0f, 19.0f)
            horizontalLineTo(6.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, -0.45f, -1.0f, -1.0f)
            verticalLineTo(6.0f)
            curveToRelative(0.0f, -0.55f, 0.45f, -1.0f, 1.0f, -1.0f)
            horizontalLineToRelative(5.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineTo(5.0f)
            curveToRelative(-1.11f, 0.0f, -2.0f, 0.9f, -2.0f, 2.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineToRelative(-6.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1.0f)
            verticalLineToRelative(5.0f)
            curveToRelative(0.0f, 0.55f, -0.45f, 1.0f, -1.0f, 1.0f)
            close()
            moveTo(14.0f, 4.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(2.59f)
            lineToRelative(-9.13f, 9.13f)
            curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0.0f, 1.41f)
            curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0.0f)
            lineTo(19.0f, 6.41f)
            verticalLineTo(9.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            reflectiveCurveToRelative(1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineTo(4.0f)
            curveToRelative(0.0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
            horizontalLineToRelative(-5.0f)
            curveToRelative(-0.55f, 0.0f, -1.0f, 0.45f, -1.0f, 1.0f)
            close()
            }
            }
            return _openInNew!!
        }
    private var _openInNew: ImageVector? = null

    val Undo: ImageVector
        get() {
            if (_undo != null) return _undo!!
            _undo = materialIcon(name = "AutoMirrored.Rounded.Undo", autoMirror = true) {
            materialPath {
            moveTo(12.5f, 8.0f)
            curveToRelative(-2.65f, 0.0f, -5.05f, 0.99f, -6.9f, 2.6f)
            lineTo(3.71f, 8.71f)
            curveTo(3.08f, 8.08f, 2.0f, 8.52f, 2.0f, 9.41f)
            verticalLineTo(15.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(5.59f)
            curveToRelative(0.89f, 0.0f, 1.34f, -1.08f, 0.71f, -1.71f)
            lineToRelative(-1.91f, -1.91f)
            curveToRelative(1.39f, -1.16f, 3.16f, -1.88f, 5.12f, -1.88f)
            curveToRelative(3.16f, 0.0f, 5.89f, 1.84f, 7.19f, 4.5f)
            curveToRelative(0.27f, 0.56f, 0.91f, 0.84f, 1.5f, 0.64f)
            curveToRelative(0.71f, -0.23f, 1.07f, -1.04f, 0.75f, -1.72f)
            curveTo(20.23f, 10.42f, 16.65f, 8.0f, 12.5f, 8.0f)
            close()
            }
            }
            return _undo!!
        }
    private var _undo: ImageVector? = null

    val Label: ImageVector
        get() {
            if (_label != null) return _label!!
            _label = materialIcon(name = "Rounded.Label") {
                materialPath {
                    moveTo(17.63f, 5.84f)
                    curveTo(17.27f, 5.33f, 16.67f, 5.0f, 16.0f, 5.0f)
                    lineTo(5.0f, 5.01f)
                    curveTo(3.9f, 5.01f, 3.0f, 5.9f, 3.0f, 7.0f)
                    verticalLineToRelative(10.0f)
                    curveToRelative(0.0f, 1.1f, 0.9f, 1.99f, 2.0f, 1.99f)
                    lineTo(16.0f, 19.0f)
                    curveToRelative(0.67f, 0.0f, 1.27f, -0.33f, 1.63f, -0.84f)
                    lineToRelative(3.96f, -5.58f)
                    curveToRelative(0.25f, -0.35f, 0.25f, -0.81f, 0.0f, -1.16f)
                    lineToRelative(-3.96f, -5.58f)
                    close()
                }
            }
            return _label!!
        }
    private var _label: ImageVector? = null

}
