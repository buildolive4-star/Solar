package com.example.ui.inquiry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.IndiaCities
import com.example.data.model.InquiryStatus
import com.example.data.model.PlantCategory
import com.example.data.model.RoofType
import com.example.data.model.SolarInquiry
import com.example.data.model.UiState
import com.example.domain.SolarEngine
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CrispDivider
import com.example.ui.theme.DaylightBackground
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SavingsGreen
import com.example.ui.theme.SavingsGreenSoft
import com.example.ui.theme.SkyBluePrimary
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SoftCloudSurface
import com.example.ui.theme.SolarOrange
import com.example.ui.theme.SolarOrangeBorder
import com.example.ui.theme.SolarWarmSoft
import com.example.viewmodel.HelioGridViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun InquiryScreen(
    viewModel: HelioGridViewModel,
    onOpenIn3D: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inquiriesState by viewModel.inquiriesState.collectAsStateWithLifecycle()
    val inquiryCount = (inquiriesState as? UiState.Success)?.data?.size ?: 0

    var activeSegment by remember { mutableIntStateOf(0) } // 0 = New Inquiry, 1 = All Inquiries

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DaylightBackground)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Column {
            Text("Solar Inquiry", style = MaterialTheme.typography.headlineSmall, color = InkDark)
            Text(
                text = "Take customer details, auto-size kW & design in 3D",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }

        // 2-Tab Clean Segmented Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SoftCloudSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("New Inquiry", "Saved Inquiries ($inquiryCount)").forEachIndexed { idx, label ->
                val selected = activeSegment == idx
                Surface(
                    onClick = { activeSegment = idx },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) PureWhiteSurface else Color.Transparent,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("inquiry_segment_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) SolarOrange else InkBody,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (activeSegment == 0) {
            NewInquiryForm(
                onSubmit = { name, phone, city, bill, kw, cat, roof, addr, notes ->
                    viewModel.submitInquiry(
                        customerName = name,
                        phone = phone,
                        cityName = city,
                        monthlyBillInr = bill,
                        recommendedKw = kw,
                        category = cat,
                        roofType = roof,
                        address = addr,
                        notes = notes
                    ) {
                        activeSegment = 1
                    }
                }
            )
        } else {
            SavedInquiriesList(
                state = inquiriesState,
                onDesignIn3D = { inquiry ->
                    viewModel.loadInquiryInto3D(inquiry)
                    onOpenIn3D()
                },
                onAdvanceStatus = { inquiry ->
                    val nextIdx = (inquiry.status.ordinal + 1) % InquiryStatus.entries.size
                    viewModel.updateInquiryStatus(inquiry.id, InquiryStatus.entries[nextIdx])
                },
                onDelete = { viewModel.deleteInquiry(it) },
                onStartNew = { activeSegment = 0 }
            )
        }
    }
}

@Composable
private fun NewInquiryForm(
    onSubmit: (
        customerName: String,
        phone: String,
        cityName: String,
        monthlyBillInr: Double,
        recommendedKw: Double,
        category: PlantCategory,
        roofType: RoofType,
        address: String,
        notes: String
    ) -> Unit
) {
    var customerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("Jaipur") }
    var monthlyBill by remember { mutableFloatStateOf(4500f) }
    var category by remember { mutableStateOf(PlantCategory.RESIDENTIAL) }
    var roofType by remember { mutableStateOf(RoofType.FLAT_RCC) }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }

    // Smart India Solar Estimator from Monthly Electricity Bill
    val cityPreset = IndiaCities.byName(selectedCity)
    val estMonthlyUnits = monthlyBill / cityPreset.typicalTariffInr
    val recommendedKw = ceil((estMonthlyUnits / 120.0).coerceAtLeast(1.0)).coerceIn(1.0, 50.0)
    val estSubsidy = when (category) {
        PlantCategory.RESIDENTIAL -> when {
            recommendedKw < 2.0 -> 30000.0 * recommendedKw
            recommendedKw < 3.0 -> 60000.0
            else -> 78000.0
        }
        PlantCategory.HYBRID -> if (recommendedKw >= 3.0) 78000.0 else min(recommendedKw, 2.0) * 30000.0
        PlantCategory.COMMERCIAL -> recommendedKw * 1000.0 * 48.0 * 0.22
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Bill-to-Solar Auto Recommender Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SolarWarmSoft,
            border = BorderStroke(1.dp, SolarOrangeBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WbSunny, contentDescription = null, tint = SolarOrange, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Monthly Electricity Bill", style = MaterialTheme.typography.titleSmall, color = InkDark)
                    }
                    Text(
                        text = SolarEngine.formatInr(monthlyBill.toDouble()),
                        style = MaterialTheme.typography.titleMedium,
                        color = SolarOrange,
                        fontWeight = FontWeight.Bold
                    )
                }

                Slider(
                    value = monthlyBill,
                    onValueChange = { monthlyBill = (it / 500f).roundToInt() * 500f },
                    valueRange = 1000f..40000f,
                    colors = SliderDefaults.colors(
                        thumbColor = SolarOrange,
                        activeTrackColor = SolarOrange,
                        inactiveTrackColor = PureWhiteSurface
                    ),
                    modifier = Modifier.testTag("inquiry_bill_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = PureWhiteSurface) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recommended: ", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Text(
                                text = "${recommendedKw.roundToInt()} kW",
                                style = MaterialTheme.typography.labelLarge,
                                color = SkyBluePrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = SavingsGreenSoft) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (category == PlantCategory.COMMERCIAL) "Tax Save: " else "Subsidy: ",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                            Text(
                                text = SolarEngine.formatInr(estSubsidy),
                                style = MaterialTheme.typography.labelLarge,
                                color = SavingsGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Customer Details Form Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
            border = BorderStroke(1.dp, CrispDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Customer Details", style = MaterialTheme.typography.titleSmall, color = InkDark)

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; nameError = false },
                    label = { Text("Full Name *") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = InkMuted) },
                    isError = nameError,
                    supportingText = if (nameError) ({ Text("Please enter customer name") }) else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inquiry_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile / WhatsApp Number") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = InkMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inquiry_phone_input")
                )

                // Property Type
                Text("Property Type", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlantCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarWarmSoft,
                                selectedLabelColor = SolarOrange
                            )
                        )
                    }
                }

                // Roof Type
                Text("Roof Type", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoofType.entries.forEach { rt ->
                        FilterChip(
                            selected = roofType == rt,
                            onClick = { roofType = rt },
                            label = { Text(rt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkyBlueSoft,
                                selectedLabelColor = SkyBluePrimary
                            )
                        )
                    }
                }

                // City
                Text("City", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(IndiaCities.all) { city ->
                        FilterChip(
                            selected = selectedCity == city.name,
                            onClick = { selectedCity = city.name },
                            label = { Text(city.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkyBlueSoft,
                                selectedLabelColor = SkyBluePrimary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Area / Address (Optional)") },
                    leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = InkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Special Requirement (Optional)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (customerName.isBlank()) {
                            nameError = true
                            return@Button
                        }
                        onSubmit(
                            customerName,
                            phone,
                            selectedCity,
                            monthlyBill.toDouble(),
                            recommendedKw,
                            category,
                            roofType,
                            address,
                            notes
                        )
                        customerName = ""
                        phone = ""
                        address = ""
                        notes = ""
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarOrange,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_inquiry_button")
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Submit Solar Inquiry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SavedInquiriesList(
    state: UiState<List<SolarInquiry>>,
    onDesignIn3D: (SolarInquiry) -> Unit,
    onAdvanceStatus: (SolarInquiry) -> Unit,
    onDelete: (String) -> Unit,
    onStartNew: () -> Unit
) {
    when (state) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SolarOrange)
            }
        }

        is UiState.Error -> {
            Card(
                colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                border = BorderStroke(1.dp, CrispDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(state.message, color = AlertRed, modifier = Modifier.padding(16.dp))
            }
        }

        is UiState.Success -> {
            val inquiries = state.data
            if (inquiries.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
                    border = BorderStroke(1.dp, CrispDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No Inquiries Yet", style = MaterialTheme.typography.titleMedium, color = InkDark)
                        Text(
                            "Add a customer inquiry to calculate recommended kW and design their 3D rooftop in 1 tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onStartNew,
                            colors = ButtonDefaults.buttonColors(containerColor = SolarOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Create First Inquiry")
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(inquiries, key = { it.id }) { inquiry ->
                        InquiryCard(
                            inquiry = inquiry,
                            onDesignIn3D = { onDesignIn3D(inquiry) },
                            onAdvanceStatus = { onAdvanceStatus(inquiry) },
                            onDelete = { onDelete(inquiry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InquiryCard(
    inquiry: SolarInquiry,
    onDesignIn3D: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(inquiry.createdAtMillis) {
        if (inquiry.createdAtMillis > 0L) {
            SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(inquiry.createdAtMillis))
        } else "Today"
    }
    val statusBg = when (inquiry.status) {
        InquiryStatus.BOOKED -> SavingsGreenSoft
        InquiryStatus.QUOTED, InquiryStatus.VISIT_SCHEDULED -> SkyBlueSoft
        else -> SolarWarmSoft
    }
    val statusFg = when (inquiry.status) {
        InquiryStatus.BOOKED -> SavingsGreen
        InquiryStatus.QUOTED, InquiryStatus.VISIT_SCHEDULED -> SkyBluePrimary
        else -> SolarOrange
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteSurface),
        border = BorderStroke(1.dp, CrispDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inquiry_card_${inquiry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(inquiry.customerName, style = MaterialTheme.typography.titleMedium, color = InkDark)
                    Text(
                        text = listOf(inquiry.phone.ifBlank { "No phone" }, inquiry.cityName, dateStr).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Surface(
                    onClick = onAdvanceStatus,
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = statusFg, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = inquiry.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Key Solar Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = SoftCloudSurface) {
                    Text(
                        text = "${inquiry.recommendedKw.roundToInt()} kW ${inquiry.category.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkDark,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SoftCloudSurface) {
                    Text(
                        text = "Bill ${SolarEngine.formatInr(inquiry.monthlyBillInr)}/mo",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkBody,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SoftCloudSurface) {
                    Text(
                        text = inquiry.roofType.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = InkBody,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (inquiry.address.isNotBlank() || inquiry.notes.isNotBlank()) {
                Text(
                    text = listOf(inquiry.address, inquiry.notes).filter { it.isNotBlank() }.joinToString(" — "),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 2
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onDesignIn3D,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SolarOrange, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("inquiry_design_3d_${inquiry.id}")
                ) {
                    Icon(Icons.Filled.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Design in 3D", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onAdvanceStatus,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrispDivider),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Next Status", style = MaterialTheme.typography.labelMedium, color = InkDark)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete inquiry", tint = InkMuted)
                    }
                }
            }
        }
    }
}
