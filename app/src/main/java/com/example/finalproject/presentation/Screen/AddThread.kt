package com.example.finalproject.presentation.Screen

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.example.finalproject.data.local.SharedPref
import com.example.finalproject.R
import com.example.finalproject.Util.Resource
import com.example.finalproject.presentation.Navigation.Screens
import com.example.finalproject.presentation.ViewModel.ThreadViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

@Composable
fun AddThread(navController: NavController,
              threadViewModel: ThreadViewModel
){


    val postState by threadViewModel.isPosted.collectAsState()
    val context = LocalContext.current

    // UI State
    var caption by remember { mutableStateOf("") }
    var imageRef by remember { mutableStateOf<Uri?>(null) }
    val isLoading by threadViewModel.isLoading.observeAsState(initial = false)

    // Identity data
    var photoUrl by remember{ mutableStateOf(SharedPref.getImage(context))}
    var name by remember { mutableStateOf(SharedPref.getName(context)) }


    // Permissions logic
    val requestToPermission = if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
        Manifest.permission.READ_MEDIA_IMAGES
    }else{
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val launcher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) {
                uri ->
            imageRef = uri
        }

    val permissionLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestPermission()) {
            isGranted ->
        if(isGranted){
            println("Permission granted") // Debugging log
            launcher.launch("image/*")
        }else{
            println("Permission denied") // Debugging log
            Toast.makeText(context, "Permission required to select image", Toast.LENGTH_LONG).show()
        }
    }


    val userId = FirebaseAuth.getInstance().currentUser?.uid ?:return
    val databaseRef = remember {
        FirebaseDatabase.getInstance()
            .getReference("users")
            .child(userId)
    }

    LaunchedEffect(postState) {
        if (postState is Resource.Success) {
            Toast.makeText(context, "Posted successfully!", Toast.LENGTH_SHORT).show()
            navController.navigate(Screens.Home.route) {
                popUpTo(Screens.Home.route) { inclusive = true }
            }
            threadViewModel.resetState()
        }
    }


    DisposableEffect(userId) {
        val listener = object : ValueEventListener{
            override fun onDataChange(snapshot: DataSnapshot) {
                val newPhotoUrl = snapshot.child("imageUrl").getValue(String::class.java)
                val newName = snapshot.child("name").getValue(String::class.java)

                if(newPhotoUrl != null){
                    photoUrl = newPhotoUrl
                    SharedPref.saveImage(context,newPhotoUrl)
                }

                if(newName!= null){
                    name = newName
                    SharedPref.saveName(context,newName)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("Add Thread on cancelled","Failed to load image ",error.toException())
            }
        }

        databaseRef.addValueEventListener(listener)

        onDispose {
            databaseRef.removeEventListener(listener)
        }
    }




    Scaffold(
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                            .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Cancel",
                    modifier = Modifier.clickable { navController.popBackStack() },
                    style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "New Post",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Button(
                    onClick = {
                        if (imageRef == null && caption.isEmpty()) {
                            Toast.makeText(context, "Please add content", Toast.LENGTH_SHORT).show()
                        } else {
                            threadViewModel.saveThread(imageRef, caption)
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    enabled = postState !is Resource.Loading
                ) {
                    if (postState is Resource.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Post")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
        ) {
            // User Info Row
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = null,
                    modifier = Modifier.size(45.dp).clip(CircleShape),
                    placeholder = painterResource(R.drawable.profile_image),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(12.dp))
                Text(text = name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            }

            // Caption Input
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                placeholder = { Text("What's on your mind?", fontSize = 18.sp) },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                textStyle = TextStyle(fontSize = 18.sp)
            )

            if (imageRef != null) {
                Box(modifier = Modifier.padding(top = 16.dp)) {
                    AsyncImage(
                        model = imageRef,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                    // Remove Image Button
                    IconButton(
                        onClick = { imageRef = null },
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = Color.White)
                    }
                }
            } else {
                IconButton(
                    onClick = {
                        val isGranted = ContextCompat.checkSelfPermission(context, requestToPermission) == PackageManager.PERMISSION_GRANTED
                        if (isGranted) launcher.launch("image/*") else permissionLauncher.launch(requestToPermission)
                    },
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Icon(imageVector = Icons.Filled.AttachFile, contentDescription = "Attach", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
