package com.parseus.codecinfo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import com.parseus.codecinfo.R
import com.parseus.codecinfo.ui.theme.CodecInfoTheme
import io.nayuki.qrcodegen.QrCode
import kotlin.math.floor

// Light margin required by the QR code specification.
private const val QUIET_ZONE_MODULES = 4

@Composable
fun TvQrCodeDialog(
    qrCode: QrCode,
    title: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        TvQrCodeDialogContent(qrCode = qrCode, title = title, onDismiss = onDismiss)
    }
}

@Composable
private fun TvQrCodeDialogContent(
    qrCode: QrCode,
    title: String,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit = {},
) {
    val closeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            closeFocusRequester.requestFocus()
        } catch (_: IllegalStateException) {}
    }

    Surface(
        modifier = modifier.padding(horizontal = 48.dp, vertical = 28.dp),
        shape = MaterialTheme.shapes.medium,
        colors =
            SurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val qrCodeDescription = stringResource(R.string.qr_code)
            Spacer(
                modifier =
                    Modifier.weight(1f, fill = false)
                        .fillMaxHeight()
                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                        .semantics {
                            contentDescription = qrCodeDescription
                            role = Role.Image
                        }
                        .drawQrCode(qrCode)
            )
            Column(
                modifier =
                    Modifier.widthIn(min = 240.dp, max = 320.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.qr_code_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(closeFocusRequester),
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        }
    }
}

/** Always dark on light regardless of the theme, since some scanners don't read inverted codes. */
private fun Modifier.drawQrCode(qrCode: QrCode): Modifier = drawWithCache {
    // Whole pixels keep all modules sharp and equally sized.
    val moduleSize =
        floor(size.minDimension / (qrCode.size + 2 * QUIET_ZONE_MODULES)).coerceAtLeast(1f)
    val left = floor((size.width - qrCode.size * moduleSize) / 2)
    val top = floor((size.height - qrCode.size * moduleSize) / 2)
    val modules =
        Path().apply {
            for (y in 0 until qrCode.size) {
                var x = 0
                while (x < qrCode.size) {
                    if (!qrCode.getModule(x, y)) {
                        x++
                        continue
                    }
                    val start = x
                    while (x < qrCode.size && qrCode.getModule(x, y)) x++
                    addRect(
                        Rect(
                            left = left + start * moduleSize,
                            top = top + y * moduleSize,
                            right = left + x * moduleSize,
                            bottom = top + (y + 1) * moduleSize,
                        )
                    )
                }
            }
        }
    onDrawBehind {
        drawRect(Color.White)
        drawPath(modules, Color.Black)
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvQrCodeDialogPreview() {
    val qrCode = remember {
        QrCode.encodeText("c2.android.avc.decoder ".repeat(100), QrCode.Ecc.LOW)
    }
    CodecInfoTheme {
        TvQrCodeDialogContent(qrCode = qrCode, title = "c2.android.avc.decoder")
    }
}
