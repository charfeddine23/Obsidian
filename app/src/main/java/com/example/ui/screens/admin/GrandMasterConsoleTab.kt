package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MoveToInbox
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.LegacyMigrationReport
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun GrandMasterConsoleTabContent(
    contentPadding: PaddingValues,
    adminEmail: String,
    totalCount: Int,
    activeCount: Int,
    frozenCount: Int,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    goldSoft: Color,
    isBusy: Boolean,
    hasUser: Boolean,
    errorBanner: String?,
    infoBanner: String?,
    migrationReport: LegacyMigrationReport?,
    onCreateWorkflowClick: () -> Unit,
    onOpenWorkflowsTab: () -> Unit,
    onEnterMasterWorkflow: () -> Unit,
    onRunMigration: () -> Unit,
    masterWorkflowName: String = GrandGConstants.MASTER_WORKFLOW_NAME
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("grand_master_console_tab"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Admin Identity Hero Card
            item(key = "gm_admin_hero") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, goldSoft.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                    cornerRadius = 24.dp,
                    contentPadding = 16.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFB45309)))
                                    )
                                    .border(1.dp, Color(0xFFFDE68A).copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Super Admin",
                                    tint = Color(0xFF1A1204),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Grand G Console",
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp,
                                    color = goldPrimary
                                )
                                Text(
                                    text = adminEmail.ifBlank { GrandGConstants.SUPER_ADMIN_EMAIL },
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 11.5.sp,
                                    color = palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.verifiedEmerald.copy(alpha = 0.14f))
                                    .border(1.dp, palette.verifiedEmerald.copy(alpha = 0.35f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.verifiedEmerald,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (isAr) "مشرف أعلى" else "Super Admin",
                                        fontFamily = PlusJakartaSans,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.verifiedEmerald
                                    )
                                }
                            }
                        }

                        // Live Stats Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GrandMasterStatTile(
                                label = if (isAr) "الإجمالي" else "Total",
                                value = "$totalCount",
                                accent = goldPrimary,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            GrandMasterStatTile(
                                label = if (isAr) "نشطة" else "Active",
                                value = "$activeCount",
                                accent = palette.verifiedEmerald,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            GrandMasterStatTile(
                                label = if (isAr) "مجمّدة" else "Frozen",
                                value = "$frozenCount",
                                accent = palette.crimsonAccent,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Primary Create New Workflow CTA
                        Button(
                            onClick = onCreateWorkflowClick,
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = goldSoft,
                                contentColor = Color(0xFF1A1204)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("grand_g_create_workflow_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Create New Workflow",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }

            // 2. Banners
            if (!errorBanner.isNullOrBlank() || !infoBanner.isNullOrBlank()) {
                item(key = "gm_console_banners") {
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

            // 3. Quick Access Actions Row (Enter Master / Browse Workflows)
            item(key = "gm_quick_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !isBusy, onClick = onEnterMasterWorkflow)
                            .testTag("grand_g_quick_enter_master_btn"),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(goldSoft.copy(alpha = if (isDarkTheme) 0.18f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Login,
                                    contentDescription = null,
                                    tint = goldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = masterWorkflowName,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isAr) "دخول مباشر للمساحة الرئيسية" else "Enter master workspace",
                                fontFamily = PlusJakartaSans,
                                fontSize = 10.5.sp,
                                color = palette.inkSecondary,
                                maxLines = 2
                            )
                        }
                    }

                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenWorkflowsTab)
                            .testTag("grand_g_quick_open_workflows_btn"),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.sagePillBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Hub,
                                    contentDescription = null,
                                    tint = palette.sagePillText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Workflows",
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = if (isAr) "تصفح وإدارة ($totalCount) مساحة" else "Browse & manage ($totalCount)",
                                fontFamily = PlusJakartaSans,
                                fontSize = 10.5.sp,
                                color = palette.inkSecondary,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // 4. Safe Legacy Data Migration Card (Admin tool)
            item(key = "grand_g_migration_card") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = 14.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoveToInbox,
                                contentDescription = null,
                                tint = goldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "ترحيل البيانات السابقة بأمان"
                                    isFr -> "Migration sécurisée des anciennes données"
                                    else -> "Safe Legacy Data Migration"
                                },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = palette.inkPrimary
                            )
                        }
                        Text(
                            text = when {
                                isAr -> "ينسخ بيانات حسابك السابقة إلى مساحة Grand G الرئيسية دون حذف النسخة الأصلية أبداً."
                                isFr -> "Copie vos données vers l'espace principal sans supprimer la sauvegarde d'origine."
                                else -> "Copies your legacy account data into Grand G Master without deleting the original backup."
                            },
                            fontFamily = PlusJakartaSans,
                            fontSize = 11.5.sp,
                            color = palette.inkSecondary
                        )
                        migrationReport?.let { rep ->
                            Text(
                                text = if (rep.skippedAlreadyPopulated) {
                                    when {
                                        isAr -> "المساحة الرئيسية تحتوي على بيانات بالفعل — تم تخطي النسخ التلقائي."
                                        isFr -> "Déjà migré — copie ignorée."
                                        else -> "Master workspace already populated — skipped."
                                    }
                                } else {
                                    when {
                                        isAr -> "تم نسخ ${rep.individualsCopied} فرد، ${rep.strikeEventsCopied} حدث، ${rep.statesCopied} حالة."
                                        isFr -> "Copié: ${rep.individualsCopied} profils, ${rep.strikeEventsCopied} événements, ${rep.statesCopied} états."
                                        else -> "Copied ${rep.individualsCopied} profiles, ${rep.strikeEventsCopied} events, ${rep.statesCopied} states."
                                    }
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.verifiedEmerald
                            )
                        }
                        OutlinedButton(
                            onClick = onRunMigration,
                            enabled = !isBusy && hasUser,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("grand_g_run_migration_btn")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "فحص / نسخ البيانات السابقة"
                                    isFr -> "Vérifier / Copier les données"
                                    else -> "Check / Copy Legacy Data"
                                },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrandMasterStatTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = accent
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent.copy(alpha = 0.9f)
        )
    }
}
