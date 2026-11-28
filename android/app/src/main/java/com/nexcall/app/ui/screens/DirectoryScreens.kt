package com.nexcall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexcall.app.data.local.BusinessEntity
import com.nexcall.app.domain.model.BusinessCategory
import com.nexcall.app.domain.model.VerificationStatus
import com.nexcall.app.ui.components.SectionHeader
import com.nexcall.app.ui.components.formatTimestamp
import com.nexcall.app.ui.theme.NexcallAmber
import com.nexcall.app.ui.theme.NexcallEmerald

@Composable
fun DirectoryScreen(
    businesses: List<BusinessEntity>,
    onBack: () -> Unit,
    onSelectBusiness: (BusinessEntity) -> Unit,
    onSubmitBusiness: (
        tradeName: String,
        number: String,
        category: BusinessCategory,
        description: String,
        website: String,
        schedule: String
    ) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<BusinessCategory?>(null) }
    var showRegisterForm by remember { mutableStateOf(false) }

    val filtered = remember(businesses, search, selectedCategory) {
        businesses.filter { b ->
            val matchesCat = selectedCategory == null || b.category == selectedCategory?.code
            val matchesQuery = search.isBlank() ||
                b.tradeName.contains(search, ignoreCase = true) ||
                b.normalizedNumber.contains(search, ignoreCase = true) ||
                b.description.contains(search, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
                Text("Directorio empresarial", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = { showRegisterForm = !showRegisterForm }) {
                Icon(Icons.Rounded.AddBusiness, contentDescription = "Registrar empresa", tint = NexcallEmerald)
            }
        }

        if (showRegisterForm) {
            RegisterBusinessForm(
                onSubmit = { name, num, cat, desc, web, sched ->
                    onSubmitBusiness(name, num, cat, desc, web, sched)
                    showRegisterForm = false
                },
                onCancel = { showRegisterForm = false }
            )
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Buscar empresa o número") },
            singleLine = true
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("Todas") }
            )
            BusinessCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.labelEs) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sin empresas registradas aún", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "NEXCALL no inventa perfiles ni verifica empresas automáticamente. Puedes registrar una empresa legítima para iniciar su proceso de verificación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = { showRegisterForm = true }) {
                        Text("Registrar empresa para verificación")
                    }
                }
            }
        } else {
            filtered.forEach { biz ->
                val verStatus = VerificationStatus.fromCode(biz.verificationStatus)
                val cat = BusinessCategory.fromCode(biz.category)
                Surface(
                    onClick = { onSelectBusiness(biz) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(biz.tradeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = if (verStatus == VerificationStatus.VERIFIED) NexcallEmerald else NexcallAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = verStatus.labelEs,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (verStatus == VerificationStatus.VERIFIED) NexcallEmerald else NexcallAmber
                                )
                            }
                        }
                        Text("${biz.displayNumber} · ${cat.labelEs}", style = MaterialTheme.typography.bodyMedium)
                        if (biz.description.isNotBlank()) {
                            Text(
                                text = biz.description,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterBusinessForm(
    onSubmit: (String, String, BusinessCategory, String, String, String) -> Unit,
    onCancel: () -> Unit
) {
    var tradeName by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(BusinessCategory.COMPANIES) }
    var description by remember { mutableStateOf("") }
    var website by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, NexcallEmerald.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title = "Solicitar registro empresarial",
                subtitle = "El perfil ingresará como 'Verificación pendiente' hasta validación administrativa."
            )
            OutlinedTextField(
                value = tradeName,
                onValueChange = { tradeName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre comercial") },
                singleLine = true
            )
            OutlinedTextField(
                value = number,
                onValueChange = { number = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Teléfono oficial (+57...)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BusinessCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelEs) }
                    )
                }
            }
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Descripción del servicio") }
            )
            OutlinedTextField(
                value = website,
                onValueChange = { website = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Sitio web oficial (opcional)") },
                singleLine = true
            )
            OutlinedTextField(
                value = schedule,
                onValueChange = { schedule = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Horario de atención (opcional)") },
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text("Cancelar")
                }
                Button(
                    onClick = { onSubmit(tradeName, number, category, description, website, schedule) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = NexcallEmerald, contentColor = Color(0xFF052E20))
                ) {
                    Text("Enviar solicitud", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun BusinessProfileScreen(
    business: BusinessEntity?,
    onBack: () -> Unit,
    onLookupNumber: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
            }
            Text("Perfil empresarial", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }

        if (business == null) {
            Text("Empresa no encontrada.", style = MaterialTheme.typography.bodyMedium)
            return
        }

        val verStatus = VerificationStatus.fromCode(business.verificationStatus)
        val category = BusinessCategory.fromCode(business.category)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(business.tradeName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${category.labelEs} · ${verStatus.labelEs}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (verStatus == VerificationStatus.VERIFIED) NexcallEmerald else NexcallAmber
                )
                Spacer(Modifier.height(4.dp))
                Text("Teléfono: ${business.displayNumber} (${business.normalizedNumber})", style = MaterialTheme.typography.bodyLarge)
                if (business.description.isNotBlank()) {
                    Text(business.description, style = MaterialTheme.typography.bodyMedium)
                }
                if (!business.website.isNullOrBlank()) {
                    Text("Sitio web: ${business.website}", style = MaterialTheme.typography.bodyMedium)
                }
                if (!business.schedule.isNullOrBlank()) {
                    Text("Horario: ${business.schedule}", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = "Actualizado: ${formatTimestamp(business.updatedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = { onLookupNumber(business.normalizedNumber) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NexcallEmerald, contentColor = Color(0xFF052E20))
        ) {
            Text("Ver reputación del número", fontWeight = FontWeight.SemiBold)
        }
    }
}
