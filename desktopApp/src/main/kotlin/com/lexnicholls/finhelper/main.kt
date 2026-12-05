package com.lexnicholls.finhelper

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.lexnicholls.finhelper.theme.*
import java.awt.Dimension
import java.awt.Frame
import java.awt.Rectangle

fun getWorkArea(window: java.awt.Window): Rectangle {
    val gc = window.graphicsConfiguration
    val bounds = gc.bounds
    val insets = java.awt.Toolkit.getDefaultToolkit().getScreenInsets(gc)
    return Rectangle(
        bounds.x + insets.left,
        bounds.y + insets.top,
        bounds.width - insets.left - insets.right,
        bounds.height - insets.top - insets.bottom
    )
}

@OptIn(ExperimentalFoundationApi::class)
fun main() = application {
    val windowState = rememberWindowState(width = 1280.dp, height = 850.dp)
    Window(
        onCloseRequest = ::exitApplication,
        title = "FinHelper",
        icon = painterResource("icon.png"),
        state = windowState,
        undecorated = true
    ) {
        window.minimumSize = Dimension(1200, 800)
        var isMaximized by remember { mutableStateOf(false) }
        var previousBounds by remember { mutableStateOf<Rectangle?>(null) }
        var dragStartPoint by remember { mutableStateOf<java.awt.Point?>(null) }
        var lastClickTime by remember { mutableStateOf(0L) }

        fun toggleMaximize() {
            if (isMaximized) {
                previousBounds?.let { bounds ->
                    window.bounds = bounds
                }
                isMaximized = false
            } else {
                previousBounds = window.bounds
                val workArea = getWorkArea(window)
                window.bounds = workArea
                isMaximized = true
            }
        }

        Column(modifier = Modifier.fillMaxSize().background(OLED_BG)) {
            WindowDraggableArea {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .background(OLED_BG)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    when (event.type) {
                                        PointerEventType.Press -> {
                                            val currentTime = System.currentTimeMillis()
                                            val pointerInfo = java.awt.MouseInfo.getPointerInfo()
                                            if (pointerInfo != null) {
                                                dragStartPoint = pointerInfo.location
                                            }
                                            if (currentTime - lastClickTime < 400) {
                                                toggleMaximize()
                                                lastClickTime = 0L
                                            } else {
                                                lastClickTime = currentTime
                                            }
                                        }
                                        PointerEventType.Move -> {
                                            if (isMaximized && event.changes.any { it.pressed }) {
                                                val pointerInfo = java.awt.MouseInfo.getPointerInfo()
                                                val startPt = dragStartPoint
                                                if (pointerInfo != null && startPt != null) {
                                                    val currentLoc = pointerInfo.location
                                                    if (currentLoc.y - startPt.y > 10) {
                                                        isMaximized = false
                                                        val restoredBounds = previousBounds ?: Rectangle(0, 0, 1280, 850)
                                                        val newX = currentLoc.x - restoredBounds.width / 2
                                                        val newY = currentLoc.y - 19
                                                        window.bounds = Rectangle(newX, newY, restoredBounds.width, restoredBounds.height)
                                                        dragStartPoint = null
                                                    }
                                                }
                                            }
                                        }
                                        PointerEventType.Release -> {
                                            dragStartPoint = null
                                            val pointerInfo = java.awt.MouseInfo.getPointerInfo()
                                            if (pointerInfo != null) {
                                                val mouseLoc = pointerInfo.location
                                                val workArea = getWorkArea(window)
                                                if (mouseLoc.y <= workArea.y + 8) {
                                                    if (!isMaximized) {
                                                        previousBounds = window.bounds
                                                    }
                                                    window.bounds = workArea
                                                    isMaximized = true
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "FinHelper",
                            fontWeight = FontWeight.Bold,
                            color = OLED_TEXT_PRIMARY,
                            fontSize = 13.sp
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WindowControlButton(
                            text = "—",
                            onClick = { window.extendedState = window.extendedState or Frame.ICONIFIED }
                        )
                        WindowControlButton(
                            text = if (isMaximized) "❐" else "□",
                            onClick = { toggleMaximize() }
                        )
                        WindowControlButton(
                            text = "✕",
                            isClose = true,
                            onClick = ::exitApplication
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                App()
            }
        }
    }
}

@Composable
fun WindowControlButton(
    text: String,
    isClose: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg = when {
        isHovered && isClose -> OLED_RED
        isHovered -> Color(0xFF26262C)
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .hoverable(interactionSource)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isHovered && isClose) Color.White else OLED_TEXT_MUTED,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        )
    }
}
