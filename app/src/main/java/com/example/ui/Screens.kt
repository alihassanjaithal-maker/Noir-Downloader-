package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DownloadEntity
import com.example.downloader.MediaStream
import com.example.firebase.DeviceSettings
import com.example.firebase.UpdateType
import com.example.firebase.UpdateStatus
import java.text.SimpleDateFormat
import java.util.*

// ============================================
// DESIGN THEME COMPONENTS (ARTISTIC FLAIR)
// ============================================

@Composable
fun ThemeHeader(
    title: String,
    subtitle: String,
    initials: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .background(Color.Black)
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .border(BorderStroke(0.dp, Color.Transparent)), // decorative
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = subtitle.uppercase(),
                color = Color(0xFF71717A), // zinc-500
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 24.sp,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp
            )
        }

        // Circular avatar
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF18181B)) // zinc-900
                .border(BorderStroke(2.dp, Color.White), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
    // Thin separating border line matching zinc-800
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFF27272A))
    )
}

@Composable
fun SystemUpdateBanner(
    status: UpdateStatus,
    onUpdateClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Icon in light grey container
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF4F4F5)), // zinc-100
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "System Update Symbol",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = "SYSTEM UPDATE",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "New stable build ${status.latestVersionName} available",
                        color = Color.DarkGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Button(
                onClick = onUpdateClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black, contentColor = Color.White),
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    text = "UPDATE",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

// ============================================
// 1. AUTH SCREEN (MINIMALIST MONOCHROME)
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    viewModel: AppViewModel,
    onAuthSuccess: () -> Unit
) {
    val uiState by viewModel.authUiState.collectAsState()
    val isFirebaseActive by viewModel.isFirebaseAvailable.collectAsState()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }

    // Redirect on successful login
    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            onAuthSuccess()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        containerColor = Color.Black
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .systemBarsPadding(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Elegant Monospace Display Header
            Text(
                text = "NOIR",
                color = Color.White,
                fontSize = 42.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
                modifier = Modifier.padding(bottom = 4.dp).testTag("logo_text")
            )
            Text(
                text = "DOWNLOADER ENGINE",
                color = Color.Gray,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(bottom = 40.dp)
            )

            // Connection indicator badge
            Box(
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isFirebaseActive) Color.White else Color(0xFF1C1C1E))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isFirebaseActive) "SYNC ONLINE (FIREBASE)" else "OFFLINE MODE (LOCAL)",
                    color = if (isFirebaseActive) Color.Black else Color.Gray,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // Input fields
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("EMAIL", color = Color.Gray, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color(0xFF2C2C2E),
                    focusedLabelColor = Color.White,
                    cursorColor = Color.White
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White, fontFamily = FontFamily.Monospace),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).height(56.dp).testTag("email_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("PASSWORD", color = Color.Gray, fontFamily = FontFamily.Monospace) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color(0xFF2C2C2E),
                    focusedLabelColor = Color.White,
                    cursorColor = Color.White
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White, fontFamily = FontFamily.Monospace),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp).height(56.dp).testTag("password_input")
            )

            // Submit Buttons in high contrast
            Button(
                onClick = {
                    if (isRegistering) {
                        viewModel.register(email, password)
                    } else {
                        viewModel.login(email, password)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("submit_button")
            ) {
                if (uiState is AuthUiState.Loading) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = if (isRegistering) "EXECUTE SIGN UP" else "AUTHORIZE USER",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Subscriptions or alternative toggling
            Text(
                text = if (isRegistering) "Already registered? LOG IN" else "New operator? CREATE ACCOUNT",
                color = Color.LightGray,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clickable { isRegistering = !isRegistering }
                    .padding(8.dp)
                    .testTag("auth_toggle_text")
            )

            // Error displays
            AnimatedVisibility(visible = uiState is AuthUiState.Error) {
                val errorMsg = (uiState as? AuthUiState.Error)?.message ?: "An operation error occurred"
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                    border = BorderStroke(1.dp, Color.White),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Error", tint = Color.White)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = errorMsg,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearAuthError() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// 2. DOWNLOADER SCREEN (CORE OPERATIONS)
// ============================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloaderScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val inputUrl by viewModel.inputUrl.collectAsState()
    val searchUiState by viewModel.searchUiState.collectAsState()
    val preferences by viewModel.userPreferences.collectAsState()

    val activeTitle by viewModel.activeDownloadingTitle.collectAsState()
    val activeProgress by viewModel.activeDownloadingProgress.collectAsState()
    val activePct by viewModel.activeDownloadingPct.collectAsState()

    val currentUser by viewModel.currentUser.collectAsState()
    val isFirebaseActive by viewModel.isFirebaseAvailable.collectAsState()
    val updateStatus by viewModel.updateStatus.collectAsState()

    val email = currentUser?.email
    val initials = remember(email) {
        if (email.isNullOrBlank()) {
            "JD"
        } else {
            val parts = email.split("@").firstOrNull() ?: ""
            if (parts.length >= 2) {
                parts.take(2).uppercase()
            } else if (parts.isNotEmpty()) {
                parts.uppercase()
            } else {
                "JD"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Cohesive Theme Header
        ThemeHeader(
            title = "DL_ENGINE v2",
            subtitle = "Media Console",
            initials = initials
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Update Notification (In-App Dynamic Banner Card matching design html)
            if (updateStatus.updateType == UpdateType.RECOMMENDED) {
                val context = LocalContext.current
                SystemUpdateBanner(status = updateStatus) {
                    try {
                        val intent = android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(updateStatus.updateUrl)
                        )
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        // ignore and fall back
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Live Downloading Progress Card Overlaid overlay
            AnimatedVisibility(visible = activeTitle != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF18181B)), // zinc-900 / dark grey
                    border = BorderStroke(1.dp, Color(0xFF27272A)), // zinc-800
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = activeTitle?.uppercase() ?: "PENDING...",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "YT_DLP • ACTIVE STREAM PIPELINE",
                                    color = Color(0xFF71717A), // zinc-500
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = activePct,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Custom neon-style progress track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(Color(0xFF27272A), RoundedCornerShape(3.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(activeProgress)
                                    .fillMaxHeight()
                                    .background(Color.White, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }

            // URL input layout matching original HTML classes
            OutlinedTextField(
                value = inputUrl,
                onValueChange = { viewModel.inputUrl.value = it },
                placeholder = { Text("PASTE SOURCE URL...", color = Color(0xFF52525B), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color(0xFF27272A), // zinc-800
                    focusedPlaceholderColor = Color(0xFF52525B),
                    unfocusedPlaceholderColor = Color(0xFF52525B),
                    cursorColor = Color.White
                ),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                shape = RoundedCornerShape(16.dp), // rounded-2xl
                trailingIcon = {
                    val isPending = inputUrl.isNotEmpty()
                    IconButton(
                        onClick = {
                            if (isPending) {
                                viewModel.inputUrl.value = ""
                            } else {
                                viewModel.searchMedia()
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isPending) Color.Transparent else Color.White,
                            contentColor = if (isPending) Color.Gray else Color.Black
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = if (isPending) Icons.Default.Clear else Icons.Default.Search,
                            contentDescription = if (isPending) "Clear input" else "Extract media streams",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("url_field")
            )

            // High custom horizontal tags scroll matching HTML layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Chip 1: Demo Mp4 file
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .clickable {
                            viewModel.inputUrl.value = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("paste_sample_btn")
                ) {
                    Text(
                        text = "DEMO MP4",
                        color = Color.Black,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Chip 2: Extract Streams high contrast
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF18181B)) // zinc-900
                        .border(BorderStroke(1.dp, Color(0xFF27272A)), RoundedCornerShape(20.dp))
                        .clickable { viewModel.searchMedia() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("parse_btn")
                ) {
                    Text(
                        text = "EXTRACT LINK",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Chip 3: Clear action
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF18181B)) // zinc-900
                        .border(BorderStroke(1.dp, Color(0xFF27272A)), RoundedCornerShape(20.dp))
                        .clickable { viewModel.inputUrl.value = "" }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "CLEAR INPUT",
                        color = Color.DarkGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Active Pipeline Header
            Text(
                text = "ACTIVE PIPELINE",
                color = Color(0xFF71717A), // zinc-500
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Parsing state layouts
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, Color(0xFF18181B)), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
            when (val state = searchUiState) {
                is SearchUiState.Idle -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Empty queue",
                            tint = Color(0xFF1C1C1E),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Streams Discovered",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Input any link and tap extract to inspect resolutions",
                            color = Color.DarkGray,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                is SearchUiState.Searching -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "SCRAPING WEBSITE META STRUCTURE...",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                is SearchUiState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "STREAMS LOADED (${state.streams.size})",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.streams) { stream ->
                                StreamResultItem(
                                    stream = stream,
                                    onDownloadClick = {
                                        viewModel.startDownload(
                                            stream = stream,
                                            forceBackground = preferences.forceBackgroundDownload
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                is SearchUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Parsing Error", tint = Color.White, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "EXTRACTION SCHEME FAILED",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.message,
                            color = Color.Gray,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = { viewModel.resetSearch() },
                            border = BorderStroke(1.dp, Color.White),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("RE-INITIALIZE CONSOLE", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun StreamResultItem(
    stream: MediaStream,
    onDownloadClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0F10)),
        border = BorderStroke(1.dp, Color(0xFF2C2C2E)),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = stream.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stream.format,
                        color = Color.Black,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.background(Color.White).padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                    Text(
                        text = stream.quality,
                        color = Color.Gray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (stream.sizeBytes > 0) {
                        val mb = stream.sizeBytes.toFloat() / (1024 * 1024)
                        Text(
                            text = "%.1f MB".format(mb),
                            color = Color.DarkGray,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Button(
                onClick = onDownloadClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(2.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp).testTag("stream_download_btn")
            ) {
                Icon(Icons.Default.Download, contentDescription = "Start Download", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("GET", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ============================================
// 3. HISTORY SCREEN (DOWNLOAD RECORDS LOGS)
// ============================================
@Composable
fun HistoryScreen(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier
) {
    val history by viewModel.downloadHistory.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    val email = currentUser?.email
    val initials = remember(email) {
        if (email.isNullOrBlank()) {
            "JD"
        } else {
            val parts = email.split("@").firstOrNull() ?: ""
            if (parts.length >= 2) {
                parts.take(2).uppercase()
            } else if (parts.isNotEmpty()) {
                parts.uppercase()
            } else {
                "JD"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Cohesive Theme Header
        ThemeHeader(
            title = "DL_HISTORY",
            subtitle = "Active Archive",
            initials = initials
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOCAL DATA CACHING",
                    color = Color(0xFF71717A), // zinc-500
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.clearHistory() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "CLEAR ALL",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (history.isEmpty()) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.DownloadDone,
                        contentDescription = "History empty",
                        tint = Color(0xFF18181B),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "RECORDS ARCHIVE CLEAN",
                        color = Color.DarkGray,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(history) { download ->
                        HistoryItem(
                            download = download,
                            onDeleteClick = { viewModel.deleteDownload(download) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryItem(
    download: DownloadEntity,
    onDeleteClick: () -> Unit
) {
    val dateString = remember(download.timestamp) {
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        sdf.format(Date(download.timestamp))
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        border = BorderStroke(1.dp, Color(0xFF27272A)), // zinc-800
        shape = RoundedCornerShape(24.dp), // rounded-3xl
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = download.title,
                        color = if (download.status == "COMPLETED") Color(0xFFA1A1AA) else Color.White, // zinc-400
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = if (download.status == "COMPLETED") FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (download.status == "COMPLETED") TextDecoration.Underline else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "CLOUD • ${download.format.uppercase()} • ${download.quality}",
                        color = Color(0xFF71717A), // zinc-500
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Delete Button conforming to touch accessibility size 48dp
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF18181B)) // zinc-900
                        .border(BorderStroke(1.dp, Color(0xFF27272A)), RoundedCornerShape(12.dp))
                        .testTag("delete_history_btn")
                        .clickable(onClick = onDeleteClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete item",
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer displaying status configurations
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateString,
                    color = Color.DarkGray,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (download.status) {
                                "COMPLETED" -> Color.White
                                "DOWNLOADING" -> Color(0xFF27272A)
                                else -> Color(0xFF18181B)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = download.status,
                        color = when (download.status) {
                            "COMPLETED" -> Color.Black
                            "DOWNLOADING" -> Color.White
                            else -> Color.Gray
                        },
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ============================================
// 4. SETTINGS SCREEN (WITH REM-CONFIG SIMULATOR)
// ============================================
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preferences by viewModel.userPreferences.collectAsState()
    val isFirebaseActive by viewModel.isFirebaseAvailable.collectAsState()
    val updateStatus by viewModel.updateStatus.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var formatExpanded by remember { mutableStateOf(false) }

    val email = currentUser?.email
    val initials = remember(email) {
        if (email.isNullOrBlank()) {
            "JD"
        } else {
            val parts = email.split("@").firstOrNull() ?: ""
            if (parts.length >= 2) {
                parts.take(2).uppercase()
            } else if (parts.isNotEmpty()) {
                parts.uppercase()
            } else {
                "JD"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Cohesive Theme Header
        ThemeHeader(
            title = "DL_CONFIG",
            subtitle = "System Settings",
            initials = initials
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Preferences configurations
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    border = BorderStroke(1.dp, Color(0xFF27272A)), // zinc-800
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "DOWNLOAD PREFERENCES",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Force system background toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("SYSTEM BACKGROUND TASK", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Use standard OS Download Manager queues", color = Color.Gray, fontSize = 10.sp)
                            }
                            Switch(
                                checked = preferences.forceBackgroundDownload,
                                onCheckedChange = {
                                    viewModel.updatePreferences(preferences.copy(forceBackgroundDownload = it))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.Black,
                                    checkedTrackColor = Color.White,
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color(0xFF18181B)
                                ),
                                modifier = Modifier.testTag("bg_switch")
                            )
                        }
                    }
                }
            }

            // Remote Config Simulation Panel (STUNNING EXCLUSIVE ADDITION)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    border = BorderStroke(1.dp, Color(0xFF27272A)), // zinc-800
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "REMOTE VERSION TESTING CONSOLE",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = "Since Remote Config settings sit cloud-side, use this local testing board to evaluate how forced and optional versions behave instantly below:",
                            color = Color.DarkGray,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.simulateRemoteUpdate(UpdateType.RECOMMENDED) },
                                border = BorderStroke(1.dp, Color.White),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("sim_recom")
                            ) {
                                Text("RECOMMENDED", fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            }

                            Button(
                                onClick = { viewModel.simulateRemoteUpdate(UpdateType.FORCE) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("sim_force")
                            ) {
                                Text("FORCE UPDATE", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (updateStatus.updateType != UpdateType.NONE) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { viewModel.resetRemoteUpdate() },
                                border = BorderStroke(1.dp, Color.DarkGray),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("CLEAR TESTING SIMULATIONS", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }

            // User Identity & Node Exit Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    border = BorderStroke(1.dp, Color(0xFF27272A)), // zinc-800
                    shape = RoundedCornerShape(24.dp), // rounded-3xl
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "SECURITY IDENTITY DOCUMENTATION",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Text(
                            text = "UID: ${viewModel.currentUser.value?.uid ?: "UNSIGNED"}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "EMAIL: ${viewModel.currentUser.value?.email ?: "anonymous_node"}",
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                viewModel.logout()
                                onLogoutClick()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("logout_btn")
                        ) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "De-authorize connection")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("DE-AUTHORIZE CONNECTION", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ============================================
// 5. UPDATE DIALOG IMPLEMENTATION (SOLID SYSTEM STYLING)
// ============================================
@Composable
fun UpdateOverlayDialog(
    status: UpdateStatus,
    onDismissSimulation: () -> Unit
) {
    if (status.updateType == UpdateType.NONE) return

    val isForced = status.updateType == UpdateType.FORCE

    Dialog(
        onDismissRequest = { if (!isForced) onDismissSimulation() },
        properties = DialogProperties(
            dismissOnBackPress = !isForced,
            dismissOnClickOutside = !isForced,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            color = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .systemBarsPadding(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Update status indicator symbol",
                    tint = Color.White,
                    modifier = Modifier.size(64.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = if (isForced) "CRITICAL UPDATE COMPULSORY" else "OPTIONAL UPDATE RELEASED",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "A new client binary compile is available on deployment nodes. Major download schemas and extract keys have updated.",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // High contrast statistics comparing version configs
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF121212)),
                    border = BorderStroke(1.dp, Color(0xFF2C2C2E)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("CURRENT COMPILE", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Text("1.0", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("LATEST TARGET", color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Text(status.latestVersionName, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // Execution command
                Button(
                    onClick = { /* In real code, trigger Intent launch standard update URL */ },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("action_update_btn")
                ) {
                    Text(
                        text = "ACQUIRE RUNTIME BINARY",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                if (!isForced) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onDismissSimulation,
                        border = BorderStroke(1.dp, Color.Gray),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("skip_update_btn")
                    ) {
                        Text(
                            text = "BYPASS NOTIFICATION",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}
