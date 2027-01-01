package com.example.ui.screens

import android.app.Activity
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.GoogleAuthOutcome
import com.example.ui.theme.PlusJakartaSans
import com.example.util.QrCodeHelper
import com.google.firebase.auth.FirebaseUser
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun WorkflowAdminLoginDialog(
    activity: Activity?,
    scope: CoroutineScope,
    currentLang: String,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    goldAccent: Color,
    inkPrimary: Color,
    inkSecondary: Color,
    isAdminSigningIn: Boolean,
    adminDialogError: String?,
    onSigningInChanged: (Boolean) -> Unit,
    onErrorChanged: (String?) -> Unit,
    onDismiss: () -> Unit,
    onAdminAuthenticated: (FirebaseUser) -> Unit
) {
    Dialog(
        onDismissRequest = { if (!isAdminSigningIn) onDismiss() }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_login_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF0E1319) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, goldAccent.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(goldAccent.copy(alpha = 0.14f))
                        .border(1.dp, goldAccent.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = goldAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = when {
                        isAr -> "دخول المدير الأعلى (Grand G)"
                        isFr -> "Connexion Super Admin (Grand G)"
                        else -> "Grand G Admin Sign-In"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = inkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when {
                        isAr -> "هذا المدخل مخصّص لحساب المدير الأعلى المعتمد فقط عبر Google."
                        isFr -> "Accès réservé exclusivement au compte Super Admin vérifié."
                        else -> "Restricted exclusively to the verified Grand G Google account."
                    },
                    fontSize = 12.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = inkSecondary,
                    textAlign = TextAlign.Center
                )

                if (!adminDialogError.isNullOrBlank()) {
                    Text(
                        text = adminDialogError,
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        color = Color(0xFFF87171),
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        if (activity == null || isAdminSigningIn) return@Button
                        onSigningInChanged(true)
                        onErrorChanged(null)
                        scope.launch {
                            try {
                                when (val out = GoogleAuthManager.signInWithGoogle(activity, currentLang)) {
                                    is GoogleAuthOutcome.Success -> {
                                        onDismiss()
                                        onAdminAuthenticated(out.user)
                                    }
                                    is GoogleAuthOutcome.Cancelled,
                                    GoogleAuthOutcome.NoSavedCredential -> Unit
                                    is GoogleAuthOutcome.Error -> onErrorChanged(out.message)
                                }
                            } finally {
                                onSigningInChanged(false)
                            }
                        }
                    },
                    enabled = !isAdminSigningIn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldAccent,
                        contentColor = Color(0xFF1A1204)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_google_signin_btn")
                ) {
                    if (isAdminSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF1A1204)
                        )
                    } else {
                        Text(
                            text = when {
                                isAr -> "المتابعة بحساب Google"
                                isFr -> "Continuer avec Google"
                                else -> "Continue with Google"
                            },
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            fontSize = 14.sp
                        )
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    enabled = !isAdminSigningIn,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = when {
                            isAr -> "إلغاء"
                            isFr -> "Annuler"
                            else -> "Cancel"
                        },
                        fontFamily = PlusJakartaSans,
                        color = inkSecondary
                    )
                }
            }
        }
    }
}

@Composable
internal fun WorkflowNotAdminDialog(
    message: String,
    isAr: Boolean,
    isFr: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("not_admin_dialog"),
        title = {
            Text(
                text = when {
                    isAr -> "أنت لست Admin"
                    isFr -> "Accès refusé"
                    else -> "Not an Admin"
                },
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                fontFamily = PlusJakartaSans,
                fontSize = 13.5.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("not_admin_dismiss_btn")
            ) {
                Text(
                    text = when {
                        isAr -> "العودة لمسح الكود"
                        isFr -> "Retour au scan QR"
                        else -> "Back to QR Gate"
                    },
                    fontFamily = PlusJakartaSans
                )
            }
        }
    )
}

@Composable
internal fun QrCameraPreviewScanner(
    modifier: Modifier = Modifier,
    onQrDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val handled = remember { AtomicBoolean(false) }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { ia ->
                            ia.setAnalyzer(executor) { image: ImageProxy ->
                                try {
                                    if (!handled.get()) {
                                        val plane = image.planes.firstOrNull()
                                        if (plane != null) {
                                            val buf = plane.buffer
                                            val bytes = ByteArray(buf.remaining())
                                            buf.get(bytes)
                                            val text = QrCodeHelper.decodeQrFromYPlane(
                                                yBytes = bytes,
                                                width = image.width,
                                                height = image.height,
                                                rowStride = plane.rowStride
                                            )
                                            if (!text.isNullOrBlank() && handled.compareAndSet(false, true)) {
                                                ContextCompat.getMainExecutor(context).execute {
                                                    onQrDetected(text)
                                                }
                                            }
                                        }
                                    }
                                } finally {
                                    image.close()
                                }
                            }
                        }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                }.onFailure {
                    Log.w("QrCameraScanner", "CameraX bind failed", it)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}
