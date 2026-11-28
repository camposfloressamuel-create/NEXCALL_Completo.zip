package com.nexcall.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.nexcall.app.core.moderation.CommentModerator
import com.nexcall.app.domain.model.CallCategory
import com.nexcall.app.ui.theme.NexcallEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    initialNumber: String,
    isDispute: Boolean,
    onBack: () -> Unit,
    onSubmit: (number: String, category: CallCategory, comment: String, isDispute: Boolean) -> Unit
) {
    var phoneInput by remember(initialNumber) { mutableStateOf(initialNumber) }
    var selectedCategory by remember {
        mutableStateOf(if (isDispute) CallCategory.VERIFIED_BUSINESS else CallCategory.SPAM)
    }
    var comment by remember { mutableStateOf("") }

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
            Text(
                text = if (isDispute) "Informar clasificación incorrecta" else "Reportar número",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Número telefónico") },
            placeholder = { Text("Ej: +57 300 123 4567") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )

        Text(
            text = if (isDispute) "Categoría correcta sugerida" else "Selecciona la categoría del reporte",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CallCategory.reportableCategories.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category.labelEs) }
                )
            }
        }

        OutlinedTextField(
            value = comment,
            onValueChange = { if (it.length <= CommentModerator.MAX_COMMENT_LENGTH) comment = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Comentario opcional (${comment.length}/${CommentModerator.MAX_COMMENT_LENGTH})") },
            placeholder = { Text("Describe brevemente qué ocurrió sin incluir datos personales...") },
            minLines = 3,
            maxLines = 5
        )

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        ) {
            Text(
                text = "Normas comunitarias: no se permiten insultos, amenazas, direcciones privadas, cédulas, correos ni acusaciones sin evidencia. Los reportes se moderan y se combinan con la comunidad.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = { onSubmit(phoneInput, selectedCategory, comment, isDispute) },
            modifier = Modifier.fillMaxWidth(),
            enabled = phoneInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = NexcallEmerald,
                contentColor = Color(0xFF052E20)
            )
        ) {
            Text(
                text = if (isDispute) "Enviar solicitud de revisión" else "Confirmar reporte",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
