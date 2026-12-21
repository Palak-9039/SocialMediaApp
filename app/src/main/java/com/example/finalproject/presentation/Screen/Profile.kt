package com.example.finalproject.presentation.Screen

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.finalproject.R
import com.example.finalproject.Util.Resource
import com.example.finalproject.data.local.SharedPref
import com.example.finalproject.domain.model.PostData
import com.example.finalproject.domain.model.User
import com.example.finalproject.presentation.Navigation.Screens
import com.example.finalproject.presentation.ViewModel.AuthViewModel
import com.example.finalproject.presentation.ViewModel.ThreadViewModel
import com.example.finalproject.presentation.ViewModel.UserViewModel
import kotlinx.coroutines.launch

@Composable
fun Profile(
    navController: NavController,
    authViewModel: AuthViewModel,
    threadViewModel: ThreadViewModel,
    userViewModel: UserViewModel
) {

    val firebaseUser by authViewModel.firebaseUser.collectAsStateWithLifecycle()
    val allThreads by threadViewModel.threads.collectAsStateWithLifecycle()
    val context = LocalContext.current


    val userResource by userViewModel.userData.collectAsStateWithLifecycle()
    val userId = firebaseUser?.uid

    val followerResource by userViewModel.followersList.collectAsStateWithLifecycle()
    val followingResource by userViewModel.followingList.collectAsStateWithLifecycle()


    LaunchedEffect(firebaseUser) {
        if (firebaseUser == null) {
            userViewModel.clearAllListeners()
            threadViewModel.clearThreadListeners()

            navController.navigate(Screens.SignIn.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }


    LaunchedEffect(userId) {
        userId?.let { uid ->
            threadViewModel.fetchUserThreads(uid)
            userViewModel.listenToUser(uid, context)
            userViewModel.getFollowers(uid)
            userViewModel.getFollowing(uid)
        }
    }

    LaunchedEffect(userResource) {
        if (userResource is Resource.Success) {
            val user = (userResource as Resource.Success<User>).data
            user?.let {
                SharedPref.saveImage(context, it.imageUrl ?: SharedPref.getImage(context))
                SharedPref.saveUsername(context, it.userName)
                SharedPref.saveName(context, it.name)
            }
        }
    }


    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                DrawerContent(
                    onLogoutClick = {
                        scope.launch { drawerState.close() }
                        threadViewModel.clearThreadListeners()
                        userViewModel.clearAllListeners()
                        authViewModel.signOut()
                    },
                    onProfileSettingsClick = {
                        scope.launch { drawerState.close() }
                        navController.navigate(Screens.ProfileSettingScreen.route)
                    }
                )
            }
        },
        gesturesEnabled = true
    ) {

        Scaffold(
            bottomBar = { myBottomBar(navController) },
            topBar = {
                MyProfileTopAppbar(
                    onOpenDrawer = { scope.launch { drawerState.open() } }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                item {
                    if (userResource is Resource.Success) {
                        val user = (userResource as Resource.Success<User>).data
                        val followers = if (followerResource is Resource.Success) (followerResource as Resource.Success<List<String>>).data?.size ?: 0 else 0
                        val following = if (followingResource is Resource.Success) (followingResource as Resource.Success<List<String>>).data?.size ?: 0 else 0

                        user?.let {
                            ProfileHeader(
                                imageUrl = it.imageUrl ?: "",
                                name = it.name,
                                followerCount = followers,
                                followingCount = following
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "My Posts",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Color.Gray.copy(alpha = 0.3f))
                }

                if (allThreads is Resource.Success && userResource is Resource.Success) {
                    val threadList = (allThreads as Resource.Success<List<PostData>>).data ?: emptyList()
                    val user = (userResource as Resource.Success<User>).data
                    items(threadList.size) { index ->
                        val thread = threadList[index]
                        user?.let {
                            threadItem(
                                threadData = thread,
                                user = it,
                                navController = navController,
                                threadViewModel = threadViewModel
                            )
                        }
                    }
                }
            }
        }
    }


}


@Composable
fun ProfileHeader(
    imageUrl: String,
    name: String,
    followerCount: Int,
    followingCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                    .padding(4.dp)
            ) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    placeholder = painterResource(R.drawable.profile_image),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.width(24.dp))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileStatItem(count = followerCount, label = "Followers")
                ProfileStatItem(count = followingCount, label = "Following")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))


        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = name,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            )

            Text(
                text = "Android Developer | Jetpack Compose Enthusiast",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Building the future of social mobile at Sphere.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { /* TODO */ },
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text("Edit Profile", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun ProfileStatItem(count: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.Gray
        )
    }
}


@Composable
fun DrawerContent(
    onLogoutClick: () -> Unit,
    onProfileSettingsClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "Settings",
            modifier = Modifier.padding(24.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

        NavigationDrawerItem(
            label = { Text("Edit Profile") },
            selected = false,
            onClick = onProfileSettingsClick,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            icon = { Icon(Icons.Default.Edit, null) }
        )

        Spacer(modifier = Modifier.weight(1f))

        NavigationDrawerItem(
            label = { Text("Logout", color = Color.Red) },
            selected = false,
            onClick = onLogoutClick,
            modifier = Modifier.padding(12.dp),
            icon = { Icon(Icons.Default.Logout, contentDescription = null, tint = Color.Red) }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProfileTopAppbar(
    onOpenDrawer: () -> Unit
) {
    androidx.compose.material3.CenterAlignedTopAppBar(
        title = {
        },
        actions = {
            IconButton(onClick = onOpenDrawer) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent
        ),
        modifier = Modifier.statusBarsPadding()
    )
}
