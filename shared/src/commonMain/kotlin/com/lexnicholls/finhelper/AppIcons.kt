package com.lexnicholls.finhelper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TrashIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "TrashIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(18f, 6f)
            lineTo(17.1991f, 18.0129f)
            curveTo(17.129f, 19.065f, 17.0939f, 19.5911f, 16.8667f, 19.99f)
            curveTo(16.6666f, 20.3412f, 16.3648f, 20.6235f, 16.0011f, 20.7998f)
            curveTo(15.588f, 21f, 15.0607f, 21f, 14.0062f, 21f)
            horizontalLineTo(9.99377f)
            curveTo(8.93927f, 21f, 8.41202f, 21f, 7.99889f, 20.7998f)
            curveTo(7.63517f, 20.6235f, 7.33339f, 20.3412f, 7.13332f, 19.99f)
            curveTo(6.90607f, 19.5911f, 6.871f, 19.065f, 6.80086f, 18.0129f)
            lineTo(6f, 6f)
            moveTo(4f, 6f)
            horizontalLineTo(20f)
            moveTo(16f, 6f)
            lineTo(15.7294f, 5.18807f)
            curveTo(15.4671f, 4.40125f, 15.3359f, 4.00784f, 15.0927f, 3.71698f)
            curveTo(14.8779f, 3.46013f, 14.6021f, 3.26132f, 14.2905f, 3.13878f)
            curveTo(13.9376f, 3f, 13.523f, 3f, 12.6936f, 3f)
            horizontalLineTo(11.3064f)
            curveTo(10.477f, 3f, 10.0624f, 3f, 9.70951f, 3.13878f)
            curveTo(9.39792f, 3.26132f, 9.12208f, 3.46013f, 8.90729f, 3.71698f)
            curveTo(8.66405f, 4.00784f, 8.53292f, 4.40125f, 8.27064f, 5.18807f)
            lineTo(8f, 6f)
        }
    }.build()
}

val WarningIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "WarningIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 4f)
            lineTo(21f, 20f)
            horizontalLineTo(3f)
            close()
            moveTo(12f, 9f)
            lineTo(12f, 13f)
            moveTo(12f, 17f)
            lineTo(12.01f, 17f)
        }
    }.build()
}

val HomeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "HomeIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 9.5f)
            lineTo(12f, 3f)
            lineTo(21f, 9.5f)
            lineTo(21f, 20f)
            curveTo(21f, 20.5523f, 20.5523f, 21f, 20f, 21f)
            horizontalLineTo(15f)
            horizontalLineTo(9f)
            horizontalLineTo(4f)
            curveTo(3.44772f, 21f, 3f, 20.5523f, 3f, 20f)
            close()
        }
    }.build()
}

val WalletIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "WalletIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(21f, 12f)
            verticalLineTo(7f)
            curveTo(21f, 5.89543f, 20.1046f, 5f, 19f, 5f)
            horizontalLineTo(5f)
            curveTo(3.89543f, 5f, 3f, 5.89543f, 3f, 7f)
            verticalLineTo(17f)
            curveTo(3f, 18.1046f, 3.89543f, 19f, 5f, 19f)
            horizontalLineTo(19f)
            curveTo(20.1046f, 19f, 21f, 18.1046f, 21f, 17f)
            verticalLineTo(12f)
            close()
            moveTo(16f, 12f)
            horizontalLineTo(21f)
        }
    }.build()
}

val CalendarIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CalendarIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 4f)
            horizontalLineTo(5f)
            curveTo(3.89543f, 4f, 3f, 4.89543f, 3f, 6f)
            verticalLineTo(20f)
            curveTo(3f, 21.1046f, 3.89543f, 22f, 5f, 22f)
            horizontalLineTo(19f)
            curveTo(20.1046f, 22f, 21f, 21.1046f, 21f, 20f)
            verticalLineTo(6f)
            curveTo(21f, 4.89543f, 20.1046f, 4f, 19f, 4f)
            close()
            moveTo(16f, 2f)
            verticalLineTo(6f)
            moveTo(8f, 2f)
            verticalLineTo(6f)
            moveTo(3f, 10f)
            horizontalLineTo(21f)
        }
    }.build()
}

val SettingsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SettingsIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 15f)
            curveTo(13.6569f, 15f, 15f, 13.6569f, 15f, 12f)
            curveTo(15f, 10.3431f, 13.6569f, 9f, 12f, 9f)
            curveTo(10.3431f, 9f, 9f, 10.3431f, 9f, 12f)
            curveTo(9f, 13.6569f, 10.3431f, 15f, 12f, 15f)
            close()
            moveTo(19.4f, 15f)
            curveTo(19.5333f, 14.3333f, 19.6f, 13.6667f, 19.6f, 13f)
            curveTo(19.6f, 12.3333f, 19.5333f, 11.6667f, 19.4f, 11f)
            lineTo(21.4f, 9.4f)
            lineTo(19.4f, 6f)
            lineTo(16.9f, 7f)
            curveTo(16.1f, 6.4f, 15.2f, 5.9f, 14.3f, 5.5f)
            lineTo(13.9f, 3f)
            horizontalLineTo(10.1f)
            lineTo(9.7f, 5.5f)
            curveTo(8.8f, 5.9f, 7.9f, 6.4f, 7.1f, 7f)
            lineTo(4.6f, 6f)
            lineTo(2.6f, 9.4f)
            lineTo(4.6f, 11f)
            curveTo(4.46667f, 11.6667f, 4.4f, 12.3333f, 4.4f, 13f)
            curveTo(4.4f, 13.6667f, 4.46667f, 14.3333f, 4.6f, 15f)
            lineTo(2.6f, 16.6f)
            lineTo(4.6f, 20f)
            lineTo(7.1f, 19f)
            curveTo(7.9f, 19.6f, 8.8f, 20.1f, 9.7f, 20.5f)
            lineTo(10.1f, 23f)
            horizontalLineTo(13.9f)
            lineTo(14.3f, 20.5f)
            curveTo(15.2f, 20.1f, 16.1f, 19.6f, 16.9f, 19f)
            lineTo(19.4f, 20f)
            lineTo(21.4f, 16.6f)
            lineTo(19.4f, 15f)
            close()
        }
    }.build()
}

val PlusIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PlusIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 5f)
            verticalLineTo(19f)
            moveTo(5f, 12f)
            horizontalLineTo(19f)
        }
    }.build()
}

val SearchIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SearchIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(11f, 19f)
            curveTo(15.4183f, 19f, 19f, 15.4183f, 19f, 11f)
            curveTo(19f, 6.58172f, 15.4183f, 3f, 11f, 3f)
            curveTo(6.58172f, 3f, 3f, 6.58172f, 3f, 11f)
            curveTo(3f, 15.4183f, 6.58172f, 19f, 11f, 19f)
            close()
            moveTo(21f, 21f)
            lineTo(16.65f, 16.65f)
        }
    }.build()
}

val StarIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "StarIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color(0xFF22C55E)),
            stroke = SolidColor(Color(0xFF22C55E)),
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2f)
            lineTo(15.09f, 8.26f)
            lineTo(22f, 9.27f)
            lineTo(17f, 14.14f)
            lineTo(18.18f, 21.02f)
            lineTo(12f, 17.77f)
            lineTo(5.82f, 21.02f)
            lineTo(7f, 14.14f)
            lineTo(2f, 9.27f)
            lineTo(8.91f, 8.26f)
            close()
        }
    }.build()
}

val CheckIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CheckIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color(0xFF22C55E)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 6f)
            lineTo(9f, 17f)
            lineTo(4f, 12f)
        }
    }.build()
}

val LogoutIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "LogoutIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9f, 21f)
            horizontalLineTo(5f)
            curveTo(4.44772f, 21f, 4f, 20.5523f, 4f, 20f)
            verticalLineTo(4f)
            curveTo(4f, 3.44772f, 4.44772f, 3f, 5f, 3f)
            horizontalLineTo(9f)
            moveTo(16f, 17f)
            lineTo(21f, 12f)
            lineTo(16f, 7f)
            moveTo(21f, 12f)
            horizontalLineTo(9f)
        }
    }.build()
}

val ChevronLeftIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ChevronLeftIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(15f, 18f)
            lineTo(9f, 12f)
            lineTo(15f, 6f)
        }
    }.build()
}

val ChevronRightIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ChevronRightIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9f, 18f)
            lineTo(15f, 12f)
            lineTo(9f, 6f)
        }
    }.build()
}

val ChevronDownIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ChevronDownIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(6f, 9f)
            lineTo(12f, 15f)
            lineTo(18f, 9f)
        }
    }.build()
}

val ArrowUpIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ArrowUpIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color(0xFF22C55E)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 19f)
            verticalLineTo(5f)
            moveTo(5f, 12f)
            lineTo(12f, 5f)
            lineTo(19f, 12f)
        }
    }.build()
}

val ArrowDownIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ArrowDownIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color(0xFFEF4444)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 5f)
            verticalLineTo(19f)
            moveTo(19f, 12f)
            lineTo(12f, 19f)
            lineTo(5f, 12f)
        }
    }.build()
}

val ArrowRightLeftIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ArrowRightLeftIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color(0xFF3B82F6)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(20f, 17f)
            horizontalLineTo(4f)
            moveTo(4f, 17f)
            lineTo(8f, 13f)
            moveTo(4f, 17f)
            lineTo(8f, 21f)
            moveTo(4f, 7f)
            horizontalLineTo(20f)
            moveTo(20f, 7f)
            lineTo(16f, 3f)
            moveTo(20f, 7f)
            lineTo(16f, 11f)
        }
    }.build()
}

val LightbulbIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "LightbulbIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color(0xFFF59E0B)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9f, 18f)
            horizontalLineTo(15f)
            moveTo(10f, 22f)
            horizontalLineTo(14f)
            moveTo(15.09f, 14f)
            curveTo(16.27f, 13.06f, 17f, 11.61f, 17f, 10f)
            curveTo(17f, 7.24f, 14.76f, 5f, 12f, 5f)
            curveTo(9.24f, 5f, 7f, 7.24f, 7f, 10f)
            curveTo(7f, 11.61f, 7.73f, 13.06f, 8.91f, 14f)
            close()
        }
    }.build()
}

val CopyIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CopyIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color(0xFF22C55E)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(16f, 4f)
            horizontalLineTo(20f)
            verticalLineTo(20f)
            horizontalLineTo(8f)
            verticalLineTo(16f)
            moveTo(4f, 8f)
            horizontalLineTo(16f)
            verticalLineTo(16f)
            horizontalLineTo(4f)
            close()
        }
    }.build()
}

val DownloadIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "DownloadIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color(0xFF22C55E)),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3f)
            verticalLineTo(15f)
            moveTo(6f, 9f)
            lineTo(12f, 15f)
            lineTo(18f, 9f)
            moveTo(4f, 19f)
            horizontalLineTo(20f)
        }
    }.build()
}

val ArrowBackIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ArrowBackIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 12f)
            horizontalLineTo(5f)
            moveTo(12f, 19f)
            lineTo(5f, 12f)
            lineTo(12f, 5f)
        }
    }.build()
}

val EditIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EditIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(11f, 4f)
            horizontalLineTo(4f)
            curveTo(3.44772f, 4f, 3f, 4.44772f, 3f, 5f)
            verticalLineTo(20f)
            curveTo(3f, 20.5523f, 3.44772f, 21f, 4f, 21f)
            horizontalLineTo(19f)
            curveTo(19.5523f, 21f, 20f, 20.5523f, 20f, 20f)
            verticalLineTo(13f)
            moveTo(18.5f, 2.5f)
            curveTo(19.3284f, 1.67157f, 20.6716f, 1.67157f, 21.5f, 2.5f)
            curveTo(22.3284f, 3.32843f, 22.3284f, 4.67157f, 21.5f, 5.5f)
            lineTo(12f, 15f)
            lineTo(8f, 16f)
            lineTo(9f, 12f)
            lineTo(18.5f, 2.5f)
            close()
        }
    }.build()
}

val FolderIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "FolderIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(22f, 19f)
            curveTo(22f, 19.5523f, 21.5523f, 20f, 21f, 20f)
            horizontalLineTo(3f)
            curveTo(2.44772f, 20f, 2f, 19.5523f, 2f, 19f)
            verticalLineTo(5f)
            curveTo(2f, 4.44772f, 2.44772f, 4f, 3f, 4f)
            horizontalLineTo(9f)
            lineTo(11f, 7f)
            horizontalLineTo(21f)
            curveTo(21.5523f, 7f, 22f, 7.44772f, 22f, 8f)
            verticalLineTo(19f)
            close()
        }
    }.build()
}

