package com.example.ui.panels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.studio.StudioUiState
import com.example.studio.StudioViewModel
import com.example.ui.theme.PhotonCyan
import com.example.ui.theme.PhotonCyanContainer
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioOnSurface
import com.example.ui.theme.StudioOnSurfaceMuted
import com.example.ui.theme.StudioSurfaceElevated

/**
 * Selector instantáneo de idioma para operar Photon BMP en fábricas y capacitaciones
 * de cualquier país (ES, EN, FR, PT, IT, TR, AR, ZH + Automático del sistema).
 */
@Composable
fun LanguagePickerDialog(
    state: StudioUiState,
    viewModel: StudioViewModel,
) {
    if (!state.showLanguageDialog) return
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = { viewModel.setShowLanguageDialog(false) },
        containerColor = StudioSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("language_picker_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = PhotonCyan,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(
                        text = "${tr("Idioma de la aplicación")} / Language",
                        style = MaterialTheme.typography.titleLarge,
                        color = StudioOnSurface,
                    )
                    Text(
                        text = tr("Cambia el idioma al instante sin perder tu diseño actual."),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioOnSurfaceMuted,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (lang in AppLanguage.SELECTABLE) {
                    val isSelected = state.selectedLanguage == lang
                    val label = if (lang == AppLanguage.SYSTEM) {
                        "${tr("Automático (Sistema)")} → ${state.effectiveLanguage.nativeName}"
                    } else {
                        lang.nativeName
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) PhotonCyanContainer else StudioBackground)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) PhotonCyan else StudioBorder,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable {
                                viewModel.setAppLanguage(context, lang)
                                viewModel.setShowLanguageDialog(false)
                            }
                            .testTag("lang_option_${lang.code}")
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = lang.flag,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) PhotonCyan else StudioOnSurface,
                            )
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = PhotonCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { viewModel.setShowLanguageDialog(false) }) {
                Text(tr("Cerrar"), color = StudioOnSurfaceMuted)
            }
        },
    )
}
