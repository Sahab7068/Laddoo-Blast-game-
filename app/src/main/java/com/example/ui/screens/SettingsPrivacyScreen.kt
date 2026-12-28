package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ads.AdConfig
import com.example.ads.AdSystemSnapshot
import com.example.ads.AudienceMode
import com.example.data.SavedProgress
import com.example.ui.components.CourtyardBackdrop
import com.example.ui.theme.BrassTrim
import com.example.ui.theme.CourtyardDeep
import com.example.ui.theme.EspressoText
import com.example.ui.theme.PistaEmerald
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SaffronLight
import com.example.ui.theme.SoftIvory
import com.example.ui.theme.WarmCream

@Composable
fun SettingsPrivacyScreen(
    progress: SavedProgress,
    adSnapshot: AdSystemSnapshot,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectAudienceMode: (AudienceMode) -> Unit,
    onOpenPrivacyOptions: () -> Unit,
    onOpenAdMobReport: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

    CourtyardBackdrop(darkenAlpha = 0.45f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = WarmCream
                    )
                }
                Text(
                    text = "Settings, Privacy & ASO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SaffronLight
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Gameplay Audio & Haptics
                SettingsCard(title = "Gameplay Controls", icon = Icons.Rounded.VolumeUp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = SaffronLight)
                            Text("Sound Chimes", style = MaterialTheme.typography.bodyLarge, color = WarmCream)
                        }
                        Switch(
                            checked = progress.soundEnabled,
                            onCheckedChange = onToggleSound,
                            colors = SwitchDefaults.colors(checkedTrackColor = PistaEmerald),
                            modifier = Modifier.testTag("settings_sound_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = SaffronLight)
                            Text("Haptic Feedback", style = MaterialTheme.typography.bodyLarge, color = WarmCream)
                        }
                        Switch(
                            checked = progress.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            colors = SwitchDefaults.colors(checkedTrackColor = PistaEmerald),
                            modifier = Modifier.testTag("settings_haptics_switch")
                        )
                    }
                }

                // UMP Consent & Privacy Controls
                SettingsCard(title = "Ad Privacy & Consent (UMP)", icon = Icons.Rounded.PrivacyTip) {
                    Text(
                        text = "Consent status: ${adSnapshot.consentState.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SaffronLight
                    )
                    Text(
                        text = "Ad requests wait for Google UMP consent where required by regional law (GDPR/EEA, UK, US states). Gameplay works normally even if consent is declined or offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIvory
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onOpenPrivacyOptions,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronGold,
                            contentColor = EspressoText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_ump_button")
                    ) {
                        Text("Manage Ad Privacy Preferences", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { showPrivacyPolicyDialog = true },
                        border = BorderStroke(1.dp, BrassTrim),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_privacy_policy_button")
                    ) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, tint = SaffronLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View Privacy Policy", color = WarmCream)
                    }
                }

                // Audience & Families Policy Settings
                SettingsCard(title = "Audience & Families Safety", icon = Icons.Rounded.FamilyRestroom) {
                    Text(
                        text = "Updates Google Mobile Ads RequestConfiguration (child-directed flag, under-age-of-consent tag, and max content rating).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftIvory
                    )
                    AudienceMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = progress.audienceMode == mode,
                                onClick = { onSelectAudienceMode(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = SaffronLight)
                            )
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text(
                                    text = "${mode.label} • Max ${mode.maxAdContentRatingLabel}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmCream
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftIvory.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Google Play Data Safety Summary
                SettingsCard(title = "Google Play Data Safety Summary", icon = Icons.Rounded.Shield) {
                    DataSafetyRow("Collected by Google Mobile Ads SDK", "Advertising ID (AAID), coarse device/app diagnostics, ad interaction events.")
                    HorizontalDivider(color = BrassTrim.copy(alpha = 0.2f))
                    DataSafetyRow("Game Progress Storage", "Stored locally on device via Jetpack DataStore (no account required).")
                    HorizontalDivider(color = BrassTrim.copy(alpha = 0.2f))
                    DataSafetyRow("Security & Transit", "Encrypted in transit via HTTPS/TLS by Google Mobile Ads & UMP SDKs.")
                    HorizontalDivider(color = BrassTrim.copy(alpha = 0.2f))
                    DataSafetyRow("Permissions Used", "INTERNET, ACCESS_NETWORK_STATE, and SDK-merged AD_ID only.")
                }

                // ASO Store Listing Pack (Google Play Policy Compliant)
                SettingsCard(title = "ASO Store Listing & Metadata", icon = Icons.Rounded.Storefront) {
                    DataSafetyRow("App Title (12 / 30 chars)", "Laddoo Blast")
                    HorizontalDivider(color = BrassTrim.copy(alpha = 0.2f))
                    DataSafetyRow(
                        "Short Description (76 / 80 chars)",
                        stringResource(R.string.play_short_description)
                    )
                    HorizontalDivider(color = BrassTrim.copy(alpha = 0.2f))
                    DataSafetyRow(
                        "Target Keywords",
                        "match 3 puzzle, Indian sweets game, laddoo match, offline puzzle, mithai blast, casual brain game, Diwali sweets puzzle"
                    )
                    HorizontalDivider(color = BrassTrim.copy(alpha = 0.2f))
                    DataSafetyRow(
                        "Play Store Full Description",
                        "Swap and match golden Besan Laddoos, emerald Pista Barfis, glossy Gulab Jamuns, Rose Katlis, Coconut Modaks, and crisp Mango Jalebis in Laddoo Blast.\n\n" +
                            "• 15 handcrafted festive levels with varied goals\n" +
                            "• Special boosters: Striped Line Blast, Thali Bomb, Diya Color Bomb, and Hammer\n" +
                            "• Works smoothly offline without requiring an account\n" +
                            "• Respectful ad pacing with optional bonus reward videos"
                    )
                    HorizontalDivider(color = BrassTrim.copy(alpha = 0.2f))
                    DataSafetyRow(
                        "Policy Compliance Check",
                        "Title <= 30 chars, no emojis, no ALL CAPS, no 'Free'/'Best'/'#1' buzzwords."
                    )
                }

                OutlinedButton(
                    onClick = onOpenAdMobReport,
                    border = BorderStroke(1.5.dp, PistaEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("settings_open_report_button")
                ) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, tint = PistaEmerald)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open AdMob Integration Report", color = WarmCream)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showPrivacyPolicyDialog) {
        Dialog(onDismissRequest = { showPrivacyPolicyDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RoyalMaroon,
                border = BorderStroke(2.dp, BrassTrim)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Privacy Policy", style = MaterialTheme.typography.headlineMedium, color = SaffronLight)
                    Text(
                        text = "Effective Date: December 2026\nPublic URL Reference: ${AdConfig.PRIVACY_POLICY_URL}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftIvory
                    )
                    Text(
                        text = "Laddoo Blast stores your coins, boosters, stars, and sound preferences locally on your device using Android DataStore. We do not require account sign-in.\n\n" +
                            "Advertising & Consent: This app integrates Google Mobile Ads SDK (AdMob) and Google User Messaging Platform (UMP). Where required by law, we request consent before loading ads. In Families / Child-Directed mode, only G-rated non-personalized ads are requested.\n\n" +
                            "Data Collected by Google: Google Mobile Ads may process the Advertising ID, IP-derived approximate location, app interaction events, and crash diagnostics to deliver, cap, and measure ads. Refer to Google's Privacy Policy for details.\n\n" +
                            "Your Choices: You may update ad consent preferences anytime via 'Manage Ad Privacy Preferences' in Settings, or reset your Android Advertising ID in system settings. All levels remain playable offline without watching ads.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmCream
                    )
                    Button(
                        onClick = { showPrivacyPolicyDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronGold, contentColor = EspressoText),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Close", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RoyalMaroon.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, BrassTrim.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = SaffronLight, modifier = Modifier.size(22.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = SaffronLight)
            }
            content()
        }
    }
}

@Composable
private fun DataSafetyRow(label: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = WarmCream)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = SoftIvory.copy(alpha = 0.9f))
    }
}
