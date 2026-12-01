package com.devekene.zapapply.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.devekene.zapapply.domain.model.UserSliceState
import com.devekene.zapapply.ui.state.MainTab
import com.devekene.zapapply.ui.theme.Indigo50
import com.devekene.zapapply.ui.theme.Indigo600
import com.devekene.zapapply.ui.theme.Indigo700
import com.devekene.zapapply.ui.theme.PureWhite
import com.devekene.zapapply.ui.theme.Rose600
import com.devekene.zapapply.ui.theme.Slate200
import com.devekene.zapapply.ui.theme.Slate500
import com.devekene.zapapply.ui.theme.Slate600
import com.devekene.zapapply.ui.theme.Slate900

@Composable
fun ZapTopAppBar(
    userSlice: UserSliceState,
    unreadNotificationCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenMembership: () -> Unit,
    onOpenAccountDetails: () -> Unit,
    onSignIn: () -> Unit = {},
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PureWhite,
        shadowElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("brand_logo")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(Indigo600, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Zap.AI lightning logo",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Zap.AI",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Slate900
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    MembershipTierPill(
                        tier = userSlice.membershipTier,
                        onClick = onOpenMembership
                    )
                    Spacer(modifier = Modifier.width(2.dp))

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_bell_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge(
                                        containerColor = Rose600,
                                        contentColor = PureWhite
                                    ) {
                                        Text(
                                            text = if (unreadNotificationCount > 9) "9+" else unreadNotificationCount.toString(),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Slate900
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("profile_menu_button")
                        ) {
                            if (userSlice.isAuthenticated) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Indigo50)
                                        .border(1.5.dp, Indigo600, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = userSlice.initials,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Indigo700
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.AccountCircle,
                                    contentDescription = "Profile",
                                    tint = Slate900,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier
                                .background(PureWhite)
                                .width(250.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (userSlice.isAuthenticated) userSlice.fullName else "Account",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (userSlice.isAuthenticated) {
                                        userSlice.email
                                    } else {
                                        "Sign in to sync your profile & applications"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userSlice.membershipTier.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Indigo600,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            HorizontalDivider(color = Slate200)
                            DropdownMenuItem(
                                text = { Text("View Account Details") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Person, contentDescription = null)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenAccountDetails()
                                },
                                modifier = Modifier.testTag("menu_account_details")
                            )
                            DropdownMenuItem(
                                text = { Text("Upgrade Membership") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = Indigo600)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenMembership()
                                },
                                modifier = Modifier.testTag("menu_upgrade_membership")
                            )
                            HorizontalDivider(color = Slate200)
                            if (userSlice.isAuthenticated) {
                                DropdownMenuItem(
                                    text = { Text("Log Out", color = Rose600) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = Rose600)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onLogout()
                                    },
                                    modifier = Modifier.testTag("menu_logout")
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Log In with Google", color = Indigo600, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, tint = Indigo600)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSignIn()
                                    },
                                    modifier = Modifier.testTag("menu_login_google")
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign Up with Google", color = Indigo700, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = Indigo700)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSignIn()
                                    },
                                    modifier = Modifier.testTag("menu_signup_google")
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = Slate200)
        }
    }
}

private fun tabIcons(tab: MainTab): Pair<ImageVector, ImageVector> = when (tab) {
    MainTab.TAILOR -> Icons.Rounded.AutoFixHigh to Icons.Outlined.AutoFixHigh
    MainTab.JOBS -> Icons.Rounded.Work to Icons.Outlined.WorkOutline
    MainTab.PROFILE -> Icons.Rounded.Person to Icons.Outlined.Person
    MainTab.MORE -> Icons.Rounded.Apps to Icons.Outlined.Apps
}

@Composable
fun ZapBottomNavigationBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("bottom_nav_container")
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f)),
            shadowElevation = 6.dp
        ) {
            NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val (selectedIcon, unselectedIcon) = tabIcons(tab)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.testTag("bottom_tab_${tab.route}"),
                        icon = {
                            Icon(
                                imageVector = if (selected) selectedIcon else unselectedIcon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimary,
                            indicatorColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                            unselectedIconColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.74f),
                            unselectedTextColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.74f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ZapNavigationRail(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = PureWhite
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val (selectedIcon, unselectedIcon) = tabIcons(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("rail_tab_${tab.route}"),
                icon = {
                    Icon(
                        imageVector = if (selected) selectedIcon else unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Indigo600,
                    selectedTextColor = Indigo600,
                    indicatorColor = Indigo50,
                    unselectedIconColor = Slate500,
                    unselectedTextColor = Slate500
                )
            )
        }
    }
}
