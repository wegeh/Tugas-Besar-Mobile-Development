package com.example.purritify.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NavigationBar(
    currentRoute: String,
    onHomeClick: () -> Unit,
    onLibraryClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Color.Black),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem(
            icon = Icons.Outlined.Home,
            activeIcon = Icons.Filled.Home,
            label = "Home",
            isSelected = currentRoute == "home",
            onClick = onHomeClick
        )
        NavItem(
            icon = Icons.Outlined.LibraryMusic,
            activeIcon = Icons.Filled.LibraryMusic,
            label = "Library",
            isSelected = currentRoute == "library",
            onClick = onLibraryClick
        )
        NavItem(
            icon = Icons.Outlined.Person,
            activeIcon = Icons.Filled.Person,
            label = "Profile",
            isSelected = currentRoute == "profile",
            onClick = onProfileClick
        )
    }
}

@Composable
fun NavItem(
    icon: ImageVector,
    activeIcon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 30.dp)
            .wrapContentWidth()
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        val currentIcon = if (isSelected) activeIcon else icon

        Icon(
            imageVector = currentIcon,
            contentDescription = label,
            modifier = Modifier.size(23.dp),
            tint = if (isSelected) Color.White else Color.LightGray
        )
        Text(
            text = label,
            color = if (isSelected) Color.White else Color.LightGray,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
        )
    }
}
