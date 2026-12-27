package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ProxyUpstream
import com.example.data.model.StudioCatalog
import com.example.data.model.TtsProviderType
import com.example.ui.state.SuaraUiState
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberContainer
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldContainer
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceRaised
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletBright
import com.example.ui.theme.StudioVioletContainer

@Composable
fun ProviderScreen(
    uiState: SuaraUiState,
    onProviderTypeSelected: (TtsProviderType) -> Unit,
    onProxyUpstreamSelected: (ProxyUpstream) -> Unit,
    onProxyUrlChange: (String) -> Unit,
    onSaveProxyConfig: () -> Unit,
    onOpenSociaBuzz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeType = uiState.providerConfig.providerType

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.provider_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.provider_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                ProviderOptionCard(
                    title = stringResource(R.string.provider_local_title),
                    description = stringResource(R.string.provider_local_desc),
                    badge = "OFFLINE",
                    badgeColor = StudioEmerald,
                    badgeContainer = StudioEmeraldContainer,
                    icon = Icons.Rounded.PhoneAndroid,
                    selected = activeType == TtsProviderType.LOCAL_ANDROID,
                    onClick = { onProviderTypeSelected(TtsProviderType.LOCAL_ANDROID) },
                    modifier = Modifier.testTag("provider_option_local")
                )
            }

            item {
                ProviderOptionCard(
                    title = stringResource(R.string.provider_gemini_title),
                    description = stringResource(R.string.provider_gemini_desc),
                    badge = "PERLU FIREBASE",
                    badgeColor = StudioAmber,
                    badgeContainer = StudioAmberContainer,
                    icon = Icons.Rounded.AutoAwesome,
                    selected = activeType == TtsProviderType.GEMINI_CLOUD_PLACEHOLDER,
                    onClick = { onProviderTypeSelected(TtsProviderType.GEMINI_CLOUD_PLACEHOLDER) },
                    modifier = Modifier.testTag("provider_option_gemini")
                )
            }

            item {
                ProviderOptionCard(
                    title = stringResource(R.string.provider_proxy_title),
                    description = stringResource(R.string.provider_proxy_desc),
                    badge = "HTTPS",
                    badgeColor = StudioCyan,
                    badgeContainer = StudioCyanContainer,
                    icon = Icons.Rounded.CloudQueue,
                    selected = activeType == TtsProviderType.CUSTOM_PROXY,
                    onClick = { onProviderTypeSelected(TtsProviderType.CUSTOM_PROXY) },
                    modifier = Modifier.testTag("provider_option_proxy")
                )
            }

            // Custom Proxy Config Panel
            item {
                AnimatedVisibility(
                    visible = activeType == TtsProviderType.CUSTOM_PROXY,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.provider_upstream_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProxyUpstream.entries.forEach { upstream ->
                                    val isSelected = uiState.providerConfig.proxyUpstream == upstream
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onProxyUpstreamSelected(upstream) },
                                        label = { Text(upstream.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = StudioVioletContainer,
                                            selectedLabelColor = StudioVioletBright
                                        ),
                                        modifier = Modifier.testTag("upstream_chip_${upstream.id}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = uiState.proxyUrlDraft,
                                onValueChange = onProxyUrlChange,
                                label = { Text(stringResource(R.string.provider_url_label)) },
                                placeholder = { Text(stringResource(R.string.provider_url_placeholder)) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioCyan,
                                    unfocusedBorderColor = StudioHairline,
                                    focusedContainerColor = StudioSurfaceRaised,
                                    unfocusedContainerColor = StudioSurfaceRaised
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("proxy_url_input")
                            )

                            Text(
                                text = stringResource(R.string.provider_json_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = onSaveProxyConfig,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_proxy_config_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.provider_save_config))
                            }
                        }
                    }
                }
            }

            // Support creator card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = StudioVioletContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolunteerActivism,
                                contentDescription = null,
                                tint = StudioCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.provider_support_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = stringResource(R.string.provider_support_card_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = StudioCatalog.SOCIABUZZ_URL,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioVioletBright
                        )
                        Button(
                            onClick = onOpenSociaBuzz,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioCyanContainer,
                                contentColor = StudioCyan
                            ),
                            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("open_sociabuzz_button")
                        ) {
                            Text(stringResource(R.string.provider_open_sociabuzz))
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ProviderOptionCard(
    title: String,
    description: String,
    badge: String,
    badgeColor: Color,
    badgeContainer: Color,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) StudioSurfaceRaised else StudioSurface,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) StudioViolet else StudioHairline
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeContainer
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) StudioVioletBright else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp)
            )
        }
    }
}
