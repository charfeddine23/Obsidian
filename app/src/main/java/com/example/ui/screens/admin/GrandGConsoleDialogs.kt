package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.workflow.WorkflowMemberSummary
import com.example.data.workflow.WorkflowSummary
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun GrandMasterDeniedState(
    isAr: Boolean,
    isFr: Boolean,
    palette: EditorialProfilePalette,
    onNavigateBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = palette.crimsonAccent,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = when {
                isAr -> "أنت لست Admin"
                isFr -> "Accès administrateur refusé"
                else -> "Admin Access Denied"
            },
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = palette.inkPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onNavigateBack,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(if (isAr) "رجوع" else "Back")
        }
    }
}

@Composable
internal fun GrandMasterMembersDialog(
    workflow: WorkflowSummary,
    membersList: List<WorkflowMemberSummary>,
    isLoadingMembers: Boolean,
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    onDismiss: () -> Unit,
    onRemoveMember: (WorkflowMemberSummary) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .testTag("grand_g_members_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF10151C) else Color.White
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) "أعضاء: ${workflow.name}" else "Members: ${workflow.name}",
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.inkSecondary)
                    }
                }

                if (isLoadingMembers) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = goldPrimary)
                    }
                } else if (membersList.isEmpty()) {
                    Text(
                        text = if (isAr) "لا يوجد أعضاء في هذه المساحة بعد." else "No members yet.",
                        fontFamily = PlusJakartaSans,
                        fontSize = 13.sp,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(membersList, key = { it.userId }) { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.softSurface)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.displayName.ifBlank { member.email.ifBlank { member.userId } },
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = palette.inkPrimary
                                    )
                                    if (member.email.isNotBlank()) {
                                        Text(
                                            text = member.email,
                                            fontFamily = PlusJakartaSans,
                                            fontSize = 11.sp,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                                if (member.role != "grand_g" && !workflow.isMaster) {
                                    IconButton(
                                        onClick = { onRemoveMember(member) },
                                        modifier = Modifier.testTag("grand_g_remove_member_${member.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PersonRemove,
                                            contentDescription = if (isAr) "إزالة العضو" else "Remove Member",
                                            tint = palette.crimsonAccent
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
}

@Composable
internal fun CreateWorkflowDialog(
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldSoft: Color,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("grand_g_create_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF10151C) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, goldSoft.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "إنشاء مساحة عمل جديدة"
                        isFr -> "Nouveau workflow"
                        else -> "Create New Workflow"
                    },
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.inkPrimary
                )
                Text(
                    text = when {
                        isAr -> "سيتم توليد كود دخول فريد من 20 حرفاً ورمز QR جاهز للمشاركة تلقائياً."
                        isFr -> "Un code unique de 20 caractères et un QR code seront générés."
                        else -> "A unique 20-character access code and shareable QR code will be generated automatically."
                    },
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = palette.inkSecondary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 120) name = it },
                    singleLine = true,
                    label = { Text(if (isAr) "اسم مساحة العمل" else "Workflow Name") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldSoft,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grand_g_new_wf_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 500) description = it },
                    maxLines = 3,
                    label = { Text(if (isAr) "وصف مختصر (اختياري)" else "Description (optional)") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldSoft,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grand_g_new_wf_desc_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text(if (isAr) "إلغاء" else "Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(name.trim(), description.trim()) },
                        enabled = !isBusy && name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = goldSoft,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("grand_g_confirm_create_btn")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF1A1204)
                            )
                        } else {
                            Text(
                                text = if (isAr) "إنشاء وتوليد الرمز" else "Create & Generate",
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

@Composable
internal fun RenameWorkflowDialog(
    workflow: WorkflowSummary,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldSoft: Color,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRename: (newName: String) -> Unit
) {
    var name by remember(workflow.workflowId, workflow.name) { mutableStateOf(workflow.name) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("grand_g_rename_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF10151C) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, goldSoft.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "تغيير اسم مساحة العمل"
                        isFr -> "Renommer le workflow"
                        else -> "Rename Workflow"
                    },
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.inkPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 120) name = it },
                    singleLine = true,
                    label = {
                        Text(
                            when {
                                isAr -> "الاسم الجديد"
                                isFr -> "Nouveau nom"
                                else -> "New Name"
                            }
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldSoft,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grand_g_rename_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text(if (isAr) "إلغاء" else "Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onRename(name.trim()) },
                        enabled = !isBusy && name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = goldSoft,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("grand_g_confirm_rename_btn")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF1A1204)
                            )
                        } else {
                            Text(
                                text = if (isAr) "حفظ الاسم" else "Save Name",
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
