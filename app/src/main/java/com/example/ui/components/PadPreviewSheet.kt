package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.export.SealAndImageHelper
import com.example.model.PadState
import com.example.model.SignatureMode
import com.example.model.formatBnDate
import com.example.ui.theme.BismillahGreen
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.NotoSerifBengaliFontFamily
import com.example.ui.theme.OfficeCrimson
import com.example.ui.theme.PadBadgeBg
import com.example.ui.theme.PadBodySlate
import com.example.ui.theme.PadHeaderBlue
import com.example.ui.theme.PadTableBorder
import com.example.ui.theme.SurfaceSlate

@Composable
fun PadPreviewSheet(
    state: PadState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val sigBitmap: Bitmap? = remember(state.sigImagePath, state.sigMode, state.showSig) {
        if (state.showSig &&
            (state.sigMode == SignatureMode.DRAW || state.sigMode == SignatureMode.UPLOAD) &&
            !state.sigImagePath.isNullOrBlank()
        ) {
            SealAndImageHelper.loadDecryptedBitmap(state.sigImagePath)
        } else null
    }

    val sealBitmap: Bitmap? = remember(
        state.showSeal, state.sealMode, state.sealTop, state.sealMid,
        state.sealBot, state.sealColorHex, state.sealImagePath
    ) {
        if (state.showSeal) {
            SealAndImageHelper.renderSealBitmap(context, state, sizePx = 360)
        } else null
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Scale typography & padding cleanly relative to an A4 sheet width (595dp reference)
        val s = (maxWidth.value / 595f).coerceIn(0.58f, 1.15f)
        val minSheetHeight = (maxWidth * 1.414f)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minSheetHeight)
                .shadow(6.dp, RoundedCornerShape(4.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(4.dp)),
            color = Color.White,
            shape = RoundedCornerShape(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minSheetHeight)
            ) {
                if (state.showWatermark) {
                    Image(
                        painter = painterResource(R.drawable.school_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size((230f * s).dp)
                            .alpha(0.085f),
                        contentScale = ContentScale.Fit
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minSheetHeight)
                        .padding(horizontal = (34f * s).dp, vertical = (28f * s).dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top Centered Bismillah & Office Title
                    if (state.bismillah.isNotBlank()) {
                        Text(
                            text = state.bismillah,
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (11f * s).sp,
                            lineHeight = (15f * s).sp,
                            color = BismillahGreen,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.officeTitle.isNotBlank()) {
                        Text(
                            text = state.officeTitle,
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (11.5f * s).sp,
                            lineHeight = (16f * s).sp,
                            color = OfficeCrimson,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = (2f * s).dp, bottom = (6f * s).dp)
                        )
                    }

                    // Symmetrical 3-Column Crest Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = (8f * s).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size((58f * s).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.school_logo),
                                contentDescription = stringResource(R.string.cd_school_logo),
                                modifier = Modifier.size((54f * s).dp),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = (6f * s).dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = state.schoolName,
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (17.5f * s).sp,
                                lineHeight = (22f * s).sp,
                                color = PadHeaderBlue,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = state.schoolAddr,
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = (10.5f * s).sp,
                                lineHeight = (14.5f * s).sp,
                                color = PadBodySlate,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = state.schoolMeta,
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (9.2f * s).sp,
                                lineHeight = (13f * s).sp,
                                color = PadHeaderBlue,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Right symmetrical spacer to keep school name dead-center
                        Spacer(modifier = Modifier.width((58f * s).dp))
                    }

                    // Double Navy Header Divider
                    HorizontalDivider(thickness = (2f * s).dp, color = PadHeaderBlue)
                    Spacer(modifier = Modifier.height((2.5f * s).dp))
                    HorizontalDivider(thickness = (0.8f * s).dp, color = PadHeaderBlue)

                    // Ref & Date Row
                    val refTrim = state.refNo.trim()
                    val dateTrim = state.docDate.trim()
                    if (refTrim.isNotEmpty() || dateTrim.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = (12f * s).dp, bottom = (10f * s).dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (refTrim.isNotEmpty()) stringResource(R.string.preview_ref_prefix, refTrim) else "",
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (10.5f * s).sp,
                                color = InkDark
                            )
                            Text(
                                text = if (dateTrim.isNotEmpty()) stringResource(R.string.preview_date_prefix, formatBnDate(dateTrim)) else "",
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (10.5f * s).sp,
                                color = InkDark
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height((10f * s).dp))
                    }

                    // Optional Pad Type Badge
                    if (state.showPadType && state.padType.trim().isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = (8f * s).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.padType.trim(),
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (10f * s).sp,
                                color = PadHeaderBlue,
                                modifier = Modifier
                                    .background(PadBadgeBg, CircleShape)
                                    .border((0.9f * s).dp, PadHeaderBlue, CircleShape)
                                    .padding(horizontal = (12f * s).dp, vertical = (2.5f * s).dp)
                            )
                        }
                    }

                    // Optional Underlined Title
                    if (state.title.trim().isNotEmpty()) {
                        Text(
                            text = state.title.trim(),
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (14f * s).sp,
                            lineHeight = (19f * s).sp,
                            color = InkDark,
                            textAlign = TextAlign.Center,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = (9f * s).dp)
                        )
                    }

                    // Optional Subject
                    if (state.subject.trim().isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.preview_subject_prefix, state.subject.trim()),
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (11.5f * s).sp,
                            lineHeight = (16f * s).sp,
                            color = InkDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = (9f * s).dp)
                        )
                    }

                    // Optional Recipient
                    if (state.recipient.trim().isNotEmpty()) {
                        Text(
                            text = state.recipient.trim(),
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontSize = (11f * s).sp,
                            lineHeight = (17f * s).sp,
                            color = InkDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = (9f * s).dp)
                        )
                    }

                    // Body Text
                    if (state.body.isNotEmpty()) {
                        Text(
                            text = state.body,
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontSize = (11.5f * s).sp,
                            lineHeight = (19.5f * s).sp,
                            color = InkDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = (12f * s).dp)
                        )
                    }

                    // Optional Table
                    if (state.includeTable && state.table.columns.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = (6f * s).dp)
                                .border((0.8f * s).dp, PadTableBorder)
                        ) {
                            // Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .background(SurfaceSlate)
                            ) {
                                state.table.columns.forEachIndexed { idx, col ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .border((0.5f * s).dp, PadTableBorder)
                                            .padding(horizontal = (6f * s).dp, vertical = (5f * s).dp)
                                    ) {
                                        Text(
                                            text = col,
                                            fontFamily = NotoSerifBengaliFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (10f * s).sp,
                                            lineHeight = (13.5f * s).sp,
                                            color = PadHeaderBlue
                                        )
                                    }
                                }
                            }

                            // Data Rows
                            state.table.rows.forEach { row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                ) {
                                    state.table.columns.indices.forEach { ci ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .border((0.5f * s).dp, PadTableBorder)
                                                .padding(horizontal = (6f * s).dp, vertical = (5f * s).dp)
                                        ) {
                                            Text(
                                                text = row.getOrElse(ci) { "" },
                                                fontFamily = NotoSerifBengaliFontFamily,
                                                fontSize = (10f * s).sp,
                                                lineHeight = (13.5f * s).sp,
                                                color = InkDark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer: Seal & Head Teacher Signature
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = (28f * s).dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left: Seal
                    Box(
                        modifier = Modifier.width((150f * s).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (sealBitmap != null) {
                            Image(
                                bitmap = sealBitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_seal_image),
                                modifier = Modifier.size((105f * s).dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }

                    // Right: Head Teacher Signature
                    if (state.showSig) {
                        Column(
                            modifier = Modifier.width((172f * s).dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (sigBitmap != null) {
                                Image(
                                    bitmap = sigBitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_signature_image),
                                    modifier = Modifier
                                        .height((44f * s).dp)
                                        .width((140f * s).dp)
                                        .padding(bottom = (3f * s).dp),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Spacer(modifier = Modifier.height((24f * s).dp))
                            }
                            HorizontalDivider(
                                thickness = (1.2f * s).dp,
                                color = InkDark,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height((4f * s).dp))
                            Text(
                                text = state.sigName,
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (10.8f * s).sp,
                                lineHeight = (14f * s).sp,
                                color = InkDark,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = state.sigRole,
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (10.2f * s).sp,
                                lineHeight = (13.5f * s).sp,
                                color = InkDark,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = state.sigOrg,
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontSize = (9.8f * s).sp,
                                lineHeight = (13f * s).sp,
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width((172f * s).dp))
                    }
                }
            }
            }
        }
    }
}
