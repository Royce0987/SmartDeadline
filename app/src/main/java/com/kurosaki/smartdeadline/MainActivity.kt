package com.kurosaki.smartdeadline

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.kurosaki.smartdeadline.ui.AddDeadlineDialog
import com.kurosaki.smartdeadline.ui.AnimatedEmptyState
import com.kurosaki.smartdeadline.ui.DeadlineCard
import com.kurosaki.smartdeadline.ui.SettingsDialog
import com.kurosaki.smartdeadline.ui.theme.SmartDEadlineTheme
import com.kurosaki.smartdeadline.utils.DeadlineParser
import com.kurosaki.smartdeadline.worker.NotificationWorker
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            setupWorker(this, getSavedInterval(this))
        } else {
            Toast.makeText(this, "Notifications disabled", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                setupWorker(this, getSavedInterval(this))
            }
        } else {
            setupWorker(this, getSavedInterval(this))
        }

        setContent {
            SmartDEadlineTheme {
                val application = LocalContext.current.applicationContext as DeadlineApplication
                val viewModel: DeadlineViewModel = viewModel(
                    factory = DeadlineViewModelFactory(application.database.deadlineDao())
                )
                MainScreen(viewModel)
            }
        }
    }

    companion object {
        fun setupWorker(context: Context, intervalMinutes: Int) {
            val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(
                intervalMinutes.toLong(), TimeUnit.MINUTES
            ).build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "DeadlineNotificationWorker",
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )
            
            val prefs = context.getSharedPreferences("smartdeadline_prefs", Context.MODE_PRIVATE)
            prefs.edit().putInt("worker_interval", intervalMinutes).apply()
        }
        
        fun getSavedInterval(context: Context): Int {
            val prefs = context.getSharedPreferences("smartdeadline_prefs", Context.MODE_PRIVATE)
            return prefs.getInt("worker_interval", 30)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: DeadlineViewModel) {
    val context = LocalContext.current
    val deadlines by viewModel.allDeadlines.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    
    var draftText by remember { mutableStateOf("") }
    var draftDueDate by remember { mutableStateOf("") }

    val recognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val parsed = DeadlineParser.parse(visionText.text)
                    draftText = parsed.first
                    draftDueDate = parsed.second
                    showAddDialog = true
                }
                .addOnFailureListener {
                    Toast.makeText(context, "Text recognition failed", Toast.LENGTH_SHORT).show()
                }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = matches?.firstOrNull() ?: ""
            if (spokenText.isNotBlank()) {
                val parsed = DeadlineParser.parse(spokenText)
                draftText = parsed.first
                draftDueDate = parsed.second
                showAddDialog = true
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "SmartDeadline",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                SmallFloatingActionButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Voice input not supported", Toast.LENGTH_SHORT).show()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Voice Input")
                }

                SmallFloatingActionButton(
                    onClick = { cameraLauncher.launch(null) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = "Scan Paper")
                }

                FloatingActionButton(
                    onClick = {
                        draftText = ""
                        draftDueDate = ""
                        showAddDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    shape = CircleShape
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Manually")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            if (deadlines.isEmpty()) {
                AnimatedEmptyState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
                ) {
                    items(deadlines, key = { it.id }) { deadline ->
                        DeadlineCard(
                            deadline = deadline,
                            onCheckedChange = { isChecked ->
                                viewModel.markAsCompleted(deadline, isChecked)
                            },
                            onDelete = {
                                viewModel.deleteDeadline(deadline)
                            }
                        )
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = showAddDialog,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        AddDeadlineDialog(
            initialText = draftText,
            initialDate = draftDueDate,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, dueDate ->
                viewModel.addDeadline(title, dueDate)
                showAddDialog = false
                draftText = ""
                draftDueDate = ""
            }
        )
    }
    
    if (showSettingsDialog) {
        SettingsDialog(
            currentInterval = MainActivity.getSavedInterval(context),
            onDismiss = { showSettingsDialog = false },
            onSave = { interval ->
                MainActivity.setupWorker(context, interval)
                showSettingsDialog = false
                Toast.makeText(context, "Checking interval set to $interval mins", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
