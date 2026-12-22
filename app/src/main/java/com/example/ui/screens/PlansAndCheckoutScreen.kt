package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ImageUtils
import com.example.data.AppConstants
import com.example.data.CheckoutItem
import com.example.data.OrderStatus
import com.example.data.PaymentConfig
import com.example.data.PaymentOrder
import com.example.data.PlanTier
import com.example.data.UiState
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
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@Composable
fun PlansAndCheckoutScreen(
    profile: UserProfile?,
    paymentConfig: PaymentConfig,
    myOrdersState: UiState<List<PaymentOrder>>,
    isSubmittingOrder: Boolean,
    onLinkIrlCode: (String) -> Unit,
    onSubmitOrder: (
        item: CheckoutItem,
        utr: String,
        screenshotBase64: String,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        shippingPincode: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onError: (String) -> Unit
) {
    val activeTier = PlanTier.fromRaw(profile?.activeTier)
    var selectedCheckoutItem by remember { mutableStateOf<CheckoutItem?>(null) }
    var irlCodeDraft by remember(profile?.irlNotebookCode) { mutableStateOf(profile?.irlNotebookCode.orEmpty()) }
    val orders = (myOrdersState as? UiState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner with tier crystals
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(155.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_tier_crystals),
                                contentDescription = "Amethyst, Platinum, and Emerald tiers",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, ObsidianSurface)
                                        )
                                    )
                            )
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "CURRENT: ${activeTier.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                            Text("Student-Friendly Plans", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Pay via UPI (${paymentConfig.upiPhone.ifBlank { AppConstants.DEFAULT_UPI_PHONE }}) or QR code and upload your payment screenshot for instant creator verification.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Tier Cards
            items(PlanTier.entries, key = { it.code }) { tier ->
                val accent = when (tier) {
                    PlanTier.FREE -> TextSecondary
                    PlanTier.AMETHYST -> AmethystPrimary
                    PlanTier.PLATINUM -> PlatinumPrimary
                    PlanTier.EMERALD -> EmeraldPrimary
                }
                val isCurrent = tier == activeTier

                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        width = if (isCurrent) 1.8.dp else 1.dp,
                        color = if (isCurrent) accent else accent.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tier.label, style = MaterialTheme.typography.titleLarge, color = accent)
                                Text(tier.tagline, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Text(
                                text = "₹${tier.priceInr}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        tier.perks.forEach { perk ->
                            Row(
                                modifier = Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(perk, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        if (isCurrent) {
                            Surface(
                                color = accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Active Plan", style = MaterialTheme.typography.labelLarge, color = accent)
                                }
                            }
                        } else if (tier != PlanTier.FREE) {
                            Button(
                                onClick = {
                                    selectedCheckoutItem = CheckoutItem(
                                        itemType = "TIER",
                                        itemCode = tier.code,
                                        itemName = "${tier.label} Plan",
                                        amountInr = tier.priceInr,
                                        subtitle = tier.tagline
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("buy_tier_${tier.code.lowercase()}")
                            ) {
                                Text("Buy ${tier.label} • ₹${tier.priceInr}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // IRL Planner Physical Notebook Section (₹79)
            item {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_irl_planner),
                                contentDescription = "PlotPlan IRL Pocket Notebook",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                color = EmeraldPrimary,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = "₹${AppConstants.IRL_PLANNER_PRICE_INR}",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ObsidianBg,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                color = ObsidianBg.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PHYSICAL COMPANION", style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("No Phone? Meet the IRL Planner", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(
                                "Digital Flexibility + Paper Focus. Log tasks during school/college hours, run quick daily check-ins offline, and link your notebook code inside the app.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Surface(
                                color = WarningAmber.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = paymentConfig.irlDeliveryText.ifBlank { AppConstants.DEFAULT_IRL_DELIVERY_TEXT },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningAmber
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    selectedCheckoutItem = CheckoutItem(
                                        itemType = "IRL_PLANNER",
                                        itemCode = "IRL_NOTEBOOK",
                                        itemName = "PlotPlan IRL Pocket Notebook",
                                        amountInr = AppConstants.IRL_PLANNER_PRICE_INR,
                                        subtitle = "Physical notebook • Delivered in 7–10 days after confirmation"
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("order_irl_planner_button")
                            ) {
                                Text("Order IRL Planner • ₹${AppConstants.IRL_PLANNER_PRICE_INR}", fontWeight = FontWeight.Bold)
                            }

                            // Sync code input
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = irlCodeDraft,
                                    onValueChange = { irlCodeDraft = it },
                                    label = { Text("Notebook sync code") },
                                    placeholder = { Text("e.g. PP-2026-041") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("irl_code_input")
                                )
                                OutlinedButton(
                                    onClick = { onLinkIrlCode(irlCodeDraft) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp).testTag("link_irl_code_button")
                                ) {
                                    Text("Sync")
                                }
                            }
                        }
                    }
                }
            }

            // My Orders & Verification Status
            item {
                Text("My Orders & Verifications", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            if (orders.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No orders submitted yet. Once you pay via UPI and upload a screenshot, track verification and 7–10 day IRL delivery status here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    BuyerOrderStatusCard(order)
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    selectedCheckoutItem?.let { item ->
        UpiCheckoutBottomSheet(
            item = item,
            paymentConfig = paymentConfig,
            defaultName = profile?.displayName.orEmpty(),
            isSubmitting = isSubmittingOrder,
            onDismiss = { selectedCheckoutItem = null },
            onSubmit = { utr, screenshotB64, shipName, shipPhone, shipAddr, shipPin ->
                onSubmitOrder(item, utr, screenshotB64, shipName, shipPhone, shipAddr, shipPin) {
                    selectedCheckoutItem = null
                }
            },
            onError = onError
        )
    }
}

@Composable
private fun BuyerOrderStatusCard(order: PaymentOrder) {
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
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(order.itemName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "₹${order.amountInr} • UPI: ${order.upiPhoneUsed}" +
                    if (order.utrReference.isNotBlank()) " • Ref: ${order.utrReference}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (order.itemType == "IRL_PLANNER") Icons.Rounded.LocalShipping else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(order.deliveryEtaText, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }
            if (order.adminNote.isNotBlank()) {
                Text("Note: ${order.adminNote}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpiCheckoutBottomSheet(
    item: CheckoutItem,
    paymentConfig: PaymentConfig,
    defaultName: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        utr: String,
        screenshotBase64: String,
        shipName: String,
        shipPhone: String,
        shipAddr: String,
        shipPin: String
    ) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val upiPhone = paymentConfig.upiPhone.ifBlank { AppConstants.DEFAULT_UPI_PHONE }
    val merchantName = paymentConfig.merchantName.ifBlank { AppConstants.DEFAULT_MERCHANT_NAME }
    val qrBitmap = remember(paymentConfig.qrImageBase64) {
        ImageUtils.decodeBase64ToBitmap(paymentConfig.qrImageBase64)
    }

    var utr by remember { mutableStateOf("") }
    var screenshotBase64 by remember { mutableStateOf("") }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var shipName by remember { mutableStateOf(defaultName) }
    var shipPhone by remember { mutableStateOf("") }
    var shipAddr by remember { mutableStateOf("") }
    var shipPin by remember { mutableStateOf("") }

    val screenshotBitmap = remember(screenshotBase64) {
        ImageUtils.decodeBase64ToBitmap(screenshotBase64)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingPhoto = true
            scope.launch {
                ImageUtils.encodeUriToBase64(context, uri, maxDimension = 680, maxBase64Length = 380_000)
                    .onSuccess { screenshotBase64 = it }
                    .onFailure { onError(it.message ?: "Could not load screenshot.") }
                isProcessingPhoto = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Complete UPI Payment", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(
                "${item.itemName} • ₹${item.amountInr}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // Creator Dynamic UPI Details + QR Card
            Surface(
                color = ObsidianSurfaceHigh,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Creator UPI QR Code",
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(6.dp),
                            contentScale = ContentScale.Fit
                        )
                        Text("Scan QR with GPay, PhonePe, or Paytm", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    } else {
                        Surface(
                            color = ObsidianBg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(34.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Pay via UPI Phone Number", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    Text("Creator can also upload a QR image anytime in Admin.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("UPI PHONE / PAYEE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = upiPhone,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldPrimary
                            )
                            if (paymentConfig.upiId.isNotBlank()) {
                                Text(paymentConfig.upiId, style = MaterialTheme.typography.labelSmall, color = CyanSecondary)
                            }
                            Text(merchantName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("UPI Number", upiPhone))
                                Toast.makeText(context, "Copied UPI number $upiPhone", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UPI number", tint = Color.White)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val pa = paymentConfig.upiId.ifBlank { upiPhone }
                            val uri = Uri.parse(
                                "upi://pay?pa=${Uri.encode(pa)}&pn=${Uri.encode(merchantName)}&am=${item.amountInr}&cu=INR&tn=${Uri.encode("PlotPlan ${item.itemName}")}"
                            )
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "No UPI app found. Pay to $upiPhone manually.", Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanSecondary),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = CyanSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open UPI App (₹${item.amountInr})", color = CyanSecondary)
                    }
                }
            }

            // IRL Planner Shipping Details
            if (item.itemType == "IRL_PLANNER") {
                Surface(
                    color = WarningAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            paymentConfig.irlDeliveryText.ifBlank { AppConstants.DEFAULT_IRL_DELIVERY_TEXT },
                            style = MaterialTheme.typography.labelSmall,
                            color = WarningAmber
                        )
                    }
                }
                OutlinedTextField(
                    value = shipName,
                    onValueChange = { shipName = it },
                    label = { Text("Recipient full name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("irl_ship_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = shipPhone,
                        onValueChange = { shipPhone = it },
                        label = { Text("Phone number") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("irl_ship_phone_input")
                    )
                    OutlinedTextField(
                        value = shipPin,
                        onValueChange = { shipPin = it },
                        label = { Text("Pincode") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("irl_ship_pin_input")
                    )
                }
                OutlinedTextField(
                    value = shipAddr,
                    onValueChange = { shipAddr = it },
                    label = { Text("Full delivery address") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("irl_ship_addr_input")
                )
            }

            OutlinedTextField(
                value = utr,
                onValueChange = { utr = it },
                label = { Text("UTR / Transaction ID (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("upi_utr_input")
            )

            // Mandatory Screenshot Verification Upload
            Surface(
                color = ObsidianBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (screenshotBase64.isNotBlank()) EmeraldPrimary else WarningAmber.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (screenshotBase64.isNotBlank()) EmeraldPrimary else WarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (screenshotBase64.isNotBlank()) "Screenshot attached for verification"
                            else "Upload Payment Screenshot (Required)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    if (screenshotBitmap != null) {
                        Image(
                            bitmap = screenshotBitmap.asImageBitmap(),
                            contentDescription = "Payment screenshot preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isProcessingPhoto,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_screenshot_button")
                    ) {
                        if (isProcessingPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (screenshotBase64.isNotBlank()) "Change Screenshot" else "Pick Payment Screenshot")
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (screenshotBase64.isBlank()) {
                        onError("Please upload a payment screenshot for verification before submitting.")
                        return@Button
                    }
                    onSubmit(utr, screenshotBase64, shipName, shipPhone, shipAddr, shipPin)
                },
                enabled = !isSubmitting && !isProcessingPhoto,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_payment_order_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ObsidianBg, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submitting…")
                } else {
                    Text("Submit for Verification", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
