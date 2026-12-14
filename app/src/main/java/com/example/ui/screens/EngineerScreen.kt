package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.device.MessagingIntentLauncher
import com.example.ui.CorePilotViewModel
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingBar
import com.example.ui.components.CodeAwareMessageContent
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@Composable
fun EngineerScreen(
    viewModel: CorePilotViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var subMode by rememberSaveable { mutableIntStateOf(0) } // 0=AI Lab, 1=Calculators, 2=Snippets

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val modes = listOf("AI Lab", "Calculators", "Snippets")
                modes.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = subMode == index,
                        onClick = { subMode = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        modifier = Modifier.testTag("engineer_mode_$index")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            when (subMode) {
                0 -> EngineerAiLab(
                    viewModel = viewModel,
                    onCopyCode = { code ->
                        MessagingIntentLauncher.copyToClipboard(context, "CorePilot Code", code)
                        onShowMessage("Code copied to clipboard")
                    },
                    onSaveSnippet = { lang, code ->
                        viewModel.saveCodeSnippet(
                            title = "$lang (${viewModel.selectedDomain.value})",
                            language = lang,
                            code = code
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                1 -> EngineeringCalculators(modifier = Modifier.weight(1f))
                2 -> SavedSnippetsVault(
                    viewModel = viewModel,
                    onCopyCode = { code ->
                        MessagingIntentLauncher.copyToClipboard(context, "CorePilot Snippet", code)
                        onShowMessage("Snippet copied to clipboard")
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EngineerAiLab(
    viewModel: CorePilotViewModel,
    onCopyCode: (String) -> Unit,
    onSaveSnippet: (language: String, code: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDomain by viewModel.selectedDomain.collectAsStateWithLifecycle()
    val prompt by viewModel.engineerPrompt.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isStreaming by viewModel.isEngineerStreaming.collectAsStateWithLifecycle()
    val error by viewModel.engineerError.collectAsStateWithLifecycle()

    val domains = remember {
        listOf(
            "Kotlin / Android",
            "Python",
            "C / Embedded",
            "Electronics & Circuits",
            "Math / Physics",
            "Git & Shell"
        )
    }

    val starterPrompts = remember {
        listOf(
            "Write a debounced Kotlin StateFlow search helper",
            "Design a 5V to 3.3V UART voltage divider with standard E24 resistors",
            "Optimize RecyclerView/LazyColumn memory on Oppo A5 2020 (3GB RAM)",
            "Explain I2C pull-up resistor calculation in C/Embedded"
        )
    }

    val listState = rememberLazyListState()
    LaunchedEffect(chatMessages.size, streamingReply) {
        val total = chatMessages.size + if (streamingReply != null) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                domains.forEach { domain ->
                    FilterChip(
                        selected = selectedDomain == domain,
                        onClick = { viewModel.selectDomain(domain) },
                        label = { Text(domain) },
                        modifier = Modifier.testTag("domain_chip_$domain")
                    )
                }
            }
            if (chatMessages.isNotEmpty()) {
                IconButton(
                    onClick = { viewModel.clearEngineeringChat() },
                    modifier = Modifier.testTag("clear_engineer_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear engineering chat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (chatMessages.isEmpty() && streamingReply == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.engineer_grid_1797222484649),
                                contentDescription = "Engineering workbench artwork",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                text = "Gemini Coding & Engineering Lab",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Ask for production Kotlin/Android code, circuit math, embedded firmware debugging, or shell scripts. Code blocks can be copied or saved straight to your Vault.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                starterPrompts.forEachIndexed { idx, starter ->
                                    AssistChip(
                                        onClick = { viewModel.sendEngineeringMessage(starter) },
                                        label = { Text(starter) },
                                        modifier = Modifier.testTag("engineer_starter_$idx")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(chatMessages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isUser) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isUser) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isUser) "YOU • ${msg.domain}" else "GEMINI ENGINEER",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                        if (isUser) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            CodeAwareMessageContent(
                                text = msg.content,
                                onCopyCode = onCopyCode,
                                onSaveSnippet = onSaveSnippet
                            )
                        }
                    }
                }
            }

            if (streamingReply != null) {
                item {
                    val text = streamingReply.orEmpty()
                    if (text.isBlank()) {
                        AiLoadingBar("Gemini is analyzing & writing solution…")
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "GEMINI ENGINEER • STREAMING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                CodeAwareMessageContent(
                                    text = text,
                                    onCopyCode = onCopyCode,
                                    onSaveSnippet = null
                                )
                            }
                        }
                    }
                }
            }

            if (error != null) {
                item {
                    AiErrorCard(error.orEmpty())
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = viewModel::updateEngineerPrompt,
                    placeholder = { Text("Ask code, debug log, circuit, or math…") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { viewModel.sendEngineeringMessage() }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("engineer_prompt_input")
                )
                FilledIconButton(
                    onClick = { viewModel.sendEngineeringMessage() },
                    enabled = prompt.isNotBlank() && !isStreaming,
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("engineer_send_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send engineering prompt"
                    )
                }
            }
        }
    }
}

@Composable
private fun EngineeringCalculators(modifier: Modifier = Modifier) {
    var vinText by rememberSaveable { mutableStateOf("5.0") }
    var r1Text by rememberSaveable { mutableStateOf("1000") }
    var r2Text by rememberSaveable { mutableStateOf("2000") }

    var ohmVText by rememberSaveable { mutableStateOf("12.0") }
    var ohmRText by rememberSaveable { mutableStateOf("470") }

    var decInput by rememberSaveable { mutableStateOf("255") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Voltage Divider Calculator
        item {
            val vin = vinText.toDoubleOrNull() ?: 0.0
            val r1 = r1Text.toDoubleOrNull() ?: 0.0
            val r2 = r2Text.toDoubleOrNull() ?: 0.0
            val totalR = r1 + r2
            val vOut = if (totalR > 0.0) vin * (r2 / totalR) else 0.0
            val currentMa = if (totalR > 0.0) (vin / totalR) * 1000.0 else 0.0
            val powerMw = if (totalR > 0.0) ((vin * vin) / totalR) * 1000.0 else 0.0

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Voltage Divider (Vout = Vin · R2 / (R1 + R2))", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = vinText,
                            onValueChange = { vinText = it },
                            label = { Text("Vin (V)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_vin_input")
                        )
                        OutlinedTextField(
                            value = r1Text,
                            onValueChange = { r1Text = it },
                            label = { Text("R1 (Ω)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_r1_input")
                        )
                        OutlinedTextField(
                            value = r2Text,
                            onValueChange = { r2Text = it },
                            label = { Text("R2 (Ω)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_r2_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryPill(
                            label = "Vout",
                            value = "${String.format(Locale.US, "%.3f", vOut)} V",
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                        TelemetryPill(
                            label = "I",
                            value = "${String.format(Locale.US, "%.2f", currentMa)} mA",
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                        TelemetryPill(
                            label = "P",
                            value = "${String.format(Locale.US, "%.2f", powerMw)} mW",
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        // 2. Ohm's Law & DC Power
        item {
            val v = ohmVText.toDoubleOrNull() ?: 0.0
            val r = ohmRText.toDoubleOrNull() ?: 0.0
            val currentMa = if (r > 0.0) (v / r) * 1000.0 else 0.0
            val powerW = if (r > 0.0) (v * v) / r else 0.0

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Ohm's Law & DC Power", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ohmVText,
                            onValueChange = { ohmVText = it },
                            label = { Text("Voltage V (V)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_ohm_v_input")
                        )
                        OutlinedTextField(
                            value = ohmRText,
                            onValueChange = { ohmRText = it },
                            label = { Text("Resistance R (Ω)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("calc_ohm_r_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TelemetryPill(
                            label = "Current",
                            value = "${String.format(Locale.US, "%.2f", currentMa)} mA",
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                        TelemetryPill(
                            label = "Power",
                            value = "${String.format(Locale.US, "%.3f", powerW)} W",
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // 3. Embedded Base Converter (Dec -> Hex / Bin / Oct)
        item {
            val number = decInput.trim().toLongOrNull() ?: 0L
            val hex = "0x${number.toString(16).uppercase()}"
            val bin = "0b${number.toString(2)}"
            val oct = "0o${number.toString(8)}"

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text("Base Converter (Dec → Hex / Bin / Oct)", style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedTextField(
                        value = decInput,
                        onValueChange = { decInput = it },
                        label = { Text("Decimal Integer") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("calc_dec_input")
                    )
                    Text(
                        text = "HEX: $hex\nBIN: $bin\nOCT: $oct",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedSnippetsVault(
    viewModel: CorePilotViewModel,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val snippets by viewModel.savedSnippets.collectAsStateWithLifecycle()
    var customTitle by rememberSaveable { mutableStateOf("") }
    var customLang by rememberSaveable { mutableStateOf("kotlin") }
    var customCode by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Quick Save Snippet", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customTitle,
                            onValueChange = { customTitle = it },
                            label = { Text("Title") },
                            singleLine = true,
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = customLang,
                            onValueChange = { customLang = it },
                            label = { Text("Lang") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = customCode,
                        onValueChange = { customCode = it },
                        label = { Text("Code / Formula") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilledIconButton(
                        onClick = {
                            viewModel.saveCodeSnippet(customTitle, customLang, customCode)
                            customTitle = ""
                            customCode = ""
                        },
                        enabled = customCode.isNotBlank(),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save custom snippet")
                    }
                }
            }
        }

        if (snippets.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "Your Code Vault is empty. Tap the bookmark icon on any code block in AI Lab or save one above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(snippets, key = { it.id }) { snippet ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                Text(
                                    text = snippet.language.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = snippet.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row {
                                IconButton(onClick = { onCopyCode(snippet.code) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy snippet",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteCodeSnippet(snippet.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete snippet",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            Text(
                                text = snippet.code,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
