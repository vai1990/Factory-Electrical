package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.LanguageSwitcherPills
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.HazardRed
import com.example.ui.theme.HazardRedContainer
import com.example.ui.theme.IndustrialBg
import com.example.ui.theme.IndustrialBorder
import com.example.ui.theme.IndustrialSurface
import com.example.ui.theme.IndustrialSurfaceElevated
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.OperationalGreenContainer
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary

@Composable
fun AuthScreen(
    language: AppLanguage,
    authError: String?,
    onLanguageChange: (AppLanguage) -> Unit,
    onClearError: () -> Unit,
    onLogin: (username: String, pin: String) -> Unit,
    onDemoLogin: (username: String, pin: String) -> Unit,
    onRegister: (name: String, username: String, pin: String, role: UserRole, department: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var isRegister by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.COLLEAGUE) }
    var department by remember { mutableStateOf("") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricBlue,
        unfocusedBorderColor = IndustrialBorder,
        focusedContainerColor = IndustrialBg,
        unfocusedContainerColor = IndustrialBg,
        focusedTextColor = SlateTextPrimary,
        unfocusedTextColor = SlateTextPrimary,
        focusedLabelColor = ElectricBlueBright,
        unfocusedLabelColor = SlateTextSecondary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IndustrialBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero industrial header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_factory_hero_1798358978051)
                } else null
                AsyncImage(
                    model = R.drawable.img_factory_hero_1798358978051,
                    contentDescription = "Industrial electrical control room",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    IndustrialBg.copy(alpha = 0.45f),
                                    IndustrialBg.copy(alpha = 0.72f),
                                    IndustrialBg
                                )
                            )
                        )
                )

                // Top language switcher inside safe area
                LanguageSwitcherPills(
                    current = language,
                    onSelect = onLanguageChange,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                )

                // Brand title overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElectricBlueContainer,
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.7f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = ElectricBlueBright,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = SlateTextPrimary
                        )
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Auth Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = IndustrialSurface,
                    border = BorderStroke(1.dp, IndustrialBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Login / Register Segmented Toggle
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = IndustrialBg,
                            border = BorderStroke(1.dp, IndustrialBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(false to strings.loginTab, true to strings.registerTab).forEach { (tabReg, label) ->
                                    val selected = isRegister == tabReg
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable {
                                                isRegister = tabReg
                                                onClearError()
                                            }
                                            .testTag(if (tabReg) "auth_tab_register" else "auth_tab_login"),
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selected) ElectricBlue else Color.Transparent
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color.White else SlateTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isRegister) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; onClearError() },
                                label = { Text(strings.fullName) },
                                leadingIcon = { Icon(Icons.Outlined.Badge, null) },
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_name_input")
                            )
                        }

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it; onClearError() },
                            label = { Text(strings.username) },
                            leadingIcon = { Icon(Icons.Outlined.Person, null) },
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_username_input")
                        )

                        OutlinedTextField(
                            value = pin,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) { pin = it; onClearError() } },
                            label = { Text(strings.pin4Digit) },
                            leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_pin_input")
                        )

                        if (isRegister) {
                            Text(
                                text = strings.roleLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = SlateTextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RoleSelectCard(
                                    label = strings.roleElectrician,
                                    selected = role == UserRole.ELECTRICIAN,
                                    accent = ElectricBlue,
                                    container = ElectricBlueContainer,
                                    icon = Icons.Outlined.Engineering,
                                    onClick = { role = UserRole.ELECTRICIAN },
                                    modifier = Modifier.weight(1f).testTag("role_electrician")
                                )
                                RoleSelectCard(
                                    label = strings.roleColleague,
                                    selected = role == UserRole.COLLEAGUE,
                                    accent = OperationalGreen,
                                    container = OperationalGreenContainer,
                                    icon = Icons.Outlined.SupportAgent,
                                    onClick = { role = UserRole.COLLEAGUE },
                                    modifier = Modifier.weight(1f).testTag("role_colleague")
                                )
                            }

                            OutlinedTextField(
                                value = department,
                                onValueChange = { department = it; onClearError() },
                                label = { Text(strings.departmentLine) },
                                leadingIcon = { Icon(Icons.Outlined.Factory, null) },
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("register_dept_input")
                            )
                        }

                        if (!authError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = HazardRedContainer,
                                border = BorderStroke(1.dp, HazardRed.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = authError,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HazardRed
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isRegister) {
                                    onRegister(name, username, pin, role, department)
                                } else {
                                    onLogin(username, pin)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_submit_button")
                        ) {
                            Text(
                                text = if (isRegister) strings.registerBtn else strings.loginBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Quick Demo Logins
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = IndustrialSurface,
                    border = BorderStroke(1.dp, IndustrialBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.quickDemoLogins,
                            style = MaterialTheme.typography.titleSmall,
                            color = SlateTextSecondary
                        )
                        DemoLoginCard(
                            name = "Vikram Deshmukh",
                            creds = "electrician / 1234",
                            roleText = strings.roleElectrician,
                            accent = ElectricBlue,
                            onClick = { onDemoLogin("electrician", "1234") },
                            tag = "demo_login_electrician"
                        )
                        DemoLoginCard(
                            name = "Ramesh Patil · Extrusion Line 2",
                            creds = "ramesh / 1234",
                            roleText = strings.roleColleague,
                            accent = OperationalGreen,
                            onClick = { onDemoLogin("ramesh", "1234") },
                            tag = "demo_login_ramesh"
                        )
                        DemoLoginCard(
                            name = "Suresh Shinde · Packaging Line 1",
                            creds = "suresh / 1234",
                            roleText = strings.roleColleague,
                            accent = OperationalGreen,
                            onClick = { onDemoLogin("suresh", "1234") },
                            tag = "demo_login_suresh"
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RoleSelectCard(
    label: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) container else IndustrialBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else IndustrialBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) accent else SlateTextSecondary)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) SlateTextPrimary else SlateTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DemoLoginCard(
    name: String,
    creds: String,
    roleText: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = IndustrialSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = SlateTextPrimary
                )
                Text(
                    text = roleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = IndustrialBg,
                border = BorderStroke(1.dp, IndustrialBorder)
            ) {
                Text(
                    text = creds,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTextPrimary
                )
            }
        }
    }
}
