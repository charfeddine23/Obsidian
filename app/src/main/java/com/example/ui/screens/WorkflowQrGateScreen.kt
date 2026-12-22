package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.GoogleAuthOutcome
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.WorkflowSessionManager
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.PlusJakartaSans
import com.example.util.QrCodeHelper
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun WorkflowQrGateScreen(
    currentLang: String,
    isDarkTheme: Boolean,
    errorBanner: String? = null,
    notAdminDialogMessage: String? = null,
    onDismissNotAdminDialog: () -> Unit = {},
    onClearError: () -> Unit = {},
    onCodeAccepted: (String) -> Unit,
    onAdminAuthenticated: (FirebaseUser) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull() }
    val scope = rememberCoroutineScope()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val sessionState by WorkflowSessionManager.state.collectAsStateWithLifecycle()

    LaunchedEffect(context) {
        WorkflowSessionManager.ensureLoaded(context)
    }

    var manualCode by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var isScanningActive by remember { mutableStateOf(false) }
    var showAdminLoginDialog by remember { mutableStateOf(false) }
    var isAdminSigningIn by remember { mutableStateOf(false) }
    var adminDialogError by remember { mutableStateOf<String?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cyanAccent = Color(0xFF2DD4BF)
    val goldAccent = Color(0xFFF59E0B)
    val bgBrush = remember(isDarkTheme) {
        if (isDarkTheme) {
            Brush.verticalGradient(listOf(Color(0xFF06090E), Color(0xFF0B111A), Color(0xFF06080D)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFF3F6FA), Color(0xFFE9EFF6), Color(0xFFF6F8FB)))
        }
    }
    val inkPrimary = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inkSecondary = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
    val cardBg = if (isDarkTheme) Color(0xE60F1722) else Color(0xFFFFFFFF)
    val cardBorder = if (isDarkTheme) Color(0xFF1F2D3D) else Color(0xFFE2E8F0)

    fun submitCode(raw: String) {
        onClearError()
        val now = System.currentTimeMillis()
        if (sessionState.lockedUntilMillis > now) {
            val sec = sessionState.remainingLockoutSeconds(now)
            localError = when {
                isAr -> "محاولات خاطئة كثيرة. انتظر $sec ثانية ثم حاول مجدداً."
                isFr -> "Trop de tentatives. Réessayez dans ${sec}s."
                else -> "Too many invalid attempts. Wait ${sec}s and retry."
            }
            return
        }
        val normalized = GrandGConstants.normalizeAccessCode(raw)
        if (!GrandGConstants.isValidCodeFormat(normalized)) {
            val updated = WorkflowSessionManager.recordFailedGateAttempt(context)
            localError = if (updated.isGateLockedOut) {
                when {
                    isAr -> "تم إيقاف المحاولات مؤقتاً لمدة دقيقة."
                    isFr -> "Tentatives bloquées pendant 1 minute."
                    else -> "Attempts temporarily locked for 1 minute."
                }
            } else {
                when {
                    isAr -> "صيغة الكود غير صحيحة. يجب أن تكون مثل: XXXX-XXXX-XXXX-XXXX-XXXX"
                    isFr -> "Format invalide : XXXX-XXXX-XXXX-XXXX-XXXX"
                    else -> "Invalid code format. Expected XXXX-XXXX-XXXX-XXXX-XXXX"
                }
            }
            return
        }
        localError = null
        isScanningActive = false
        WorkflowSessionManager.setPendingInviteCode(context, normalized)
        onCodeAccepted(normalized)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            isScanningActive = true
            localError = null
        } else {
            localError = when {
                isAr -> "تم رفض إذن الكاميرا. يمكنك اختيار صورة الرمز أو إدخال الكود يدوياً."
                isFr -> "Caméra refusée. Importez une image QR ou saisissez le code."
                else -> "Camera permission denied. Pick a QR image or type the code manually."
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    QrCodeHelper.decodeQrFromUri(context, uri)
                }
                if (decoded.isNullOrBlank()) {
                    localError = when {
                        isAr -> "لم يتم العثور على رمز QR صالح داخل الصورة."
                        isFr -> "Aucun QR code valide trouvé dans cette image."
                        else -> "No valid QR code found in the selected image."
                    }
                } else {
                    manualCode = GrandGConstants.normalizeAccessCode(decoded)
                    submitCode(decoded)
                }
            }
        }
    }

    val activeError = localError ?: errorBanner

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .testTag("workflow_qr_gate_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Neutral sealed gateway badge
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(cyanAccent.copy(alpha = 0.12f))
                    .border(1.5.dp, cyanAccent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = cyanAccent,
                    modifier = Modifier.size(34.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "بوابة التحقق المطلوبة"
                        isFr -> "Accès sécurisé par QR"
                        else -> "Access Verification Required"
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = inkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when {
                        isAr -> "امسح رمز الاستجابة السريعة الخاص بمساحة العمل أو أدخل الكود للمتابعة."
                        isFr -> "Scannez le QR code du workflow ou saisissez votre code pour continuer."
                        else -> "Scan your workspace QR code or enter your access code to continue."
                    },
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    color = inkSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Scanner / Action card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isScanningActive && hasCameraPermission && !isRobolectricRuntime()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(2.dp, cyanAccent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    ) {
                        QrCameraPreviewScanner(
                            modifier = Modifier.fillMaxSize(),
                            onQrDetected = { raw ->
                                manualCode = GrandGConstants.normalizeAccessCode(raw)
                                submitCode(raw)
                            }
                        )
                        IconButton(
                            onClick = { isScanningActive = false },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Stop camera",
                                tint = Color.White
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            if (hasCameraPermission) {
                                isScanningActive = true
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cyanAccent,
                            contentColor = Color(0xFF042220)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("qr_gate_scan_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "  مسح رمز QR بالكاميرا"
                                isFr -> "  Scanner le QR code"
                                else -> "  Scan QR Code"
                            },
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            fontSize = 14.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("qr_gate_pick_image_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "  اختيار صورة QR من الجهاز"
                            isFr -> "  Importer une image QR"
                            else -> "  Pick QR Image"
                        },
                        color = inkPrimary,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }

                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { incoming ->
                        manualCode = GrandGConstants.normalizeAccessCode(incoming)
                        localError = null
                    },
                    label = {
                        Text(
                            text = when {
                                isAr -> "أو أدخل الكود يدوياً"
                                isFr -> "Ou saisir le code"
                                else -> "Or enter code manually"
                            },
                            fontFamily = PlusJakartaSans,
                            fontSize = 12.sp
                        )
                    },
                    placeholder = {
                        Text(
                            text = "HDJD-ZOEJ-DKHF-DKKF-DLSJ",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = cyanAccent
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitCode(manualCode) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cyanAccent,
                        unfocusedBorderColor = cardBorder,
                        focusedTextColor = inkPrimary,
                        unfocusedTextColor = inkPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_gate_code_input")
                )

                if (!activeError.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFDC2626).copy(alpha = 0.14f))
                            .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeError,
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = if (isDarkTheme) Color(0xFFFCA5A5) else Color(0xFF991B1B),
                            modifier = Modifier.testTag("qr_gate_error_text")
                        )
                    }
                }

                Button(
                    onClick = { submitCode(manualCode) },
                    enabled = manualCode.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("qr_gate_continue_btn")
                ) {
                    Text(
                        text = when {
                            isAr -> "التحقق والمتابعة"
                            isFr -> "Vérifier et continuer"
                            else -> "Verify & Continue"
                        },
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            // Discreet Admin Sign-In trigger placed underneath the QR Gate
            TextButton(
                onClick = {
                    adminDialogError = null
                    showAdminLoginDialog = true
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("admin_login_gate_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = goldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        isAr -> "  الدخول كـ Admin"
                        isFr -> "  Connexion Admin"
                        else -> "  Sign in as Admin"
                    },
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = goldAccent
                )
            }
        }
    }

    if (showAdminLoginDialog) {
        Dialog(
            onDismissRequest = { if (!isAdminSigningIn) showAdminLoginDialog = false }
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
                            text = adminDialogError.orEmpty(),
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = Color(0xFFF87171),
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = {
                            if (activity == null || isAdminSigningIn) return@Button
                            isAdminSigningIn = true
                            adminDialogError = null
                            scope.launch {
                                try {
                                    when (val out = GoogleAuthManager.signInWithGoogle(activity, currentLang)) {
                                        is GoogleAuthOutcome.Success -> {
                                            showAdminLoginDialog = false
                                            onAdminAuthenticated(out.user)
                                        }
                                        is GoogleAuthOutcome.Cancelled,
                                        GoogleAuthOutcome.NoSavedCredential -> Unit
                                        is GoogleAuthOutcome.Error -> adminDialogError = out.message
                                    }
                                } finally {
                                    isAdminSigningIn = false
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
                        onClick = { showAdminLoginDialog = false },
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

    if (!notAdminDialogMessage.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismissNotAdminDialog,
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
                    text = notAdminDialogMessage,
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissNotAdminDialog,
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
}

@Composable
private fun QrCameraPreviewScanner(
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
