package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.workflow.WorkflowSummary
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.QrCodeHelper

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Dp

@Composable
fun WorkflowCodeAndQrContent(
    workflowName: String,
    accessCode: String,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    goldAccent: Color,
    qrContainerSize: Dp = 220.dp,
    codeTestTag: String = "workflow_qr_code_text",
    copyButtonTestTag: String = "workflow_qr_copy_btn",
    shareButtonTestTag: String = "workflow_qr_share_btn"
) {
    val context = LocalContext.current
    val qrBitmap = remember(accessCode) {
        if (accessCode.isNotBlank()) {
            QrCodeHelper.generateQrBitmap(accessCode, sizePx = 680)
        } else {
            null
        }
    }

    if (qrBitmap != null) {
        Box(
            modifier = Modifier
                .size(qrContainerSize)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(2.dp, goldAccent.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = accessCode,
                modifier = Modifier.size(qrContainerSize - 20.dp)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(goldAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
            .border(1.dp, goldAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = accessCode.ifBlank { "—" },
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.8.sp,
            color = if (isDarkTheme) Color(0xFFFCD34D) else Color(0xFF92400E),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(codeTestTag)
        )
    }

    if (accessCode.isNotBlank()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Workflow Code", accessCode))
                    val msg = when {
                        isAr -> "تم نسخ الكود"
                        isFr -> "Code copié"
                        else -> "Code copied"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag(copyButtonTestTag),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isAr -> "نسخ الكود"
                        isFr -> "Copier"
                        else -> "Copy"
                    },
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = {
                    QrCodeHelper.shareWorkflowQr(
                        context = context,
                        workflowName = workflowName,
                        accessCode = accessCode,
                        qrBitmap = qrBitmap
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = goldAccent,
                    contentColor = Color(0xFF1A1204)
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag(shareButtonTestTag),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isAr -> "مشاركة QR"
                        isFr -> "Partager"
                        else -> "Share QR"
                    },
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun WorkflowQrDialog(
    workflow: WorkflowSummary,
    currentLang: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val goldAccent = Color(0xFFF59E0B)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workflow_qr_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = if (isDarkTheme) Color(0xFF0E1319) else Color.White,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, goldAccent.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = workflow.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when {
                                isAr -> "رمز الدخول السريع لمساحة العمل"
                                isFr -> "QR code d'accès du workflow"
                                else -> "Workflow Access QR Code"
                            },
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("workflow_qr_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = palette.inkSecondary
                        )
                    }
                }

                WorkflowCodeAndQrContent(
                    workflowName = workflow.name,
                    accessCode = workflow.accessCode,
                    isAr = isAr,
                    isFr = isFr,
                    isDarkTheme = isDarkTheme,
                    goldAccent = goldAccent
                )
            }
        }
    }
}
