package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.AllInbox
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.AppDatabase
import com.example.data.RoastEntity
import com.example.data.RoastRepository
import com.example.ui.RoastViewModel
import com.example.ui.RoastViewModelFactory
import com.example.ui.UiState
import com.example.ui.theme.*
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = RoastRepository(database.roastDao())

        setContent {
            MyApplicationTheme {
                val viewModel: RoastViewModel = viewModel(
                    factory = RoastViewModelFactory(repository)
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = BgBlack,
                    bottomBar = {
                        BottomBarLayout(viewModel)
                    }
                ) { innerPadding ->
                    MainNavigationContent(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun MainNavigationContent(viewModel: RoastViewModel, modifier: Modifier = Modifier) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgBlack)
    ) {
        when (activeTab) {
            "Home" -> HomeScreen(viewModel)
            "History" -> HistoryScreen(viewModel)
            "Stats" -> StatsScreen(viewModel)
            "Profile" -> ProfileScreen(viewModel)
        }
    }
}

@Composable
fun TopHeader(
    subtitle: String,
    title: String,
    onRightIconClick: (() -> Unit)? = null,
    rightIcon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = subtitle,
                color = PurpleAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = title,
                color = TextLight,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-0.5).sp
            )
        }

        if (rightIcon != null && onRightIconClick != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(CardDark)
                    .border(1.dp, BorderCard, CircleShape)
                    .clickable { onRightIconClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = rightIcon,
                    contentDescription = "Action Button",
                    tint = TextLight,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun HomeScreen(viewModel: RoastViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedImageUri by viewModel.selectedImageUri.collectAsStateWithLifecycle()
    val selectedTone by viewModel.selectedTone.collectAsStateWithLifecycle()
    val selectedRoomType by viewModel.selectedRoomType.collectAsStateWithLifecycle()

    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setImageUri(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success && tempPhotoUri != null) {
            viewModel.setImageUri(tempPhotoUri)
        }
    }

    val triggerCamera = {
        try {
            val cacheDirectory = File(context.cacheDir, "camera_uploads")
            if (!cacheDirectory.exists()) cacheDirectory.mkdirs()
            val tempFile = File(cacheDirectory, "camera_upload_${System.currentTimeMillis()}.jpg")
            val providerUri = FileProvider.getUriForFile(
                context,
                "com.example.fileprovider",
                tempFile
            )
            tempPhotoUri = providerUri
            cameraLauncher.launch(providerUri)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        TopHeader(
            subtitle = "AI CRITIC ACTIVE",
            title = "Interior Roast",
            rightIcon = Icons.Filled.FilterList,
            onRightIconClick = {
                // Instantly pick random room/tone just for fun
                val tones = listOf("Sarcastic Savage", "Upper-class Snob", "Marie Kondo Mode", "Pirate Critic")
                val rooms = listOf("Living Room", "Bedroom", "Kitchen", "Office", "Bathroom")
                viewModel.setTone(tones.random())
                viewModel.setRoomType(rooms.random())
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        when (val state = uiState) {
            is UiState.Idle -> {
                // Parameter Selectors
                RoastSelectors(
                    selectedRoomType = selectedRoomType,
                    onRoomSelected = { viewModel.setRoomType(it) },
                    selectedTone = selectedTone,
                    onToneSelected = { viewModel.setTone(it) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Frame Area (Add Image)
                ImageContainerView(
                    imageUri = selectedImageUri,
                    onRemovePhoto = { viewModel.setImageUri(null) },
                    onCaptureClick = { triggerCamera() },
                    onGalleryClick = {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (selectedImageUri != null) {
                    Button(
                        onClick = { viewModel.generateRoast(context) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PurpleAccent,
                            contentColor = PurpleBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 24.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("INITIATE DECOR ROAST", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
            }

            is UiState.Loading -> {
                LoadingCritiqueView(selectedImageUri)
            }

            is UiState.Success -> {
                SuccessVerdictView(
                    roast = state.roast,
                    onResetClick = { viewModel.startNewRoast() }
                )
            }

            is UiState.Error -> {
                ErrorCritiqueView(
                    message = state.message,
                    onRetryClick = { viewModel.setImageUri(null) }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ImageContainerView(
    imageUri: Uri?,
    onRemovePhoto: () -> Unit,
    onCaptureClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(CardDark)
            .border(1.dp, BorderMuted, RoundedCornerShape(32.dp))
    ) {
        if (imageUri != null) {
            AsyncImage(
                model = imageUri,
                contentDescription = "Room Decor Input",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Remove/Clear Overlay button
            Box(
                modifier = Modifier
                    .padding(16.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(0.6f))
                    .clickable { onRemovePhoto() }
                    .align(Alignment.TopEnd),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove template",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            // Empty placeholder / prompt selection
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Awaiting Room Evidence...",
                    color = TextLight,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Provide a photo to activate AI roast scanner",
                    color = TextMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedButton(
                        onClick = onGalleryClick,
                        border = BorderStroke(1.dp, BorderCard),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextLight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery")
                    }

                    Button(
                        onClick = onCaptureClick,
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent, contentColor = PurpleBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera")
                    }
                }
            }
        }
    }
}

@Composable
fun RoastSelectors(
    selectedRoomType: String,
    onRoomSelected: (String) -> Unit,
    selectedTone: String,
    onToneSelected: (String) -> Unit
) {
    val rooms = listOf("Living Room", "Bedroom", "Kitchen", "Office", "Bathroom")
    val tones = listOf("Sarcastic Savage", "Upper-class Snob", "Marie Kondo Mode", "Pirate Critic")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Text(
            text = "Step 1: Choose Room Type",
            color = TextLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rooms.forEach { room ->
                val active = room == selectedRoomType
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) PurpleAccent else CardDark)
                        .border(1.dp, if (active) PurpleAccent else BorderMuted, RoundedCornerShape(12.dp))
                        .clickable { onRoomSelected(room) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = room,
                        color = if (active) PurpleBg else TextLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Step 2: select Critic Tone",
            color = TextLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tones.forEach { tone ->
                val active = tone == selectedTone
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) PurpleAccent else CardDark)
                        .border(1.dp, if (active) PurpleAccent else BorderMuted, RoundedCornerShape(12.dp))
                        .clickable { onToneSelected(tone) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tone,
                        color = if (active) PurpleBg else TextLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun LoadingCritiqueView(imageUri: Uri?) {
    val infiniteTransition = rememberInfiniteTransition()
    val scannerOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    val captions = listOf(
        "Measuring wallpaper cringe coefficient...",
        "Identifying furniture crimes against humanity...",
        "Estimating dust bunny population count...",
        "Analyzing absolute pixelated clutter load...",
        "Drafting snappy sarcastic remarks with AI..."
    )
    var activeCaptionOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(2200)
            activeCaptionOffset = (activeCaptionOffset + 1) % captions.size
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(32.dp))
                .background(CardDark)
                .border(1.dp, PurpleAccent.copy(0.4f), RoundedCornerShape(32.dp))
        ) {
            if (imageUri != null) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Scanning",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Scanning light overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.04f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer(translationY = scannerOffset * 350.dp.value)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFF4D4D),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Scanning tag
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(0.5f))
                    .border(1.dp, Color.White.copy(0.15f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color.Red)
                        .border(1.dp, Color.White, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "ANALYZING TACKS...",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        CircularProgressIndicator(color = PurpleAccent)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = captions[activeCaptionOffset],
            color = TextLight,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SuccessVerdictView(
    roast: RoastEntity,
    onResetClick: () -> Unit
) {
    val context = LocalContext.current

    val shareRoastAction = {
        try {
            val file = File(roast.imagePath)
            if (file.exists()) {
                val shareUri = FileProvider.getUriForFile(
                    context,
                    "com.example.fileprovider",
                    file
                )
                val intent = Intent().apply {
                    action = Intent.ACTION_SEND
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    val shareMsg = """
                        💥 MY ROOM JUST GOT ROASTED BY AI! 💥
                        
                        🏠 Room Type: ${roast.roomType}
                        🔥 Style Crime Rating: ${roast.styleScore}/10 (${if (roast.styleScore < 4) "DREADFUL" else "SAD"})
                        📦 Clutter Level: ${roast.clutterLevel}
                        
                        " ${roast.roastText} "
                        
                        Critiqued via Interior Roast App.
                    """.trimIndent()
                    putExtra(Intent.EXTRA_TEXT, shareMsg)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share Decor Roast Verdict:"))
            } else {
                // If local file not cached, share text only
                val intent = Intent().apply {
                    action = Intent.ACTION_SEND
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, roast.roastText)
                }
                context.startActivity(Intent.createChooser(intent, "Share Roast Verdict:"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(CardDark)
                .border(1.dp, BorderCard, RoundedCornerShape(32.dp))
        ) {
            val imageFile = File(roast.imagePath)
            if (imageFile.exists()) {
                AsyncImage(
                    model = imageFile,
                    contentDescription = "Original Room photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Verdict badge overlay
            Box(
                modifier = Modifier
                    .padding(16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(0.6f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .align(Alignment.TopStart)
            ) {
                Text(
                    text = "THE VERDICT",
                    color = PurpleAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // High critique glassmorphic text box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(PurpleAccent.copy(0.08f))
                .border(1.dp, PurpleAccent.copy(0.2f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = PurpleAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "THE AI'S VERDICT",
                        color = PurpleAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "\"${roast.roastText}\"",
                    color = TextLight,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Metadata cards rows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Rating tag
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(0.3f))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Style Rating", color = TextMuted, fontSize = 10.sp)
                        Text("${roast.styleScore}/10", color = if (roast.styleScore < 4) Color(0xFFFF4D4D) else PurpleAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    // Clutter tag
                    Column(
                        modifier = Modifier
                            .weight(1.5f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(0.3f))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Clutter Index", color = TextMuted, fontSize = 10.sp)
                        Text(roast.clutterLevel, color = TextLight, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onResetClick,
                border = BorderStroke(1.dp, BorderCard),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextLight),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) {
                Icon(imageVector = Icons.Filled.AddAPhoto, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Roast Again")
            }

            Button(
                onClick = shareRoastAction,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent, contentColor = PurpleBg),
                modifier = Modifier
                    .weight(1.2f)
                    .height(56.dp)
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Roast", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ErrorCritiqueView(
    message: String,
    onRetryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CardDark)
            .border(1.dp, Color(0xFFFF4D4D).copy(0.2f), RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = Color(0xFFFF4D4D),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Roast Disrupted",
            color = TextLight,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            color = TextMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetryClick,
            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent, contentColor = PurpleBg),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Try Another Photo")
        }
    }
}

@Composable
fun HistoryScreen(viewModel: RoastViewModel) {
    val context = LocalContext.current
    val history by viewModel.roastsHistory.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        TopHeader(
            subtitle = "CRIME FILES",
            title = "Historic Vermin",
            rightIcon = if (history.isNotEmpty()) Icons.Filled.DeleteSweep else null,
            onRightIconClick = {
                viewModel.clearAllHistory()
            }
        )

        if (history.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No evidence found",
                    color = TextLight,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Go to the Home tab, take a photo and get roasted to log dynamic style violations here.",
                    color = TextMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(history) { item ->
                    HistoryItemCard(
                        roast = item,
                        onShareClick = {
                            try {
                                val file = File(item.imagePath)
                                if (file.exists()) {
                                    val shareUri = FileProvider.getUriForFile(
                                        context,
                                        "com.example.fileprovider",
                                        file
                                    )
                                    val intent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        type = "image/jpeg"
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Aesthetic Verdict (${item.roomType}):\n\"${item.roastText}\"\nRating: ${item.styleScore}/10 | Clutter: ${item.clutterLevel}"
                                        )
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Roast Index:"))
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        onDeleteClick = { viewModel.deleteRoast(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    roast: RoastEntity,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardDark)
            .border(1.dp, BorderMuted, RoundedCornerShape(24.dp))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val file = File(roast.imagePath)
                if (file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = "Decor picture",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .align(Alignment.TopStart)
                ) {
                    Text(
                        text = roast.roomType.uppercase(),
                        color = PurpleAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Red.copy(0.85f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "SCORE: ${roast.styleScore}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "\"${roast.roastText}\"",
                    color = TextLight,
                    fontSize = 13.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                HorizontalDivider(color = BorderMuted, thickness = 0.5.dp)

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Persona: ${roast.roastTone}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = onDeleteClick) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF4D4D).copy(0.7f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onShareClick) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = PurpleAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsScreen(viewModel: RoastViewModel) {
    val history by viewModel.roastsHistory.collectAsStateWithLifecycle()

    val totalRooms = history.size
    val averageScore = if (totalRooms > 0) String.format("%.1f", history.map { it.styleScore }.average()) else "0.0"
    val avgClutterWord = if (history.isNotEmpty()) history.map { it.clutterLevel }.groupBy { it }.maxByOrNull { it.value.size }?.key ?: "N/A" else "N/A"

    Column(modifier = Modifier.fillMaxSize()) {
        TopHeader(subtitle = "THE BOOK OF SHAME", title = "Roast Stats")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatsGrid(
                totalRooms = totalRooms,
                averageScore = averageScore,
                avgClutter = avgClutterWord
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Humorous rating card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(PurpleAccent.copy(0.06f))
                    .border(1.dp, PurpleAccent.copy(0.15f), RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Text(
                        text = "Aesthetic Risk Index",
                        color = PurpleAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val statusLabel = if (totalRooms == 0) "UNKNOWN" else if (averageScore.toFloat() < 3.5) "CRITICAL STYLE EXILE" else "BORDERLINE TACKY"
                    Text(
                        text = statusLabel,
                        color = TextLight,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (totalRooms == 0) "Analyze your room first to index aesthetic crimes." else "This rating indicates the high likelihood of visitors internally rolling their eyes upon entry. Keep scanning to identify style hot spots.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }
            }

            // Design offenses list
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardDark)
                    .border(1.dp, BorderMuted, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Text("Common Decor Accusations", color = TextLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    val accusations = listOf(
                        "Cable Tangle Overgrowth" to "High risk of fire & low visual harmony",
                        "Crooked Canvas Placement" to "Exhibits clear disregard for gravity",
                        "Soulless Beige Supremacy" to "A tragic lack of visual confidence",
                        "Mid-Life Crisis Neon Lights" to "Attempting to mask structural defects"
                    )

                    accusations.forEach { (crime, description) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Filled.Gavel, contentDescription = null, tint = PurpleAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(crime, color = TextLight, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(description, color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsGrid(
    totalRooms: Int,
    averageScore: String,
    avgClutter: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardDark)
                    .border(1.dp, BorderMuted, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Crimes Audited", color = TextMuted, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$totalRooms", color = TextLight, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Total spaces", color = PurpleAccent, fontSize = 10.sp)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardDark)
                    .border(1.dp, BorderMuted, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Average Rating", color = TextMuted, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(averageScore, color = TextLight, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Out of 10", color = PurpleAccent, fontSize = 10.sp)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CardDark)
                .border(1.dp, BorderMuted, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Frequent Clutter Tier", color = TextMuted, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(avgClutter, color = TextLight, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Icon(imageVector = Icons.Filled.AllInbox, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
            }
        }
    }
}

@Composable
fun ProfileScreen(viewModel: RoastViewModel) {
    val history by viewModel.roastsHistory.collectAsStateWithLifecycle()
    val totalCount = history.size

    val rank = if (totalCount == 0) "Civilian Bystander"
    else if (totalCount in 1..2) "Petty Design Outlaw"
    else if (totalCount in 3..5) "Clutter Connoisseur"
    else "Boss-tier Clutter Overlord"

    Column(modifier = Modifier.fillMaxSize()) {
        TopHeader(subtitle = "INVESTIGATOR RECORD", title = "Your Profile")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Profile Card View
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(CardDark)
                    .border(1.dp, BorderMuted, RoundedCornerShape(28.dp))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(PurpleBg)
                            .border(2.dp, PurpleAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "☣️",
                            fontSize = 32.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Decor Outlaw", color = TextLight, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(rank, color = PurpleAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = BorderMuted, thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("AUDITED", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text("$totalCount spaces", color = TextLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("CRIME LEVEL", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text("Criminally Tacky", color = TextLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Fun unlockable achievements list
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Achieved Badges", color = TextLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)

                val achievementItems = listOf(
                    Triple("First Offender", "Logged your first decorator crime", totalCount >= 1),
                    Triple("Cable Safari Guide", "Roasted a room with extreme cord clusters", totalCount >= 3),
                    Triple("Marie Kondo Exorcist", "Provoked a level-10 Marie Kondo rampage critique", totalCount >= 5)
                )

                achievementItems.forEach { (badge, task, unlocked) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (unlocked) CardDark else CardDark.copy(0.4f))
                            .border(1.dp, if (unlocked) BorderMuted else BorderMuted.copy(0.2f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (unlocked) PurpleBg else Color.Gray.copy(0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Filled.EmojiEvents else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (unlocked) PurpleAccent else Color.Gray,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            Text(
                                text = badge,
                                color = if (unlocked) TextLight else TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = task,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomBarLayout(viewModel: RoastViewModel) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()

    val tabs = listOf(
        Triple("Home", Icons.Default.Home, Icons.Outlined.Home),
        Triple("History", Icons.Filled.History, Icons.Outlined.History),
        Triple("Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart),
        Triple("Profile", Icons.Default.Person, Icons.Outlined.Person)
    )

    Surface(
        color = BottomNavBg,
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (tab, filledIcon, outlinedIcon) ->
                val selected = activeTab == tab
                val targetIcon = if (selected) filledIcon else outlinedIcon
                val targetColor = if (selected) PurpleAccent else TextMuted

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            viewModel.setActiveTab(tab)
                        }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) PurpleBg else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = targetIcon,
                            contentDescription = tab,
                            tint = targetColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = tab,
                        color = targetColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
