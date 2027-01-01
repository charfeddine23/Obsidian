package com.example.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.data.workflow.WorkflowMemberSummary
import com.example.data.workflow.WorkflowSummary
import com.example.ui.components.WorkflowQrDialog
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun GrandMasterActionDialogsHost(
    showCreateDialog: Boolean,
    qrPreviewWorkflow: WorkflowSummary?,
    membersDialogWorkflow: WorkflowSummary?,
    membersList: List<WorkflowMemberSummary>,
    isLoadingMembers: Boolean,
    pendingRegenWorkflow: WorkflowSummary?,
    pendingRegenUnlink: Boolean,
    pendingDeleteWorkflow: WorkflowSummary?,
    pendingRenameWorkflow: WorkflowSummary?,
    currentLang: String,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    goldSoft: Color,
    isBusy: Boolean,
    onDismissCreate: () -> Unit,
    onCreateWorkflow: (name: String, description: String) -> Unit,
    onDismissQr: () -> Unit,
    onDismissMembers: () -> Unit,
    onRemoveMember: (WorkflowSummary, WorkflowMemberSummary) -> Unit,
    onDismissRegen: () -> Unit,
    onConfirmRegen: (WorkflowSummary, Boolean) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: (WorkflowSummary) -> Unit,
    onDismissRename: () -> Unit,
    onConfirmRename: (WorkflowSummary, String) -> Unit
) {
    if (showCreateDialog) {
        CreateWorkflowDialog(
            isAr = isAr,
            isFr = isFr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            goldSoft = goldSoft,
            isBusy = isBusy,
            onDismiss = onDismissCreate,
            onCreate = onCreateWorkflow
        )
    }

    qrPreviewWorkflow?.let { wf ->
        WorkflowQrDialog(
            workflow = wf,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onDismiss = onDismissQr
        )
    }

    membersDialogWorkflow?.let { wf ->
        GrandMasterMembersDialog(
            workflow = wf,
            membersList = membersList,
            isLoadingMembers = isLoadingMembers,
            isAr = isAr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            goldPrimary = goldPrimary,
            onDismiss = onDismissMembers,
            onRemoveMember = { member -> onRemoveMember(wf, member) }
        )
    }

    pendingRegenWorkflow?.let { wf ->
        AlertDialog(
            onDismissRequest = onDismissRegen,
            title = {
                Text(
                    text = if (pendingRegenUnlink) {
                        if (isAr) "فك ربط الحساب وتوليد كود جديد؟" else "Unlink Account & Regenerate Code?"
                    } else {
                        if (isAr) "إعادة توليد الكود؟" else "Regenerate Access Code?"
                    },
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (pendingRegenUnlink) {
                        if (isAr) {
                            "سيتم فك ربط حساب Google الحالي وإبطال الكود القديم نهائياً وتوليد كود ورمز QR جديد غير مرتبط لأي حساب لمساحة \"${wf.name}\"."
                        } else {
                            "The current Google account will be unlinked, the old code revoked, and a fresh unclaimed code generated for \"${wf.name}\"."
                        }
                    } else if (isAr) {
                        "سيتم إبطال الكود القديم نهائياً وإصدار كود ورمز QR جديد لمساحة \"${wf.name}\"."
                    } else {
                        "The old code will be permanently revoked and replaced with a new QR code for \"${wf.name}\"."
                    },
                    fontFamily = PlusJakartaSans
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmRegen(wf, pendingRegenUnlink) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldSoft,
                        contentColor = Color(0xFF1A1204)
                    )
                ) {
                    Text(
                        if (pendingRegenUnlink) {
                            if (isAr) "فك الربط وتوليد" else "Unlink & Generate"
                        } else {
                            if (isAr) "توليد جديد" else "Regenerate"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRegen) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
    }

    pendingDeleteWorkflow?.let { wf ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = {
                Text(
                    text = if (isAr) "حذف مساحة العمل نهائياً؟" else "Delete Workflow?",
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = palette.crimsonAccent
                )
            },
            text = {
                Text(
                    text = if (isAr) {
                        "سيتم حذف مساحة العمل \"${wf.name}\" وكود الدخول وحساب الارتباط وإيقاف الوصول فوراً. (لا يطلع الأدمن على السجلات الداخلية الخاصة بها ولا يحذفها مباشرة)."
                    } else {
                        "This deletes \"${wf.name}\", revokes its access code, and removes its linked account record immediately. (Its private internal records are never read or directly deleted by Admin)."
                    },
                    fontFamily = PlusJakartaSans
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmDelete(wf) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.crimsonAccent,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isAr) "حذف نهائي" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
    }

    pendingRenameWorkflow?.let { wf ->
        RenameWorkflowDialog(
            workflow = wf,
            isAr = isAr,
            isFr = isFr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            goldSoft = goldSoft,
            isBusy = isBusy,
            onDismiss = onDismissRename,
            onRename = { newName -> onConfirmRename(wf, newName) }
        )
    }
}
