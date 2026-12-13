package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.export.SealAndImageHelper
import com.example.model.PadState
import com.example.model.SealColorOption
import com.example.model.SealMode
import com.example.model.SignatureMode
import com.example.ui.theme.NavyPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SignatureAndSealCard(
    state: PadState,
    onUpdate: ((PadState) -> PadState) -> Unit,
    onSelectSigMode: (SignatureMode) -> Unit,
    onSignatureDrawn: (List<List<Offset>>, Float, Float) -> Unit,
    onClearDrawnSignature: () -> Unit,
    onPickSignatureImage: () -> Unit,
    onSelectSealMode: (SealMode) -> Unit,
    onPickSealImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.sig_seal_section_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            // Signature Header + Show Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sig_part_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onUpdate { it.copy(showSig = !it.showSig) } }
                        .minimumInteractiveComponentSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.showSig,
                        onCheckedChange = { checked -> onUpdate { it.copy(showSig = checked) } },
                        modifier = Modifier.testTag("show_sig_checkbox")
                    )
                    Text(stringResource(R.string.label_show), style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedTextField(
                value = state.sigName,
                onValueChange = { v -> onUpdate { it.copy(sigName = v) } },
                label = { Text(stringResource(R.string.label_sig_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.sigRole,
                onValueChange = { v -> onUpdate { it.copy(sigRole = v) } },
                label = { Text(stringResource(R.string.label_sig_role)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.sigOrg,
                onValueChange = { v -> onUpdate { it.copy(sigOrg = v) } },
                label = { Text(stringResource(R.string.label_sig_org)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SignatureMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.sigMode == mode,
                        onClick = { onSelectSigMode(mode) },
                        label = { Text(mode.labelBn, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("sig_mode_${mode.key}")
                    )
                }
            }

            AnimatedVisibility(visible = state.sigMode == SignatureMode.DRAW) {
                SignatureDrawPad(
                    onSignatureCommitted = onSignatureDrawn,
                    onClear = onClearDrawnSignature
                )
            }

            AnimatedVisibility(visible = state.sigMode == SignatureMode.UPLOAD) {
                ImageUploadBox(
                    imagePath = state.sigImagePath,
                    buttonLabel = stringResource(R.string.action_choose_image),
                    contentDesc = stringResource(R.string.cd_signature_image),
                    onPickImage = onPickSignatureImage,
                    testTag = "upload_signature_button"
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            // Optional Seal Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.seal_part_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onUpdate { it.copy(showSeal = !it.showSeal) } }
                        .minimumInteractiveComponentSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.showSeal,
                        onCheckedChange = { checked -> onUpdate { it.copy(showSeal = checked) } },
                        modifier = Modifier.testTag("show_seal_checkbox")
                    )
                    Text(stringResource(R.string.label_show_seal), style = MaterialTheme.typography.bodySmall)
                }
            }

            AnimatedVisibility(visible = state.showSeal) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SealMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.sealMode == mode,
                                onClick = { onSelectSealMode(mode) },
                                label = { Text(mode.labelBn, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("seal_mode_${mode.key}")
                            )
                        }
                    }

                    if (state.sealMode != SealMode.UPLOAD) {
                        OutlinedTextField(
                            value = state.sealTop,
                            onValueChange = { v -> onUpdate { it.copy(sealTop = v) } },
                            label = { Text(stringResource(R.string.label_seal_top)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.sealMid,
                            onValueChange = { v -> onUpdate { it.copy(sealMid = v) } },
                            label = { Text(stringResource(R.string.label_seal_mid)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.sealBot,
                            onValueChange = { v -> onUpdate { it.copy(sealBot = v) } },
                            label = { Text(stringResource(R.string.label_seal_bot)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = stringResource(R.string.label_seal_color),
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SealColorOption.entries.forEach { option ->
                                val selected = state.sealColorHex.equals(option.hex, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) option.color else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .background(
                                            if (selected) option.color.copy(alpha = 0.08f) else Color.Transparent
                                        )
                                        .clickable { onUpdate { it.copy(sealColorHex = option.hex) } }
                                        .minimumInteractiveComponentSize()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("seal_color_${option.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(option.color),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = option.labelBn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) option.color else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    } else {
                        ImageUploadBox(
                            imagePath = state.sealImagePath,
                            buttonLabel = stringResource(R.string.action_choose_image),
                            contentDesc = stringResource(R.string.cd_seal_image),
                            onPickImage = onPickSealImage,
                            testTag = "upload_seal_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageUploadBox(
    imagePath: String?,
    buttonLabel: String,
    contentDesc: String,
    onPickImage: () -> Unit,
    testTag: String
) {
    val bmp = remember(imagePath) {
        SealAndImageHelper.loadDecryptedBitmap(imagePath)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Button(
            onClick = onPickImage,
            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(buttonLabel)
        }

        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDesc,
                modifier = Modifier
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .padding(4.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}
