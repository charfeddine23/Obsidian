package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.workflow.WorkflowLinkInfo
import com.example.data.workflow.WorkflowSummary
import com.example.ui.components.WorkflowCodeAndQrContent
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun WorkflowDetailsView(
    contentPadding: PaddingValues,
    workflow: WorkflowSummary,
    linkInfo: WorkflowLinkInfo?,
    isLoadingLinkInfo: Boolean,
    isBusy: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    goldSoft: Color,
    errorBanner: String?,
    infoBanner: String?,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onToggleFreeze: () -> Unit,
    onRegenerateOrUnlink: (unlinkAccount: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val effectiveEmail = linkInfo?.claimedByEmail?.takeIf { it.isNotBlank() }
        ?: workflow.linkedEmail.takeIf { it.isNotBlank() }
    val isLinked = (linkInfo?.isLinked == true) || !effectiveEmail.isNullOrBlank()
    val formattedClaimedAt = remember(linkInfo?.claimedAtMillis) {
        val millis = linkInfo?.claimedAtMillis ?: 0L
        if (millis > 0L) {
            SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.getDefault()).format(Date(millis))
        } else {
            ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("workflow_details_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("workflow_details_list"),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Back + Title Header
            item(key = "wf_details_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.cardBackground)
                            .border(1.dp, palette.cardBorder, CircleShape)
                            .testTag("workflow_details_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isAr) "رجوع" else "Back",
                            tint = palette.inkPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "تفاصيل المساحة"
                                isFr -> "Détails du workflow"
                                else -> "Workflow Details"
                            },
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isAr) "إدارة الكود والحساب المرتبط" else "Code & linked account",
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp,
                            color = palette.inkSecondary
                        )
                    }
                }
            }

            if (!errorBanner.isNullOrBlank() || !infoBanner.isNullOrBlank()) {
                item(key = "wf_details_banners") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!errorBanner.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.crimsonAccent.copy(alpha = 0.14f))
                                    .border(1.dp, palette.crimsonAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = errorBanner,
                                    color = palette.crimsonAccent,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (!infoBanner.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.verifiedEmerald.copy(alpha = 0.14f))
                                    .border(1.dp, palette.verifiedEmerald.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = infoBanner,
                                    color = palette.verifiedEmerald,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 1. Workflow Identity & Status Card
            item(key = "wf_details_summary") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val statusColor = if (workflow.isActive) palette.verifiedEmerald else palette.amberAccent
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(statusColor.copy(alpha = 0.16f))
                                    .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (workflow.isActive) {
                                        if (isAr) "نشطة" else "ACTIVE"
                                    } else {
                                        if (isAr) "مجمّدة" else "FROZEN"
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = statusColor
                                )
                            }
                            Text(
                                text = workflow.name.ifBlank { workflow.workflowId },
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = palette.inkPrimary
                            )
                            if (workflow.description.isNotBlank()) {
                                Text(
                                    text = workflow.description,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.5.sp,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = onRename,
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .testTag("workflow_details_rename_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = if (isAr) "تغيير الاسم" else "Rename",
                                tint = goldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Privacy Protection Notice
            item(key = "wf_details_privacy_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.sagePillBg.copy(alpha = if (isDarkTheme) 0.55f else 0.85f))
                        .border(1.dp, palette.sagePillText.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = palette.sagePillText,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "محتوى هذه المساحة خاص ومحمي بالكامل — لا يمكن للأدمن عرض أو تعديل البيانات الداخلية."
                            isFr -> "Le contenu de ce workflow est strictement privé et inaccessible à l'administrateur."
                            else -> "This workspace's content is private and protected — admin cannot view or edit its internal data."
                        },
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.inkPrimary
                    )
                }
            }

            // 3. Linked Google Account (Gmail) Card
            item(key = "wf_details_gmail_card") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workflow_details_gmail_card"),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        (if (isLinked) palette.verifiedEmerald else palette.amberAccent)
                                            .copy(alpha = if (isDarkTheme) 0.18f else 0.12f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isLinked) Icons.Default.VerifiedUser else Icons.Default.Email,
                                    contentDescription = null,
                                    tint = if (isLinked) palette.verifiedEmerald else palette.amberAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isAr -> "حساب Google المرتبط"
                                        isFr -> "Compte Google lié"
                                        else -> "Linked Google Account"
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = when {
                                        isLoadingLinkInfo -> if (isAr) "جارٍ التحقق..." else "Checking..."
                                        isLinked -> if (isAr) "الكود مقفل ومربوط بهذا الحساب فقط" else "Code locked to this account"
                                        isAr -> "غير مرتبط بعد — الكود جاهز للاستخدام الأول"
                                        else -> "Not linked yet — available for first sign-in"
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 11.5.sp,
                                    color = palette.inkSecondary
                                )
                            }
                        }

                        if (isLoadingLinkInfo) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp,
                                    color = palette.sagePillText
                                )
                            }
                        } else if (isLinked) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.softSurface)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = effectiveEmail ?: linkInfo?.claimedByUid.orEmpty(),
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("workflow_details_linked_email")
                                    )
                                    val meta = buildString {
                                        val name = linkInfo?.claimedDisplayName.orEmpty()
                                        if (name.isNotBlank()) append(name)
                                        if (formattedClaimedAt.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(formattedClaimedAt)
                                        }
                                    }
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            fontFamily = PlusJakartaSans,
                                            fontSize = 11.5.sp,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                                if (!effectiveEmail.isNullOrBlank()) {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Linked Gmail", effectiveEmail))
                                            Toast.makeText(
                                                context,
                                                if (isAr) "تم نسخ البريد الإلكتروني" else "Gmail copied",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = if (isAr) "نسخ البريد" else "Copy Gmail",
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.amberAccent.copy(alpha = if (isDarkTheme) 0.12f else 0.08f))
                                    .border(1.dp, palette.amberAccent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = when {
                                        isAr -> "لم يتم ربط أي حساب Gmail بهذه المساحة بعد. بمجرد استخدام الكود لأول مرة، سيُقفل الكود تلقائياً على ذلك الحساب."
                                        isFr -> "Aucun compte Gmail lié. Dès la première connexion avec ce code, il sera verrouillé à ce compte."
                                        else -> "No Gmail linked yet. Once a user signs in with this code, it will lock exclusively to that account."
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = palette.inkSecondary,
                                    modifier = Modifier.testTag("workflow_details_unlinked_text")
                                )
                            }
                        }
                    }
                }
            }

            // 4. Access Code & QR Card
            item(key = "wf_details_code_card") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workflow_details_code_card"),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    isAr -> "كود المساحة ورمز QR"
                                    isFr -> "Code d'accès & QR"
                                    else -> "Access Code & QR"
                                },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.inkPrimary
                            )
                        }

                        WorkflowCodeAndQrContent(
                            workflowName = workflow.name,
                            accessCode = workflow.accessCode,
                            isAr = isAr,
                            isFr = isFr,
                            isDarkTheme = isDarkTheme,
                            goldAccent = goldSoft,
                            qrContainerSize = 200.dp,
                            codeTestTag = "workflow_details_access_code",
                            copyButtonTestTag = "workflow_details_copy_code_btn",
                            shareButtonTestTag = "workflow_details_share_qr_btn"
                        )
                    }
                }
            }

            // 5. Admin Controls Card (Freeze / Unlink & Regen / Delete)
            item(key = "wf_details_controls") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 16.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isAr) "إدارة المساحة" else "Workflow Controls",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.inkPrimary
                        )

                        OutlinedButton(
                            onClick = onToggleFreeze,
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("workflow_details_toggle_freeze_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (workflow.isActive) Icons.Default.Block else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (workflow.isActive) palette.amberAccent else palette.verifiedEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (workflow.isActive) {
                                    if (isAr) "تجميد المساحة مؤقتاً" else "Freeze Workflow"
                                } else {
                                    if (isAr) "استئناف تفعيل المساحة" else "Resume Workflow"
                                },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                color = if (workflow.isActive) palette.amberAccent else palette.verifiedEmerald
                            )
                        }

                        OutlinedButton(
                            onClick = { onRegenerateOrUnlink(isLinked) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("workflow_details_regen_unlink_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (isLinked) Icons.Default.LinkOff else Icons.Default.Autorenew,
                                contentDescription = null,
                                tint = goldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isLinked) {
                                    if (isAr) "فك ربط الحساب وتوليد كود جديد" else "Unlink Account & New Code"
                                } else {
                                    if (isAr) "توليد كود جديد" else "Regenerate Code"
                                },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                color = goldPrimary
                            )
                        }

                        HorizontalDivider(color = palette.dividerColor)

                        Button(
                            onClick = onDelete,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.crimsonAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("workflow_details_delete_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isAr) "حذف المساحة نهائياً" else "Delete Workflow",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
