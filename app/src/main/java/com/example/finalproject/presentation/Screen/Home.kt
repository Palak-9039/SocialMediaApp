package com.example.finalproject.presentation.Screen

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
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
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.example.finalproject.R
import com.example.finalproject.data.local.SharedPref
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import com.example.finalproject.presentation.Navigation.Screens
import com.example.finalproject.presentation.ViewModel.HomeViewModel
import com.example.finalproject.presentation.ViewModel.ThreadViewModel
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale


@SuppressLint("NewApi")
fun timestampToReadableTime(timestamp: String): String {
    return try {
        val formatter = DateTimeFormatter.ISO_DATE_TIME
        val dateTime = LocalDateTime.parse(timestamp, formatter)
        val now = LocalDateTime.now(ZoneOffset.UTC)
        val duration = Duration.between(dateTime, now)

        when {
            duration.toMinutes() < 1 -> "Just now"
            duration.toMinutes() < 60 -> "${duration.toMinutes()} minutes ago"
            duration.toHours() < 24 -> "${duration.toHours()} hours ago"
            duration.toDays() < 7 -> "${duration.toDays()} days ago"
            else -> dateTime.format(
                DateTimeFormatter.ofPattern(
                    "MMM dd",
                    Locale.getDefault()
                )
            )
        }
    } catch (e: Exception) {
        // Handle parsing errors
        e.printStackTrace()
        "Invalid Date"
    }
}

@Composable
fun Home(
    navController: NavController,
    homeViewModel: HomeViewModel,
    threadViewModel: ThreadViewModel
) {


    val isLoading by homeViewModel.isLoading.observeAsState()
    val threadAndUser by homeViewModel.threadAndUser.observeAsState(emptyList())

    var isRefreshing by remember { mutableStateOf(false) }
    val swipeRefreshState = rememberSwipeRefreshState(isRefreshing = isRefreshing)

    val context = LocalContext.current


    var userName by remember { mutableStateOf(SharedPref.getUserName(context)) }
    var imageRef by remember { mutableStateOf(SharedPref.getImage(context)) }

    val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

    val databaseRef = remember {
        FirebaseDatabase.getInstance()
            .getReference("users")
            .child(userId)
    }

    DisposableEffect(userId) {

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val newUsername = snapshot.child("userName").getValue(String::class.java)
                val newImage = snapshot.child("imageUrl").getValue(String::class.java)
                val newName = snapshot.child("name").getValue(String::class.java)


                if (newUsername != null) {
                    userName = newUsername
                    SharedPref.saveUsername(context, newUsername)
                }
                if (newImage != null) {
                    imageRef = newImage
                    SharedPref.saveImage(context, newImage)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("Profile Update", "Failed to fetch user data", error.toException())
            }
        }


        databaseRef.addValueEventListener(listener)

        onDispose {
            databaseRef.removeEventListener(listener)
        }
    }


    LaunchedEffect(isRefreshing) {
        Log.d("SwipeRefresh", "isRefreshing: $isRefreshing")
        Log.d("SwipeRefresh", "swipeRefreshState.isRefreshing: ${swipeRefreshState.isRefreshing}")
        if (isRefreshing) {
            homeViewModel.refreshData()
            isRefreshing = false
        }
    }
    Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
        SwipeRefresh(
            state = swipeRefreshState,
            onRefresh = {
                Log.d("SwipeRefresh", "onRefresh called")
                isRefreshing = true
            },
            modifier = Modifier
                .fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                if (isLoading == true) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            AsyncImage(
                                model = imageRef,
                                contentDescription = "Profile image",
                                placeholder = painterResource(R.drawable.profile_image),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.FillBounds
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = userName ?: "Guest",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "What's new?",
                                    fontSize = 16.sp,
                                    color = Color.DarkGray
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .padding(top = 10.dp)
                        ) {
                            items(threadAndUser) { pair ->
                                HorizontalDivider()
                                threadItem(pair.first, pair.second, navController, threadViewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("NewApi")
@Composable
fun threadItem(
    threadData: PostData,
    user: User,
    navController: NavController,
    threadViewModel: ThreadViewModel
) {
    var isLiked by remember { mutableStateOf(false) }
    var likeCount by remember { mutableStateOf(0) }
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    LaunchedEffect(threadData) {
        isLiked = currentUserId?.let { threadData.likes[it] == true } ?: false
        likeCount = threadData.likes.count { it.value }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Section
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(user.imageUrl).build(),
                contentDescription = "Profile",
                placeholder = painterResource(R.drawable.profile_image),
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable { navController.navigate(Screens.OtherProfile.route + "/${user.uid}") },
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
            ) {
                Text(
                    text = user.userName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
                Text(
                    text = timestampToReadableTime(threadData.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            Icon(
                imageVector = Icons.Default.MoreHoriz,
                contentDescription = "Options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Content Section
        Column(
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = threadData.caption,
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            if (!threadData.imageUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(threadData.imageUrl).build(),
                    contentDescription = "Post Image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)), // More rounded = more modern
                    contentScale = ContentScale.FillWidth
                )
            }
        }

        // Interaction Bar
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Like Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { threadViewModel.toggleLike(threadData.threadId!!) }
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                if (likeCount > 0) {
                    Text(
                        text = " $likeCount",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Comment Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { navController.navigate(Screens.CommentsScreen.route + "/${threadData.threadId}") }
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Comment",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                if (threadData.comments.isNotEmpty()) {
                    Text(
                        text = " ${threadData.comments.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    }
}

