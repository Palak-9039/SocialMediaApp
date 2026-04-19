package com.example.finalproject.presentation.Screen

import android.util.Log
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.finalproject.R
import com.example.finalproject.Util.Resource
import com.example.finalproject.domain.model.CommentData
import com.example.finalproject.presentation.ViewModel.ThreadViewModel

@Composable
fun commentScreen(
    threadId: String,
    navController: NavController,
    threadViewModel: ThreadViewModel
) {


    val comments by threadViewModel.commentsState.collectAsStateWithLifecycle()
    val threadData by threadViewModel.postDetail.collectAsStateWithLifecycle()

    LaunchedEffect(threadId) {
        threadViewModel.fetchComments(threadId)
        threadViewModel.getPostDetails(threadId)
    }

    var text by remember { mutableStateOf("") }

    Scaffold(
        topBar = { MyTopbar() }
    ) {
        Column(
            modifier = Modifier.padding(it)
        ) {
            when (val resource = comments) {
                is Resource.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }

                is Resource.Error -> {
                    Text("Error: ${resource.message}", color = Color.Red)
                }

                is Resource.Success -> {
                    val comments = resource.data ?: emptyList()

                    Box (modifier = Modifier.weight(1f)){
                    if (comments.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(), // Fills the space between TopBar and Input field
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No comments yet",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(comments) { comment ->
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                                )
                                CommentItem(comment)
                            }
                        }
                    }
                    }
                }
            }
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
            )

            ThreadsTextField(
                value = text,
                onValueChange = { text = it },
                onSendButtonClick = {
                    threadViewModel.addComment(threadId, text)
                    text = ""
                }
            )
        }
    }
}

@Composable
fun CommentItem(comment: CommentData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(comment.imgUrl)
                .crossfade(true)
                .build(),
            placeholder = painterResource(R.drawable.profile_image),
            error = painterResource(R.drawable.profile_image),
            contentDescription = "Profile picture",
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = comment.userName ?: "User",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), // Smaller, punchy
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp)) // Tight spacing between name and text
            Text(
                text = comment.comment ?: "",
                style = MaterialTheme.typography.bodyLarge, // Standard reading size
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
            )
        }
    }

}

@Composable
fun ThreadsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    onSendButtonClick: () -> Unit
) {
    // We simplify the parameters to focus on the "Threads" look
    val containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp) // Standard social app padding
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)), // Pill shape
            placeholder = {
                Text(
                    "Add a comment...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )
            },
            trailingIcon = {
                if (value.isNotBlank()) {
                    IconButton(onClick = onSendButtonClick) {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = "Send",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            maxLines = 4, // Allow it to grow slightly for long comments
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                // Container Colors
                focusedContainerColor = containerColor,
                unfocusedContainerColor = containerColor,

                // Indicator (Border) Colors
                focusedIndicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                unfocusedIndicatorColor = Color.Transparent, // This gives it the "Threads" look

                // Text & Cursor Colors
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,

                // Label/Placeholder Colors
                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            ),
            textStyle = TextStyle(fontSize = 15.sp)
        )
    }
}
@Composable
fun MyTopbar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton({}) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "back"
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Comments",
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

        }
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton({}) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = null
                )
            }
            Spacer(Modifier.width(5.dp))
            IconButton({}) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = null
                )
            }
        }
    }
}