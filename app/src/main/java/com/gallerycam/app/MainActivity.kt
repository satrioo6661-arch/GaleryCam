package com.gallerycam.app

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor

private val Ink = Color(0xFF20201F)
private val Muted = Color(0xFF77716E)
private val Accent = Color(0xFFD94F39)
private val Paper = Color(0xFFFFF9F6)
private val Soft = Color(0xFFF2EAE5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { GalleryCamApp() }
    }
}

private data class GalleryPhoto(
    val uri: Uri,
    val name: String,
    val dateAdded: Long,
)

private enum class GalleryTab { CAMERA, GALLERY }

@Composable
private fun GalleryCamApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var selectedTab by remember { mutableStateOf(GalleryTab.CAMERA) }
    var photos by remember { mutableStateOf(emptyList<GalleryPhoto>()) }
    var selectedPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }
    var refreshToken by remember { mutableStateOf(0) }
    var cameraGranted by remember { mutableStateOf(hasCameraPermission(context)) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        cameraGranted = granted
        if (!granted) scope.launch { snackbar.showSnackbar("Izin kamera diperlukan untuk mengambil foto.") }
    }
    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshToken++
        if (!hasGalleryPermission(context)) {
            scope.launch { snackbar.showSnackbar("Izinkan akses foto untuk menampilkan galeri.") }
        }
    }

    LaunchedEffect(refreshToken) {
        photos = if (hasGalleryPermission(context)) loadPhotos(context) else emptyList()
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Accent,
            onPrimary = Color.White,
            background = Paper,
            surface = Paper,
            onSurface = Ink,
            secondary = Muted,
        ),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            containerColor = Paper,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                BottomTabs(
                    selected = selectedTab,
                    onSelect = { tab ->
                        selectedTab = tab
                        if (tab == GalleryTab.GALLERY && !hasGalleryPermission(context)) {
                            galleryPermissionLauncher.launch(galleryPermissions())
                        } else if (tab == GalleryTab.GALLERY) {
                            refreshToken++
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(Modifier.fillMaxSize().padding(innerPadding)) {
                AppHeader(photoCount = photos.size)
                when (selectedTab) {
                    GalleryTab.CAMERA -> CameraScreen(
                        cameraGranted = cameraGranted,
                        onNeedPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        onPhotoSaved = { uri ->
                            refreshToken++
                            scope.launch { snackbar.showSnackbar("Foto berhasil disimpan ke Pictures/GalleryCam") }
                            if (uri != null) selectedTab = GalleryTab.GALLERY
                        },
                        onError = { message -> scope.launch { snackbar.showSnackbar(message) } },
                    )
                    GalleryTab.GALLERY -> GalleryScreen(
                        photos = photos,
                        onRequestPermission = { galleryPermissionLauncher.launch(galleryPermissions()) },
                        onRefresh = { refreshToken++ },
                        onSelectPhoto = { selectedPhoto = it },
                    )
                }
            }
        }

        selectedPhoto?.let { photo ->
            PhotoPreviewDialog(photo = photo, onDismiss = { selectedPhoto = null })
        }
    }
}

@Composable
private fun AppHeader(photoCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text("GalleryCam", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            Text("Kamera dan momen Anda", fontSize = 13.sp, color = Muted)
        }
        Surface(shape = RoundedCornerShape(18.dp), color = Soft) {
            Text("$photoCount foto", modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BottomTabs(selected: GalleryTab, onSelect: (GalleryTab) -> Unit) {
    Surface(color = Paper, shadowElevation = 8.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TabButton("Kamera", selected == GalleryTab.CAMERA, Modifier.weight(1f)) { onSelect(GalleryTab.CAMERA) }
            TabButton("Galeri", selected == GalleryTab.GALLERY, Modifier.weight(1f)) { onSelect(GalleryTab.GALLERY) }
        }
    }
}

@Composable
private fun TabButton(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) Accent else Soft,
            contentColor = if (active) Color.White else Ink,
        ),
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CameraScreen(
    cameraGranted: Boolean,
    onNeedPermission: () -> Unit,
    onPhotoSaved: (Uri?) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    val preview = remember { Preview.Builder().build() }
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
    }
    var capturing by remember { mutableStateOf(false) }

    DisposableEffect(cameraGranted, lifecycleOwner, preview, imageCapture) {
        var provider: ProcessCameraProvider? = null
        var disposed = false
        if (cameraGranted) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                if (!disposed) {
                    try {
                        provider = future.get()
                        preview.setSurfaceProvider(previewView.surfaceProvider)
                        provider?.unbindAll()
                        provider?.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                    } catch (_: Exception) {
                        onError("Kamera tidak dapat dibuka pada perangkat ini.")
                    }
                }
            }, ContextCompat.getMainExecutor(context))
        }
        onDispose {
            disposed = true
            provider?.unbindAll()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ambil momen", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("Foto tersimpan di Pictures/GalleryCam", fontSize = 12.sp, color = Muted)
            }
            Surface(color = Soft, shape = CircleShape) {
                Text("AUTO", modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Accent)
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(28.dp)).background(Color(0xFF191817)),
            contentAlignment = Alignment.Center,
        ) {
            if (cameraGranted) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize(),
                    update = { preview.setSurfaceProvider(it.surfaceProvider) },
                )
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(30.dp),
                ) {
                    Text("●  Kamera aktif", modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Color.White, fontSize = 11.sp)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
                    Text("Kamera siap digunakan", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Berikan izin kamera untuk melihat pratinjau dan mengambil foto.", color = Color(0xFFD5D0CD), fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onNeedPermission, shape = RoundedCornerShape(14.dp)) { Text("Izinkan kamera") }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Kualitas asli", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 14.sp)
                Text("JPEG · resolusi kamera", color = Muted, fontSize = 12.sp)
            }
            Button(
                onClick = {
                    if (!hasCameraPermission(context)) onNeedPermission()
                    else if (!capturing) {
                        capturing = true
                        savePhoto(context, imageCapture, ContextCompat.getMainExecutor(context),
                            onSaved = { uri -> capturing = false; onPhotoSaved(uri) },
                            onFailure = { message -> capturing = false; onError(message) },
                        )
                    }
                },
                enabled = !capturing,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 15.dp),
            ) {
                if (capturing) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("●  Ambil foto", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GalleryScreen(
    photos: List<GalleryPhoto>,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onSelectPhoto: (GalleryPhoto) -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Galeri", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("Foto terbaru di perangkat Anda", fontSize = 12.sp, color = Muted)
            }
            TextButton(onClick = onRefresh) { Text("Muat ulang", color = Accent) }
        }
        if (!hasGalleryPermission(context)) {
            EmptyState(title = "Akses foto diperlukan", message = "Izinkan akses foto agar GalleryCam dapat menampilkan gambar dari perangkat.", action = "Izinkan akses", onClick = onRequestPermission)
        } else if (photos.isEmpty()) {
            EmptyState(title = "Belum ada foto", message = "Foto yang diambil atau disimpan di perangkat akan muncul di sini.", action = "Muat ulang", onClick = onRefresh)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(photos, key = { it.uri.toString() }) { photo ->
                    Card(
                        modifier = Modifier.fillMaxWidth().aspectRatio(0.82f).clickable { onSelectPhoto(photo) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Soft),
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            AsyncImage(model = photo.uri, contentDescription = photo.name, modifier = Modifier.fillMaxSize())
                            Text(
                                text = formatDate(photo.dateAdded),
                                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.48f)).padding(horizontal = 7.dp, vertical = 5.dp),
                                color = Color.White,
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String, action: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(color = Soft, shape = CircleShape, modifier = Modifier.size(74.dp)) {
            Box(contentAlignment = Alignment.Center) { Text("▧", fontSize = 34.sp, color = Accent) }
        }
        Spacer(Modifier.height(18.dp))
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(7.dp))
        Text(message, fontSize = 13.sp, color = Muted, lineHeight = 19.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClick, shape = RoundedCornerShape(14.dp)) { Text(action) }
    }
}

@Composable
private fun PhotoPreviewDialog(photo: GalleryPhoto, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(photo.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                AsyncImage(model = photo.uri, contentDescription = photo.name, modifier = Modifier.fillMaxWidth().aspectRatio(0.85f).clip(RoundedCornerShape(16.dp)))
                Spacer(Modifier.height(8.dp))
                Text(formatDate(photo.dateAdded), color = Muted, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, photo.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Bagikan foto"))
            }) { Text("Bagikan", color = Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup", color = Muted) } },
        containerColor = Paper,
    )
}

private fun savePhoto(
    context: Context,
    imageCapture: ImageCapture,
    executor: Executor,
    onSaved: (Uri?) -> Unit,
    onFailure: (String) -> Unit,
) {
    val timestamp = System.currentTimeMillis()
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "GalleryCam_${timestamp}.jpg")
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GalleryCam")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val output = ImageCapture.OutputFileOptions.Builder(
        context.contentResolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        values,
    ).build()
    imageCapture.takePicture(output, executor, object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(result: ImageCapture.OutputFileResults) {
            result.savedUri?.let { uri ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                }
                onSaved(uri)
            } ?: onFailure("Foto diambil, tetapi lokasinya tidak dapat ditemukan.")
        }
        override fun onError(exception: ImageCaptureException) {
            onFailure("Gagal mengambil foto: ${exception.message ?: "kesalahan kamera"}")
        }
    })
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun galleryPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun hasGalleryPermission(context: Context): Boolean =
    galleryPermissions().any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

private fun loadPhotos(context: Context): List<GalleryPhoto> {
    val photos = mutableListOf<GalleryPhoto>()
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.DATE_ADDED,
    )
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
    runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder,
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                photos += GalleryPhoto(
                    uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString()),
                    name = cursor.getString(nameColumn) ?: "Foto",
                    dateAdded = cursor.getLong(dateColumn),
                )
            }
        }
    }
    return photos
}

private fun formatDate(seconds: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date(seconds * 1000))
