package com.example.finalproject.presentation.Screen

import android.annotation.SuppressLint
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.example.finalproject.R
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import com.example.finalproject.presentation.Navigation.Screens
import com.example.finalproject.presentation.ViewModel.HomeViewModel
import com.example.finalproject.presentation.ViewModel.ThreadViewModel
import com.example.finalproject.presentation.ViewModel.UserViewModel
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import com.google.firebase.auth.FirebaseAuth
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@RequiresApi(Build.VERSION_CODES.O)
fun timestampToReadableTimeFollowing(timestamp: String): String {
    val instant = Instant.ofEpochMilli(timestamp.toLong())
    val formatter = DateTimeFormatter.ofPattern("hh:mm a, dd-MMM-y")
        .withZone(ZoneId.systemDefault())
    return formatter.format(instant)
}

@Composable
fun followingThreadsScreen(
    navController: NavController,
    homeViewModel: HomeViewModel,
    threadViewModel: ThreadViewModel,
    userViewModel: UserViewModel? = null
) {
    val feedState by homeViewModel.feedState.collectAsStateWithLifecycle()
    val userResource = userViewModel?.userData?.collectAsStateWithLifecycle()?.value

    var isRefreshing by remember { mutableStateOf(false) }
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isRefreshing)
    val context = LocalContext.current

    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    LaunchedEffect(currentUserId) {
        currentUserId?.let { uid ->
            userViewModel?.listenToUser(uid, context)
        }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            homeViewModel.refreshData()
            isRefreshing = false
        }
    }

    val currentUser = if (userResource is Resource.Success) {
        (userResource as Resource.Success<User>).data
    } else null

    Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
        SwipeRefresh(
            state = swipeRefreshState,
            onRefresh = {
                Log.d("SwipeRefresh", "onRefresh called")
                isRefreshing = true
            },
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (feedState) {
                    is Resource.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    is Resource.Success -> {
                        val threadAndUser = (feedState as Resource.Success<List<Pair<PostData, User>>>).data ?: emptyList()
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            ) {
                                AsyncImage(
                                    model = currentUser?.imageUrl,
                                    contentDescription = "Profile image",
                                    placeholder = painterResource(R.drawable.profile_image),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = currentUser?.userName ?: "Guest",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "What's new?",
                                        fontSize = 14.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                            LazyColumn(
                                modifier = Modifier.padding(top = 10.dp)
                            ) {
                                items(threadAndUser) { pair ->
                                    HorizontalDivider()
                                    threadItem(pair.first, pair.second, navController, threadViewModel)
                                }
                            }
                        }
                    }
                    is Resource.Error -> {
                        Text(
                            text = (feedState as Resource.Error<List<Pair<PostData, User>>>).message ?: "Error loading feed",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("NewApi")
@Composable
fun threadItemFollowingThreads(threadData: PostData, user: User, navController: NavController) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(user.imageUrl).build(),
                    contentDescription = "Profile image",
                    placeholder = painterResource(R.drawable.profile_image),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            navController.navigate(Screens.OtherProfile.route + "/${user.uid}")
                        },
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = user.userName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Text(
                text = threadData.timestamp,
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .align(Alignment.CenterVertically)
            )
        }

        Column(
            modifier = Modifier.padding(start = 40.dp, end = 10.dp)
        ) {
            Text(
                text = threadData.caption,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (!threadData.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = threadData.imageUrl,
                    contentDescription = "Thread image",
                    placeholder = painterResource(R.drawable.profile_image),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
