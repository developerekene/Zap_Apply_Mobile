package com.devekene.zapapply.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.AuthProvider
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.domain.util.ExperienceCalculator
import com.devekene.zapapply.ui.state.AuthMode
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Rose600
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate50
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthModalSheet(
    mode: AuthMode,
    onSwitchMode: (AuthMode) -> Unit,
    onDismiss: () -> Unit,
    onLoginSubmit: (email: String, password: String) -> Unit,
    onSignupSubmit: (firstName: String, lastName: String, email: String, regDate: String) -> Unit,
    onSocialAuth: (AuthProvider) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var firstName by remember(mode) { mutableStateOf("") }
    var lastName by remember(mode) { mutableStateOf("") }
    var email by remember(mode) { mutableStateOf("") }
    val registrationDate = remember(mode) { ExperienceCalculator.todayIsoDate() }
    var password by remember(mode) { mutableStateOf("") }
    var confirmPassword by remember(mode) { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var agreedToTerms by remember(mode) { mutableStateOf(false) }
    var localError by remember(mode) { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Indigo600, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (mode == AuthMode.LOGIN) "Welcome Back to Zap.AI" else "Create Free Account",
                        style = MaterialTheme.typography.titleLarge,
                        color = Slate900
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("auth_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close authentication", tint = Slate600)
                }
            }

            Text(
                text = if (mode == AuthMode.LOGIN) {
                    "Log in to unlock CV upload, ATS matching, and your Application Tracker."
                } else {
                    "Start with Silver Mode (Free) — tailor your CVs with exact verified experience."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Slate600,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
            )

            if (localError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = com.devekene.zapapply.ui.theme.Rose50,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = Rose600,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (mode == AuthMode.SIGNUP) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it; localError = null },
                        label = { Text("First Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("signup_first_name")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it; localError = null },
                        label = { Text("Last Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("signup_last_name")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; localError = null },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_input")
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (mode == AuthMode.SIGNUP) {
                OutlinedTextField(
                    value = registrationDate,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date of Registration") },
                    leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_reg_date")
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; localError = null },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.testTag("toggle_password_visibility")
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_password_input")
            )

            if (mode == AuthMode.SIGNUP) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; localError = null },
                    label = { Text("Confirm Password") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                            modifier = Modifier.testTag("toggle_confirm_password_visibility")
                        ) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password"
                            )
                        }
                    },
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signup_confirm_password_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { agreedToTerms = !agreedToTerms }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = agreedToTerms,
                        onCheckedChange = { agreedToTerms = it },
                        colors = CheckboxDefaults.colors(checkedColor = Indigo600),
                        modifier = Modifier.testTag("signup_terms_checkbox")
                    )
                    Text(
                        text = "I agree to the Terms and Conditions",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate900
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (mode == AuthMode.LOGIN) {
                        when {
                            !email.contains("@") -> localError = "Enter a valid email address."
                            password.length < 6 -> localError = "Password must be at least 6 characters."
                            else -> onLoginSubmit(email, password)
                        }
                    } else {
                        when {
                            firstName.isBlank() || lastName.isBlank() -> localError = "Enter your first and last name."
                            !email.contains("@") -> localError = "Enter a valid email address."
                            password.length < 6 -> localError = "Password must be at least 6 characters."
                            password != confirmPassword -> localError = "Passwords do not match."
                            !agreedToTerms -> localError = "You must agree to the Terms and Conditions."
                            else -> onSignupSubmit(firstName, lastName, email, registrationDate)
                        }
                    }
                },
                enabled = mode == AuthMode.LOGIN || agreedToTerms,
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_submit_button")
            ) {
                Text(
                    text = if (mode == AuthMode.LOGIN) "Log In" else "Create Free Account",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Slate200)
                Text(
                    text = "  OR CONTINUE WITH  ",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Slate200)
            }
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onSocialAuth(AuthProvider.GOOGLE) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auth_google_button")
                ) {
                    Text("Google", color = Slate900, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { onSocialAuth(AuthProvider.FACEBOOK) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auth_facebook_button")
                ) {
                    Text("Facebook", color = Slate900, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        onSwitchMode(if (mode == AuthMode.LOGIN) AuthMode.SIGNUP else AuthMode.LOGIN)
                    },
                    modifier = Modifier.testTag("auth_switch_mode_button")
                ) {
                    Text(
                        text = if (mode == AuthMode.LOGIN) {
                            "Not a member yet? Sign Up"
                        } else {
                            "Already have an account? Log In"
                        },
                        color = Indigo600,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailsSheet(
    userSlice: UserSliceState,
    onDismiss: () -> Unit,
    onUpgradeMembership: () -> Unit,
    onLogout: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Account Details",
                    style = MaterialTheme.typography.titleLarge,
                    color = Slate900
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close account details", tint = Slate600)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Slate50,
                border = BorderStroke(1.dp, Slate200),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Indigo50),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userSlice.initials,
                            style = MaterialTheme.typography.titleMedium,
                            color = Indigo700
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = userSlice.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Slate900
                        )
                        Text(
                            text = userSlice.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            AccountDetailRow(Icons.Outlined.CalendarToday, "Registration Date", userSlice.registrationDate.ifBlank { "Today" })
            AccountDetailRow(Icons.Outlined.Badge, "Sign-In Method", userSlice.provider.label)
            AccountDetailRow(Icons.Rounded.WorkspacePremium, "Active Membership", userSlice.membershipTier.badgeLabel)

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    onDismiss()
                    onUpgradeMembership()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Indigo600),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("account_upgrade_button")
            ) {
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage / Upgrade Membership")
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onLogout,
                border = BorderStroke(1.dp, Rose600),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("account_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = Rose600, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out", color = Rose600, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AccountDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Slate600, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Slate600)
        }
        Text(value, style = MaterialTheme.typography.titleSmall, color = Slate900)
    }
}
