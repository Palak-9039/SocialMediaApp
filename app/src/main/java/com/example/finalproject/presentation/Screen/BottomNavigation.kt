package com.example.finalproject.presentation.Screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.finalproject.presentation.Navigation.BottomIcon
import com.example.finalproject.presentation.Navigation.Screens

@Composable
fun bottomNavigation(navController: NavController){
    Scaffold(
        bottomBar = { myBottomBar(navController) }
    ){
        LazyColumn(modifier = Modifier.padding(it)){

        }
    }
}


@Composable
fun myBottomBar(navController: NavController) {
    val backStack = navController.currentBackStackEntryAsState().value
    val currentRoute = backStack?.destination?.route

    val listOfIcon = listOf(
        BottomIcon(
            title = "Home",
            route = Screens.Home.route,
            icon = Icons.Default.Home
        ),
        BottomIcon(
            title = "Search",
            route = Screens.Search.route,
            icon = Icons.Default.Search
        ),
        BottomIcon(
            title = "Add",
            route = Screens.AddThread.route,
            icon = Icons.Filled.Add
        ),
        BottomIcon(
            title = "Notifications",
            route = Screens.Notification.route,
            icon = Icons.Default.Notifications
        ),
        BottomIcon(
            title = "Profile",
            route = Screens.Profile.route,
            icon = Icons.Default.AccountCircle
        )
    )

    Column {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        )

        NavigationBar(
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.height(70.dp)
        ) {
            listOfIcon.forEach { item ->
                val isSelected = currentRoute == item.route

                NavigationBarItem(
                    selected = isSelected,
                    onClick = {
                        if (currentRoute != item.route) {
                            navController.navigate(item.route) {
                                // Pop up to the start destination to avoid building a huge stack
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            // High contrast for selected, subtle for unselected
                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    label = null,
                    alwaysShowLabel = false,
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    }
}