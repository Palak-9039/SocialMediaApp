package com.example.finalproject.presentation.Screen

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.example.finalproject.R
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import com.example.finalproject.presentation.Navigation.Screens
import com.example.finalproject.presentation.ViewModel.AuthViewModel
import com.example.finalproject.presentation.ViewModel.ThreadViewModel
import com.example.finalproject.presentation.ViewModel.UserViewModel
import com.google.firebase.auth.FirebaseAuth

@Composable
fun otherprofile(
    navController: NavController,
    userViewModel: UserViewModel,
    authViewModel: AuthViewModel,
    threadViewmodel: ThreadViewModel,
    userId: String
) {


    val threadsState by threadViewmodel.threads.collectAsState()
    val userData by userViewModel.userData.observeAsState(null)
    val isLoading by userViewModel.isLoading.observeAsState(initial = false)

    LaunchedEffect(userId) {
        userId?.let {
            userViewModel.fetchUser(userId)
        }
        FirebaseAuth.getInstance().currentUser?.uid?.let {
            threadViewmodel.fetchUserThreads(userId)
        }
    }



    Scaffold(
        bottomBar = { myBottomBar(navController) }
    ) {
        Column(
            modifier = Modifier
                .padding(it)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {

            if (userData != null) {
                OtherProfileHeader(
                    navController,
                    authViewModel,
                    userViewModel,
                    userData!!
                )
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentPadding = PaddingValues(8.dp)
                ) {

                    if (threadsState is Resource.Success) {
                        val threadList =
                            (threadsState as Resource.Success<List<PostData>>).data ?: emptyList()

                        items(threadList.size) { index ->
                            val thread = threadList[index]
                            HorizontalDivider()
                            if (userData != null) {
                                postItem(thread, userData!!, navController, threadViewmodel)
                            }
                        }
                    }

                }
            }
        }


    }
}

@Composable
fun OtherProfileHeader(
    navController: NavController,
    authViewModel: AuthViewModel,
    userViewModel: UserViewModel,
    user: User
) {
    val firebaseUser by authViewModel.firebaseUser.collectAsStateWithLifecycle()
    val followerList by userViewModel.followersList.observeAsState(emptyList())
    val followingList by userViewModel.followingList.observeAsState(emptyList())
    val currentId = FirebaseAuth.getInstance().currentUser?.uid

    LaunchedEffect(user.uid) {
        userViewModel.getFollowers(user.uid.toString())
        userViewModel.getFollowing(user.uid.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        // Top Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = user.imageUrl,
                contentDescription = "profile image",
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.profile_image)
            )

            Spacer(modifier = Modifier.width(32.dp))

            // Stats Row
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ProfileStatColumn(label = "Followers", count = followerList.size)
                ProfileStatColumn(label = "Following", count = followingList.size)
            }
        }

        // Info Section (Name and Bio)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = user.name,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Text(
            text = "Android Developer",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // follow button
        Spacer(modifier = Modifier.height(20.dp))

        val isFollowing = followerList.contains(currentId)

        Button(
            onClick = {
                if (currentId != null) {
                    userViewModel.followUser(user.uid.toString(), currentId)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isFollowing) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.primary,
                contentColor = if (isFollowing) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = if (isFollowing) "Following" else "Follow",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ProfileStatColumn(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@SuppressLint("NewApi")
@Composable
fun postItem(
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
        //Header Section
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
                        .clip(RoundedCornerShape(16.dp)),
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