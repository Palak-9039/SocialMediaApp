@file:Suppress("DEPRECATION")

package com.example.finalproject.presentation.Screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabPosition
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.finalproject.presentation.ViewModel.HomeViewModel
import com.example.finalproject.presentation.ViewModel.ThreadViewModel
import com.example.finalproject.presentation.ViewModel.UserViewModel
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    navController: NavController,
    homeViewModel: HomeViewModel,
    threadViewModel: ThreadViewModel,
    userViewModel: UserViewModel
) {
    val pagerState: PagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(bottomBar = { myBottomBar(navController) }) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(it)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                indicator = { tabPositions: List<TabPosition> ->
                    TabRowDefaults.Indicator(
                        modifier = Modifier.tabIndicatorOffset(
                            currentTabPosition = tabPositions[pagerState.currentPage]
                        ),
                        color = Color.White
                    )
                }
            ) {
                Tab(
                    text = {
                        Text(
                            "for you",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    selected = pagerState.currentPage == 0,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    modifier = Modifier.padding(10.dp)
                )
                Tab(
                    text = {
                        Text(
                            "Following",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    selected = pagerState.currentPage == 1,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    modifier = Modifier.padding(10.dp)
                )
            }

            HorizontalPager(state = pagerState) { page ->
                when (page) {
                    0 -> Home(navController, homeViewModel, threadViewModel, userViewModel)
                    1 -> followingThreadsScreen(navController, homeViewModel, threadViewModel, userViewModel)
                }
            }
        }
    }
}
