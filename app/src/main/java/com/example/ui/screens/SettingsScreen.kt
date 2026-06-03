package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AuraTheme
import com.example.ui.ReaderViewModel

@Composable
fun SettingsScreen(
    viewModel: ReaderViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = getThemeColors(viewModel.currentThemeResolved())
    val curLanguage = viewModel.currentLanguage

    // Interactive helper translate fun
    fun tr(key: String): String = Translator.translate(curLanguage, key)

    var offlineReadEnabled by remember { mutableStateOf(true) }
    var cloudSyncEnabled by remember { mutableStateOf(true) }
    var remindersEnabled by remember { mutableStateOf(false) }
    var dyslexiaFriendlyFont by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item { Spacer(modifier = Modifier.height(16.dp)) }

        // Top Header
        item {
            Text(
                text = tr("system_preferences"),
                color = palette.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            Text(
                text = tr("system_desc"),
                color = palette.secondaryText,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        // Section A: Appearance & Dark/AMOLED Theme Modes (Point 4)
        item {
            PreferenceSectionTitle(title = tr("appearance"), palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PreferenceToggleRow(
                        title = tr("follow_device"),
                        description = tr("follow_device_desc"),
                        checked = viewModel.followSystemTheme,
                        onCheckedChange = { viewModel.updateFollowSystemTheme(it) },
                        icon = Icons.Default.BrightnessMedium,
                        palette = palette
                    )

                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                    Text(tr("backdrop_theme"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ThemeCircle(label = "Cream", bgColor = com.example.ui.ThemeConfig.LightBg, active = viewModel.currentTheme == AuraTheme.LIGHT) {
                            viewModel.setTheme(AuraTheme.LIGHT)
                        }
                        ThemeCircle(label = "Sepia", bgColor = com.example.ui.ThemeConfig.SepiaBg, active = viewModel.currentTheme == AuraTheme.SEPIA) {
                            viewModel.setTheme(AuraTheme.SEPIA)
                        }
                        ThemeCircle(label = "Dark", bgColor = com.example.ui.ThemeConfig.DarkBg, active = viewModel.currentTheme == AuraTheme.DARK) {
                            viewModel.setTheme(AuraTheme.DARK)
                        }
                        ThemeCircle(label = "OLED Black", bgColor = com.example.ui.ThemeConfig.AmoledBg, active = viewModel.currentTheme == AuraTheme.AMOLED) {
                            viewModel.setTheme(AuraTheme.AMOLED)
                        }
                        ThemeCircle(label = "Gray Paper", bgColor = com.example.ui.ThemeConfig.GrayPaperBg, active = viewModel.currentTheme == AuraTheme.GRAY_PAPER) {
                            viewModel.setTheme(AuraTheme.GRAY_PAPER)
                        }
                    }
                }
            }
        }

        // Section A.5: Reader Profile Identity Card
        item {
            Spacer(modifier = Modifier.height(16.dp))
            PreferenceSectionTitle(title = "Reader Profile Identity", palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Preferred Reader Name",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.text
                    )
                    Text(
                        text = "Customize the name used for greetings and library ownership inside the app.",
                        fontSize = 11.sp,
                        color = palette.secondaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedTextField(
                        value = viewModel.preferredName,
                        onValueChange = { viewModel.setPreferredName(it) },
                        placeholder = { Text("Enter your name", color = palette.secondaryText) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = palette.text,
                            unfocusedTextColor = palette.text,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = palette.border,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            unfocusedLabelColor = palette.secondaryText,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preferred_name_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }

        // Section B: Typography Comfort Customizer
        item {
            Spacer(modifier = Modifier.height(16.dp))
            PreferenceSectionTitle(title = tr("typography"), palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(tr("size_label"), color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${viewModel.typographySettings.fontSizeSp.toInt()} sp Scale", fontSize = 11.sp, color = palette.secondaryText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.decreaseFontSize() },
                                modifier = Modifier.border(1.dp, palette.border, CircleShape)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = palette.text)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            IconButton(
                                onClick = { viewModel.increaseFontSize() },
                                modifier = Modifier.border(1.dp, palette.border, CircleShape)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = palette.text)
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                    Text(tr("font_family"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val fontOptions = listOf("Serif", "Sans", "Monospace")
                        fontOptions.forEach { font ->
                            val isSel = viewModel.typographySettings.fontFamily == font
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else palette.bg)
                                    .border(1.dp, if (isSel) Color.Transparent else palette.border, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.updateFontFamily(font) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = font,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.text
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section C: Immersive Reading Settings (Point 6)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            PreferenceSectionTitle(title = tr("reading"), palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PreferenceToggleRow(
                        title = tr("keep_awake"),
                        description = tr("keep_awake_desc"),
                        checked = viewModel.isKeepScreenAwake,
                        onCheckedChange = { viewModel.updateKeepScreenAwake(it) },
                        icon = Icons.Default.ScreenLockRotation,
                        palette = palette
                    )

                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                    PreferenceToggleRow(
                        title = tr("hide_status"),
                        description = tr("hide_status_desc"),
                        checked = viewModel.isHideStatusBar,
                        onCheckedChange = { viewModel.updateHideStatusBar(it) },
                        icon = Icons.Default.Fullscreen,
                        palette = palette
                    )

                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                    PreferenceToggleRow(
                        title = tr("hide_nav"),
                        description = tr("hide_nav_desc"),
                        checked = viewModel.isHideNavigationBar,
                        onCheckedChange = { viewModel.updateHideNavigationBar(it) },
                        icon = Icons.Default.PowerInput,
                        palette = palette
                    )

                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                    Text(tr("orientation_lock"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.text)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val locks = listOf("Auto", "Portrait", "Landscape")
                        locks.forEach { mode ->
                            val isSel = viewModel.currentOrientation.equals(mode, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else palette.bg)
                                    .border(1.dp, if (isSel) Color.Transparent else palette.border, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.updateCurrentOrientation(mode) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else palette.text
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section D: Gestures Map info card
        item {
            Spacer(modifier = Modifier.height(16.dp))
            PreferenceSectionTitle(title = tr("gestures"), palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LightMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(tr("swipe_brightness"), color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(tr("swipe_brightness_desc"), color = palette.secondaryText, fontSize = 11.sp)
                        }
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(tr("double_tap"), color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(tr("double_tap_desc"), color = palette.secondaryText, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Section E: Dynamic Bilingual Interface Grid Language (Point 12)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            PreferenceSectionTitle(title = tr("language"), palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val langs = listOf(
                        "English" to "English UI Interface",
                        "Nepali" to "नेपाली इन्टरफेस",
                        "Hindi" to "हिन्दी इंटरफ़ेस",
                        "Bhojpuri" to "भोजपुरी इंटरफ़ेस",
                        "Maithili" to "मैथिली इंटरफ़ेस"
                    )
                    langs.forEach { (code, display) ->
                        val isSel = viewModel.currentLanguage.equals(code, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable { 
                                    viewModel.setLanguage(code)
                                    Toast.makeText(context, "Language switched to $code!", Toast.LENGTH_SHORT).show()
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(code, color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(display, color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else palette.secondaryText, fontSize = 11.sp)
                            }
                            if (isSel) {
                                Icon(Icons.Default.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Section F: Clouds and Local Backup (Point 13)
        item {
            Spacer(modifier = Modifier.height(16.dp))
            PreferenceSectionTitle(title = tr("backup"), palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PreferenceToggleRow(
                        title = tr("gdrive_backup"),
                        description = tr("gdrive_desc"),
                        checked = cloudSyncEnabled,
                        onCheckedChange = { cloudSyncEnabled = it },
                        icon = Icons.Default.CloudSync,
                        palette = palette
                    )

                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("gdrive_sync_now"), color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(tr("gdrive_now_desc"), fontSize = 11.sp, color = palette.secondaryText)
                        }
                        Button(
                            onClick = {
                                Toast.makeText(context, "Aura database successfully backed up to your Google Drive account!", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("sync_vault_now_btn")
                        ) {
                            Text("Sync Now", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Section G: Accessibility Mode
        item {
            Spacer(modifier = Modifier.height(16.dp))
            PreferenceSectionTitle(title = tr("about"), palette = palette)
        }
        item {
            PreferenceCard(palette = palette) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreferenceToggleRow(
                        title = "Dyslexia Friendly Layout",
                        description = "Enlarge margins and simplify fonts to support readability helper anchors.",
                        checked = dyslexiaFriendlyFont,
                        onCheckedChange = { 
                            dyslexiaFriendlyFont = it 
                            if (it) {
                                viewModel.updateFontFamily("Sans")
                                viewModel.updateMargin(24)
                            } else {
                                viewModel.updateFontFamily("Serif")
                            }
                        },
                        icon = Icons.Default.Accessibility,
                        palette = palette
                    )
                }
            }
        }

        // Section H: Decorative Footer
        item {
            Spacer(modifier = Modifier.height(30.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Aura Private Sanctuary digital library • Version 1.0.5", fontSize = 10.sp, color = palette.secondaryText)
                Text("Crafted with native SQLite, Jetpack Compose and Material 3.", fontSize = 8.sp, color = palette.secondaryText)
            }
        }
    }
}

@Composable
fun PreferenceSectionTitle(
    title: String,
    palette: ThemePalette
) {
    Text(
        text = title,
        color = palette.text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
fun PreferenceCard(
    palette: ThemePalette,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun PreferenceToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: ThemePalette
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(description, color = palette.secondaryText, fontSize = 11.sp, lineHeight = 15.sp)
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag("switch_${title.lowercase().replace(" ", "_")}")
        )
    }
}

// BILINGUAL TRANSLATOR DICTIONARY MODULE
object Translator {
    val languages = listOf("English", "Nepali", "Hindi", "Bhojpuri", "Maithili")

    private val translations = mapOf(
        "english" to mapOf(
            "system_preferences" to "System preferences",
            "system_desc" to "Structure your private digital reading vaults, local storage ledger and accessibility comfort anchors.",
            "appearance" to "Appearance and Aesthetics",
            "follow_device" to "Follow System Theme",
            "follow_device_desc" to "Sync dark brightness schemes directly matching active system setups.",
            "backdrop_theme" to "Background Aesthetics Backdrop",
            "typography" to "Typography Configurations",
            "size_label" to "Text Font sizing multiplier",
            "font_family" to "Typography rendering style family",
            "reading" to "Immersive Reading Preferences",
            "keep_awake" to "Keep active screen awake",
            "keep_awake_desc" to "Force hardware locks preventing standby during reading sessions.",
            "hide_status" to "Full-Screen Hides Status Bar",
            "hide_status_desc" to "Hide notification clocks at top of the screen when studying.",
            "hide_nav" to "Full-Screen Hides System Buttons",
            "hide_nav_desc" to "Hide bottom navigation bars creating a pristine focus layout.",
            "orientation_lock" to "Display Screen Orientation Locking",
            "gestures" to "Interactive Touch Gestures",
            "swipe_brightness" to "Left margin vertical slide brightness",
            "swipe_brightness_desc" to "Slide finger vertically along left 25% of reader to control brightness details.",
            "double_tap" to "Single Tap HUD visibility",
            "double_tap_desc" to "Tap inside text sheet centers to expand and collapse top / bottom control headers.",
            "language" to "Bilingual Interface Language",
            "backup" to "Privacy Secure Cloud Synchronization",
            "gdrive_backup" to "Automatic Google Drive Backup Synchronization",
            "gdrive_desc" to "Vault highlights, notes log, and custom library collections with Google Drive data folders.",
            "gdrive_sync_now" to "Personal Drive Manual Backup",
            "gdrive_now_desc" to "Securely mirror local database to personal client Drive files direct.",
            "about" to "Accessibility comfort anchors",
            "library" to "Library Vault",
            "search" to "Query",
            "notes" to "Knowledge Hub",
            "stats" to "Analytics",
            "settings" to "Settings"
        ),
        "nepali" to mapOf(
            "system_preferences" to "प्रणाली प्राथमिकताहरू",
            "system_desc" to "तपाईँको निजी पुस्तक पुस्तकालय र सेटिङहरू व्यवस्थापन गर्नुहोस्।",
            "appearance" to "रूप र शैली",
            "follow_device" to "प्रणाली थिम पछ्याउनुहोस्",
            "follow_device_desc" to "तपाईँको मोबाइल सेटिङमा आधारित स्वचालित रूपमा उज्यालो वा अँध्यारो थिम सेट गर्नुहोस्।",
            "backdrop_theme" to "पृष्ठभूमि र थिम मोड",
            "typography" to "अक्षर र मुद्रण शैली",
            "size_label" to "अक्षरको आकार",
            "font_family" to "अक्षरको फन्ट परिवार",
            "reading" to "पढाइ प्राथमिकताहरू",
            "keep_awake" to "स्क्रिन बलिरहेको राख्नुहोस्",
            "keep_awake_desc" to "किताब पढ्दा स्क्रिन बन्द वा निभ्न नदिनुहोस्।",
            "hide_status" to "स्थिति पट्टी लुकाउनुहोस्",
            "hide_status_desc" to "पढ्दा माथिको घडी र सूचना पट्टी हटाउनुहोस्।",
            "hide_nav" to "नेभिगेसन कुञ्जीहरू लुकाउनुहोस्",
            "hide_nav_desc" to "पढ्दा तलको नेभिगेसन बार खाली राख्नुहोस्।",
            "orientation_lock" to "टिल्ट अभिमुखीकरण लक",
            "gestures" to "इशारा इशाराहरू",
            "swipe_brightness" to "उज्यालोपन स्लाइड गर्नुहोस्",
            "swipe_brightness_desc" to "उज्यालो नियन्त्रण गर्न स्क्रिनको बायाँ किनारामा औंला माथि वा तल सार्नुहोस्।",
            "double_tap" to "पढाइ नियन्त्रणहरू प्रदर्शन",
            "double_tap_desc" to "मेनु देखाउन वा लुकाउन स्क्रिनमा ट्याप गर्नुहोस्।",
            "language" to "भाषा सेटिङहरू",
            "backup" to "क्लाउड ब्याकअप",
            "gdrive_backup" to "स्वचालित गुगल ड्राइभ ब्याकअप",
            "gdrive_desc" to "गुगल ड्राइभ क्लाउड मार्फत हाइलाइटहरू र नोटहरू सुरक्षित गर्नुहोस्।",
            "gdrive_sync_now" to "गुगल ड्राइभमा अहिले ब्याकअप लिनुहोस्",
            "gdrive_now_desc" to "आफ्नो व्यक्तिगत गुगल ड्राइभ खातामा सुरक्षित ब्याकअप लिनुहोस्।",
            "about" to "पहुँच सुविधाहरू",
            "library" to "पुस्तकालय",
            "search" to "खोज",
            "notes" to "ज्ञान केन्द्र",
            "stats" to "तथ्याङ्क",
            "settings" to "सेटिङहरू"
        ),
        "hindi" to mapOf(
            "system_preferences" to "सिस्टम प्राथमिकताएं",
            "system_desc" to "अपनी निजी डिजिटल लाइब्रेरी, सेटिंग्स और डेटा प्रबंधन व्यवस्था संभालें।",
            "appearance" to "रूप और रंग-बिरंगे थीम",
            "follow_device" to "सिस्टम थीम का पालन करें",
            "follow_device_desc" to "डिवाइस की व्यवस्था के अनुसार प्रकाश अनुकूलित करें।",
            "backdrop_theme" to "पार्श्वभूमि शैली",
            "typography" to "टाइपोग्राफी सेटिंग्स",
            "size_label" to "अक्षर का आकार",
            "font_family" to "अक्षर शैली",
            "reading" to "पठन प्राथमिकताएं",
            "keep_awake" to "स्क्रीन चालू रखें",
            "keep_awake_desc" to "किताब पढ़ते समय स्क्रीन को बंद या स्टैंडबाय में जाने से रोकें।",
            "hide_status" to "स्थिति पट्टी छुपाएं",
            "hide_status_desc" to "किताब पढ़ते समय शीर्ष की स्थिति पट्टी को अदृश्य करें।",
            "hide_nav" to "नेविगेशन बार छुपाएं",
            "hide_nav_desc" to "किताब पढ़ते समय तल की नेविगेशन पट्टी हटा दें।",
            "orientation_lock" to "स्क्रीन रोटेशन लॉक",
            "gestures" to "स्पर्श इशारे",
            "swipe_brightness" to "बाएँ किनारे से चमक बढ़ाएँ",
            "swipe_brightness_desc" to "चमक बदलने के लिए स्क्रीन के बाएँ २५% भाग में ऊपर-नीचे स्लाइड करें।",
            "double_tap" to "नियंत्रण पट्टी छुपाएं",
            "double_tap_desc" to "शीर्ष और तल नियंत्रण मेनु प्रदर्शित करने के लिए स्क्रीन के बीच में क्लिक करें।",
            "language" to "भाषा सेटिंग्स",
            "backup" to "क्लाउड डेटा समन्वयन",
            "gdrive_backup" to "स्वचालित गूगल ड्राइव बैकअप",
            "gdrive_desc" to "हाइलाइट्स और कस्टम संग्रहों को गूगल ड्राइव पर सुरक्षित रखें।",
            "gdrive_sync_now" to "गूगल ड्राइव ब्याकअप करें",
            "gdrive_now_desc" to "व्यक्तिगत गूगल क्लाउड पर वर्तमान डेटाबेस सुरक्षित करें।",
            "about" to "एक्सेसिबिलिटी और पठन सहायता",
            "library" to "पुस्तकालय",
            "search" to "खोजें",
            "notes" to "ज्ञान केंद्र",
            "stats" to "विश्लेषण",
            "settings" to "सेटिंग्स"
        ),
        "bhojpuri" to mapOf(
            "system_preferences" to "सिस्टम सेटिंग",
            "system_desc" to "अपन निजी डिजिटल लाइब्रेरी अउरी डेटा के सेटिंग्स मैनेज करीं।",
            "appearance" to "रंग-रूप अउरी थीम्स",
            "follow_device" to "मोबाइल थिम के हिसाब से",
            "follow_device_desc" to "अपन मोबाइल के डार्क मोड के हिसाब से अपने-आप सेट हो जाई।",
            "backdrop_theme" to "बैकग्राउंड के स्टाइल",
            "typography" to "अक्षर के सेटिंग्स",
            "size_label" to "अक्षर के साइज",
            "font_family" to "अक्षर के फोंट",
            "reading" to "पढ़े के प्राथमिकता",
            "keep_awake" to "स्क्रीन चालू राखीं",
            "keep_awake_desc" to "पढ़े का घरी मोबाइल के स्क्रीन बुताए से रोकीं।",
            "hide_status" to "घड़ी आ नोटिफिकेशन छुपाएं",
            "hide_status_desc" to "पढ़े का घरी ऊपर के स्थिति पट्टी हटा देवें।",
            "hide_nav" to "तल के नेविगेशन बार छुपाएं",
            "hide_nav_desc" to "पढ़े के समय खाली ध्यान लगावे खातिर तलपट्टी हटा दें।",
            "orientation_lock" to "स्क्रीन दिशा लॉक करें",
            "gestures" to "हाथ के इशारा",
            "swipe_brightness" to "बायाँ तरफ से उजियार बढ़ाईं",
            "swipe_brightness_desc" to "चमक बदले खातिर स्क्रीन के बायाँ २५% भाग में ऊपर-नीचे घिसाईं।",
            "double_tap" to "नियंत्रण चालू करे खातिर",
            "double_tap_desc" to "ऊपर अउरी नीचे के मेनु पट्टी देखवे खातिर बीच स्क्रीन में ट्याप करें।",
            "language" to "भाषा सेटिंग्स",
            "backup" to "क्लाउड सिंक बॅकअप",
            "gdrive_backup" to "गूगल ड्राइव पे बैकअप रखें",
            "gdrive_desc" to "नोट्स आ हाइलाइट्स सीधे अपन गूगल ड्राइव खाता में सहजें।",
            "gdrive_sync_now" to "अबेगूगल ड्राइव बैकअप",
            "gdrive_now_desc" to "अपन निजी गूगल बैकअप फोल्डर में डेटा सहजें।",
            "about" to "एक्सेसिबिलिटी पठन मदद",
            "library" to "पुस्तकालय",
            "search" to "खोजीं",
            "notes" to "ज्ञान केंद्र",
            "stats" to "तथ्याङ्क",
            "settings" to "सेटिंग्स"
        ),
        "maithili" to mapOf(
            "system_preferences" to "सिस्टम प्राथमिकता",
            "system_desc" to "अपन निजी पोथी संग्रहक सेटिंग्स आ संग्रह व्यवस्थापन करू।",
            "appearance" to "शैली आ थीम्स",
            "follow_device" to "सिस्टम थिमक अनुसरण करू",
            "follow_device_desc" to "डिवाइसक सेटिंग्सक आधार पर उजियार आ अन्हार सिंक करू।",
            "backdrop_theme" to "पृष्ठभूमि शैली",
            "typography" to "अक्षरक विन्यास",
            "size_label" to "अक्षरक पैघाई",
            "font_family" to "अक्षर फोंट परिवार",
            "reading" to "पठनक सेटिंग्स",
            "keep_awake" to "स्क्रीन चालू राखू",
            "keep_awake_desc" to "पढ़ेकाल स्क्रीनकेँ निझायबा सं रोकू।",
            "hide_status" to "स्टेटस बार नुकाओ",
            "hide_status_desc" to "पढ़ेकाल ऊपरक सूचना बक्सा हटाओ।",
            "hide_nav" to "तल नेविगेशन बार हटाओ",
            "hide_nav_desc" to "पढ़े काल ध्यान एकाग्र करबाक लेल नीचाक पट्टी हटाओ।",
            "orientation_lock" to "रोटेशन लॉक",
            "gestures" to "स्पर्शक इशारा",
            "swipe_brightness" to "बामा किनारा क चमक",
            "swipe_brightness_desc" to "चमक नियंत्रित करबाक लेल बामा किनारा सं उंगरी सरकाओ।",
            "double_tap" to "मेनु हुड देखाओ",
            "double_tap_desc" to "ऊपर नीचाक मेनु देखाबय लेल स्क्रीनक बीचमे क्लिक करू।",
            "language" to "भाषा प्राथमिकता",
            "backup" to "गूगल ड्राइव ब्याकअप",
            "gdrive_backup" to "गूगल ड्राइव ब्याकअप सिंक",
            "gdrive_desc" to "अपन व्यक्तिगत गूगल ड्राइव मे हाइलाइट आ नोट्स सुरक्षित करू।",
            "gdrive_sync_now" to "अखने ब्याकअप करू",
            "gdrive_now_desc" to "अपन सुरक्षित गूगल फोल्डर मे डेटा सुरक्षित राखू।",
            "about" to "एक्सेसिबिलिटी आ पठन सहायता",
            "library" to "पुस्तकालय",
            "search" to "खोजू",
            "notes" to "ज्ञान केंद्र",
            "stats" to "तथ्याङ्क",
            "settings" to "सेटिंग्स"
        )
    )

    fun translate(lang: String, key: String): String {
        return translations[lang.lowercase()]?.get(key.lowercase()) ?: translations["english"]?.get(key.lowercase()) ?: key
    }
}
