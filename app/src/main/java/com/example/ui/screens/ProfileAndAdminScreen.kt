package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ImageUtils
import com.example.data.AdminNotification
import com.example.data.AppConstants
import com.example.data.OrderStatus
import com.example.data.PaymentConfig
import com.example.data.PaymentOrder
import com.example.data.PlanTier
import com.example.data.UserProfile
import com.example.ui.theme.AmethystPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PlatinumPrimary
import com.example.ui.theme.PlotPlanAccentTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@Composable
fun ProfileAndAdminScreen(
    profile: UserProfile?,
    userEmail: String,
    isCreatorAdmin: Boolean,
    paymentConfig: PaymentConfig,
    adminOrders: List<PaymentOrder>,
    adminNotifications: List<AdminNotification>,
    onSaveProfile: (String, String, String, String) -> Unit,
    onSavePaymentConfig: (String, String, String, String, String) -> Unit,
    onUpdateOrderStatus: (PaymentOrder, OrderStatus, String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSignOut: () -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeTier = PlanTier.fromRaw(profile?.activeTier)

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "Student") }
    var handle by remember(profile?.handle) { mutableStateOf(profile?.handle ?: "student") }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var selectedTheme by remember(profile?.selectedTheme) { mutableStateOf(profile?.selectedTheme ?: "EMERALD_CYBER") }

    // Creator Admin states
    var upiPhone by remember(paymentConfig.upiPhone) { mutableStateOf(paymentConfig.upiPhone.ifBlank { AppConstants.DEFAULT_UPI_PHONE }) }
    var upiId by remember(paymentConfig.upiId) { mutableStateOf(paymentConfig.upiId) }
    var merchantName by remember(paymentConfig.merchantName) { mutableStateOf(paymentConfig.merchantName.ifBlank { AppConstants.DEFAULT_MERCHANT_NAME }) }
    var qrBase64 by remember(paymentConfig.qrImageBase64) { mutableStateOf(paymentConfig.qrImageBase64) }
    var irlDelivery by remember(paymentConfig.irlDeliveryText) { mutableStateOf(paymentConfig.irlDeliveryText.ifBlank { AppConstants.DEFAULT_IRL_DELIVERY_TEXT }) }
    var isPickingQr by remember { mutableStateOf(false) }

    var previewOrder by remember { mutableStateOf<PaymentOrder?>(null) }

    val qrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isPickingQr = true
            scope.launch {
                ImageUtils.encodeUriToBase64(context, uri, maxDimension = 560, maxBase64Length = 350_000)
                    .onSuccess { qrBase64 = it }
                    .onFailure { onError(it.message ?: "Failed to load QR image.") }
                isPickingQr = false
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(isCreatorAdmin) {
        if (isCreatorAdmin && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val unreadCount = adminNotifications.count { !it.read }
    val qrBitmap = remember(qrBase64) { ImageUtils.decodeBase64ToBitmap(qrBase64) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Account Header
            item {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Profile & Themes", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                Text(userEmail, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    activeTier.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = handle,
                            onValueChange = { handle = it },
                            label = { Text("@handle") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("Bio (shown on public streak card)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Theme Customization
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Accent Theme", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlotPlanAccentTheme.entries.forEach { theme ->
                                val unlocked = activeTier.includesTheme(theme)
                                val isSel = selectedTheme == theme.name
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        if (unlocked) selectedTheme = theme.name
                                        else onError("Upgrade to ${theme.requiredTier} to unlock ${theme.displayName}.")
                                    },
                                    label = {
                                        Text(
                                            text = if (unlocked) theme.displayName.substringBefore(" ") else "🔒 ${theme.displayName.substringBefore(" ")}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { onSaveProfile(displayName, handle, bio, selectedTheme) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = ObsidianBg),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button")
                        ) {
                            Text("Save Profile", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // CREATOR ADMIN PANEL (Verified Creator Email Only)
            if (isCreatorAdmin) {
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.2.dp, AmethystPrimary.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = AmethystPrimary, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Creator Payment Controls", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                }
                                if (unreadCount > 0) {
                                    Surface(color = ErrorRose, shape = RoundedCornerShape(99.dp)) {
                                        Text(
                                            "$unreadCount NEW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ObsidianBg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                "Changes apply immediately for all buyers on the Plans & IRL checkout screen.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            OutlinedTextField(
                                value = upiPhone,
                                onValueChange = { upiPhone = it },
                                label = { Text("UPI Phone Number") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_upi_phone_input")
                            )
                            OutlinedTextField(
                                value = upiId,
                                onValueChange = { upiId = it },
                                label = { Text("UPI ID / VPA (optional, e.g. 9899999228@ybl)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = merchantName,
                                onValueChange = { merchantName = it },
                                label = { Text("Payee Display Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = irlDelivery,
                                onValueChange = { irlDelivery = it },
                                label = { Text("IRL Delivery Notice") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // QR Code Picker
                            Surface(
                                color = ObsidianBg,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, ObsidianOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = "Current Payment QR",
                                            modifier = Modifier
                                                .size(160.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White)
                                                .padding(6.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(48.dp))
                                        Text("No custom QR uploaded yet", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            enabled = !isPickingQr,
                                            modifier = Modifier.height(48.dp).testTag("admin_upload_qr_button")
                                        ) {
                                            if (isPickingQr) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            else {
                                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (qrBase64.isNotBlank()) "Replace QR" else "Upload QR")
                                            }
                                        }
                                        if (qrBase64.isNotBlank()) {
                                            TextButton(
                                                onClick = { qrBase64 = "" },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text("Clear", color = ErrorRose)
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onSavePaymentConfig(upiPhone, upiId, merchantName, qrBase64, irlDelivery)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AmethystPrimary, contentColor = ObsidianBg),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_payment_config_button")
                            ) {
                                Text("Save Payment QR & Phone", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Creator Order Notifications
                if (adminNotifications.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Order Alerts ($unreadCount unread)", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        }
                    }
                    items(adminNotifications.take(10), key = { it.id }) { notif ->
                        Surface(
                            color = if (notif.read) ObsidianSurface else WarningAmber.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (notif.read) ObsidianOutline else WarningAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(notif.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                if (!notif.read) {
                                    TextButton(onClick = { onMarkNotificationRead(notif.id) }) {
                                        Text("Mark Read", color = WarningAmber)
                                    }
                                }
                            }
                        }
                    }
                }

                // Creator Incoming Orders Verification Queue
                item {
                    Text("Incoming Orders (${adminOrders.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                if (adminOrders.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "No orders yet. You will be notified immediately whenever a student buys a paid tier or the ₹79 IRL Planner.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(adminOrders, key = { it.id }) { order ->
                        AdminOrderCard(order = order, onInspect = { previewOrder = order })
                    }
                }
            } else {
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Creator Admin Panel is securely restricted to the verified PlotPlan owner account (${AppConstants.CREATOR_ADMIN_EMAIL}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = ErrorRose, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", color = ErrorRose)
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    previewOrder?.let { order ->
        AdminOrderVerifyDialog(
            order = order,
            onDismiss = { previewOrder = null },
            onUpdate = { newStatus, note ->
                onUpdateOrderStatus(order, newStatus, note)
                previewOrder = null
            }
        )
    }
}

@Composable
private fun AdminOrderCard(order: PaymentOrder, onInspect: () -> Unit) {
    val status = OrderStatus.fromRaw(order.status)
    val badgeColor = when (status) {
        OrderStatus.PENDING_VERIFICATION -> WarningAmber
        OrderStatus.CONFIRMED -> EmeraldPrimary
        OrderStatus.DISPATCHED -> CyanSecondary
        OrderStatus.DELIVERED -> EmeraldPrimary
        OrderStatus.REJECTED -> ErrorRose
    }
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${order.buyerName} • ${order.itemName}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("₹${order.amountInr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
            }
            Text("${order.buyerEmail} • ${status.label}", style = MaterialTheme.typography.labelSmall, color = badgeColor)
            if (order.itemType == "IRL_PLANNER") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${order.shippingName}, ${order.shippingPhone} — ${order.shippingAddress} (${order.shippingPincode})", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            Text("Tap to view payment screenshot & update status →", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}

@Composable
private fun AdminOrderVerifyDialog(
    order: PaymentOrder,
    onDismiss: () -> Unit,
    onUpdate: (OrderStatus, String) -> Unit
) {
    val bitmap = remember(order.screenshotBase64) { ImageUtils.decodeBase64ToBitmap(order.screenshotBase64) }
    var note by remember { mutableStateOf(order.adminNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Verify Payment", color = Color.White)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${order.buyerName} (${order.buyerEmail})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("${order.itemName} • ₹${order.amountInr} • UPI: ${order.upiPhoneUsed}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                if (order.utrReference.isNotBlank()) {
                    Text("UTR Ref: ${order.utrReference}", style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                }
                if (order.itemType == "IRL_PLANNER") {
                    Text(
                        "Ship to: ${order.shippingName}, ${order.shippingPhone}\n${order.shippingAddress} - ${order.shippingPincode}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Buyer payment proof screenshot",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text("Screenshot preview unavailable.", color = ErrorRose)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note to buyer (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = ObsidianOutline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onUpdate(OrderStatus.CONFIRMED, note) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Confirm")
                    }
                    OutlinedButton(
                        onClick = { onUpdate(OrderStatus.REJECTED, note) },
                        border = BorderStroke(1.dp, ErrorRose),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Reject", color = ErrorRose)
                    }
                }
                if (order.itemType == "IRL_PLANNER") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onUpdate(OrderStatus.DISPATCHED, note) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Dispatched", color = CyanSecondary)
                        }
                        OutlinedButton(
                            onClick = { onUpdate(OrderStatus.DELIVERED, note) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Delivered", color = EmeraldPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}
