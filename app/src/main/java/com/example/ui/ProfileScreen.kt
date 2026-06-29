package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settingsMap by viewModel.settingsMap.collectAsState()

    val lang = settingsMap["app_language"] ?: "fa"
    val isFarsi = lang == "fa"

    val currentName = settingsMap["user_name"] ?: "حسن عزیزی"
    val currentAvatar = settingsMap["profile_pic"] ?: "avatar_1"
    val currentPin = settingsMap["app_pin"] ?: ""
    val isNotificationEnabled = (settingsMap["is_notification_enabled"] ?: "true") == "true"
    val currentTheme = settingsMap["app_theme"] ?: "dark"

    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    var pinSetupInput by remember(currentPin) { mutableStateOf(currentPin) }

    var showBackupDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    val avatars = listOf("avatar_1", "avatar_2", "avatar_3", "avatar_4")

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Not persistable
            }
            viewModel.saveSettingValue("profile_pic", uri.toString())
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 90.dp)
    ) {
        // Title
        item {
            Text(
                text = if (isFarsi) "پروفایل و تنظیمات" else "Profile & Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // Profile & Name Editing Block
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (isFarsi) "تصویر پروفایل" else "Profile Picture",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    // Large avatar display
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (currentAvatar.startsWith("content://") || currentAvatar.startsWith("file://")) {
                            AsyncImage(
                                model = currentAvatar,
                                contentDescription = "Profile",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = when (currentAvatar) {
                                    "avatar_1" -> Icons.Default.Person
                                    "avatar_2" -> Icons.Default.Face
                                    "avatar_3" -> Icons.Default.Psychology
                                    else -> Icons.Default.AccountCircle
                                },
                                contentDescription = "Profile",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                    }

                    // Selection area
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isFarsi) "انتخاب آواتار پیش‌فرض:" else "Select Preset Avatar:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            avatars.forEach { avatar ->
                                val selected = currentAvatar == avatar
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        )
                                        .clickable { viewModel.saveSettingValue("profile_pic", avatar) }
                                        .testTag("avatar_$avatar"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when (avatar) {
                                            "avatar_1" -> Icons.Default.Person
                                            "avatar_2" -> Icons.Default.Face
                                            "avatar_3" -> Icons.Default.Psychology
                                            else -> Icons.Default.AccountCircle
                                        },
                                        contentDescription = avatar,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }

                        // Choose from phone button
                        OutlinedButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .testTag("select_from_gallery_button")
                        ) {
                            Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = "گالری")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = if (isFarsi) "انتخاب عکس دلخواه از گالری گوشی" else "Pick Photo from Gallery")
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    // Username Edit Field
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(if (isFarsi) "نام کاربر" else "User Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_input")
                    )

                    Button(
                        onClick = {
                            if (nameInput.trim().isNotEmpty()) {
                                viewModel.saveSettingValue("user_name", nameInput.trim())
                                Toast.makeText(context, if (isFarsi) "مشخصات پروفایل با موفقیت ذخیره شد" else "Profile details saved", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "ذخیره")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = if (isFarsi) "ذخیره تغییرات مشخصات" else "Save Profile Info")
                    }
                }
            }
        }

        // App Security & PIN block
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isFarsi) "امنیت و قفل رمز برنامه" else "Security & App Lock",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = if (isFarsi) "برای محافظت از اطلاعات خود، یک رمز عبور ۴ رقمی عددی تنظیم کنید." else "Set a 4-digit numerical PIN to protect your information.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = pinSetupInput,
                        onValueChange = {
                            if (it.length <= 4 && it.all { char -> char.isDigit() }) {
                                pinSetupInput = it
                            }
                        },
                        label = { Text(if (isFarsi) "رمز عبور ۴ رقمی (PIN)" else "4-Digit PIN") },
                        placeholder = { Text("مثال: ۱۲۳۴") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_setup_input")
                    )

                    // Big professional save PIN button
                    Button(
                        onClick = {
                            if (pinSetupInput.length == 4) {
                                viewModel.saveSettingValue("app_pin", pinSetupInput)
                                Toast.makeText(context, if (isFarsi) "رمز عبور با موفقیت ذخیره و فعال شد" else "PIN updated successfully", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, if (isFarsi) "رمز عبور باید دقیقاً ۴ رقم باشد" else "PIN must be exactly 4 digits", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("save_pin_button")
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = "قفل")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isFarsi) "ذخیره و فعال‌سازی رمز عبور" else "Save & Enable PIN")
                    }

                    if (currentPin.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                viewModel.saveSettingValue("app_pin", "")
                                pinSetupInput = ""
                                Toast.makeText(context, if (isFarsi) "قفل رمز عبور با موفقیت غیرفعال شد" else "PIN disabled successfully", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("disable_pin_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.LockOpen, contentDescription = "غیرفعال‌سازی")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isFarsi) "حذف و غیرفعال‌سازی قفل رمز" else "Disable & Remove PIN")
                        }
                    }
                }
            }
        }

        // Toggles list
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = if (isFarsi) "تنظیمات عمومی" else "General Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Theme Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = if (isFarsi) "حالت تاریک (Dark Mode)" else "Dark Theme")
                        Switch(
                            checked = currentTheme == "dark",
                            onCheckedChange = { isDark ->
                                viewModel.saveSettingValue("app_theme", if (isDark) "dark" else "light")
                            },
                            modifier = Modifier.testTag("theme_switch")
                        )
                    }

                    Divider()

                    // Language Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = if (isFarsi) "زبان فارسی" else "Persian Language")
                        Switch(
                            checked = lang == "fa",
                            onCheckedChange = { isFa ->
                                viewModel.saveSettingValue("app_language", if (isFa) "fa" else "en")
                            },
                            modifier = Modifier.testTag("language_switch")
                        )
                    }

                    Divider()

                    // Notifications Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = if (isFarsi) "فعال‌سازی نوتیفیکیشن‌ها" else "Enable Notifications")
                        Switch(
                            checked = isNotificationEnabled,
                            onCheckedChange = { isEnabled ->
                                viewModel.saveSettingValue("is_notification_enabled", isEnabled.toString())
                            },
                            modifier = Modifier.testTag("notifications_switch")
                        )
                    }

                    Divider()

                    // Currency indicator (Strictly Toman)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = if (isFarsi) "واحد پول" else "Currency")
                        Text(
                            text = if (isFarsi) "تومان (Toman)" else "Toman",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Backup & Restore Block
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isFarsi) "پشتیبان‌گیری و همگام‌سازی" else "Backup & Data Recovery",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showBackupDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_backup_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "صادرات")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isFarsi) "بکاپ آفلاین" else "Export JSON")
                        }

                        Button(
                            onClick = { showRestoreDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_backup_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Upload, contentDescription = "واردات", tint = Color.Black)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isFarsi) "بازیابی بکاپ" else "Restore", color = Color.Black)
                        }
                    }
                }
            }
        }

        // About the App Block (Developer Info)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Logo Image Circle
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.faravahar_life_logo_1782759485813),
                            contentDescription = "Faravahar Life Logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Text(
                        text = if (isFarsi) "درباره برنامه مدیریت زندگی" else "About Life Management App",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = if (isFarsi) {
                            "اپلیکیشن مدیریت زندگی، راهکاری جامع و کاملاً آفلاین جهت ثبت و مدیریت هزینه‌ها، درآمدها، محاسبات مالی و تنظیم یادآورهای مهم روزانه است.\n\nاین سامانه با هدف ارتقای بهره‌وری شخصی توسعه داده شده و تمامی داده‌های شما با امنیت کامل در داخل گوشی ذخیره می‌شوند."
                        } else {
                            "Life Management App is a comprehensive, fully offline solution for tracking expenses, income, financial calculations, and setting important daily reminders.\n\nBuilt to empower personal productivity, all your data is securely stored on your own device."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isFarsi) "شرکت توسعه فناوری و اطلاعات فروهر" else "Faravahar IT Development Company",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isFarsi) "برنامه‌نویس و طراح: حسن عزیزی" else "Lead Developer: Hassan Azizi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "نسخه برنامه: ۱.۲.۰ (نسخه پایدار تجاری)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Instagram Button
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/hassan.azizii"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f).testTag("instagram_link_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "اینستاگرام")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = if (isFarsi) "اینستاگرام" else "Instagram", fontSize = 11.sp)
                        }

                        // Website Button
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://fara-tech.com"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f).testTag("website_link_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Language, contentDescription = "وبسایت")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = if (isFarsi) "سایت فروهر" else "fara-tech.com", fontSize = 11.sp)
                        }
                    }

                    Text(
                        text = "Copyright © 2026 Faravahar. All Rights Reserved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }

    // 1. Export JSON Dialog
    if (showBackupDialog) {
        val backupJson = viewModel.exportBackupJson()
        Dialog(onDismissRequest = { showBackupDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isFarsi) "کد پشتیبان شما آماده است" else "Backup JSON Code",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = backupJson,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .testTag("backup_text_area"),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp)
                    )

                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Faravahar Finance Backup", backupJson)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, if (isFarsi) "بکاپ در حافظه کپی شد" else "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            showBackupDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_backup_button")
                    ) {
                        Text(if (isFarsi) "کپی کردن کد پشتیبان" else "Copy Backup Code")
                    }

                    TextButton(onClick = { showBackupDialog = false }) {
                        Text(if (isFarsi) "بستن" else "Close")
                    }
                }
            }
        }
    }

    // 2. Restore/Import JSON Dialog
    if (showRestoreDialog) {
        var restoreCodeInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showRestoreDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isFarsi) "بازیابی اطلاعات از بکاپ" else "Restore from Backup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = restoreCodeInput,
                        onValueChange = { restoreCodeInput = it },
                        label = { Text(if (isFarsi) "کد پشتیبان (JSON) را اینجا وارد کنید" else "Paste JSON code here") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .testTag("restore_input_area"),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp)
                    )

                    Button(
                        onClick = {
                            if (viewModel.importBackupJson(restoreCodeInput)) {
                                Toast.makeText(context, if (isFarsi) "بازیابی اطلاعات با موفقیت انجام شد!" else "Restored successfully!", Toast.LENGTH_SHORT).show()
                                showRestoreDialog = false
                            } else {
                                Toast.makeText(context, if (isFarsi) "خطا در فرمت کپی پشتیبان!" else "Invalid backup code format!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_restore_button")
                    ) {
                        Text(if (isFarsi) "اعمال بازیابی اطلاعات" else "Restore Data")
                    }

                    TextButton(onClick = { showRestoreDialog = false }) {
                        Text(if (isFarsi) "بستن" else "Close")
                    }
                }
            }
        }
    }
}
