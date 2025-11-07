package com.shelzndev.purindockb.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val imageDir = context.externalMediaDirs.first()
    var images by remember {
        mutableStateOf(
            imageDir.listFiles()
                ?.filter { it.extension == "jpg" }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        )
    }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = true) {
        if (selectedIndex != null) selectedIndex = null
        else onBack()
    }

    if (selectedIndex != null) {
        FullscreenImagePager(
            images = images,
            startIndex = selectedIndex!!,
            onClose = { selectedIndex = null },
            onDelete = { deletedFile ->
                images = images.filter { it != deletedFile }
                selectedIndex = null
            },
            onRename = { oldFile, newFile ->
                val renamed = File(oldFile.parentFile, "$newFile.jpg")
                if (oldFile.renameTo(renamed)) {
                    images = images.map { if (it == oldFile) renamed else it }
                }
            }
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Galeri") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali ke Kamera")
                    }
                }
            )

            if (images.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Belum ada foto tersimpan.")
                }
            } else {
                val grouped = remember(images) {
                    images.groupBy { file ->
                        val cal = Calendar.getInstance()
                        cal.time = Date(file.lastModified())
                        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(cal.time)
                    }.toSortedMap(compareByDescending { it })
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(120.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    grouped.forEach { (dateKey, fileList) ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).parse(dateKey)
                            val label = getDateLabel(date!!)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }

                        items(fileList) { file ->
                            val index = images.indexOf(file)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { selectedIndex = index }
                            ) {
                                Image(
                                    painter = rememberAsyncImagePainter(file),
                                    contentDescription = file.name,
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .fillMaxWidth(),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = file.nameWithoutExtension,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun getDateLabel(date: Date): String {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { time = date }

    val df = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))

    return when {
        isSameDay(cal, now) -> "Hari ini"
        isYesterday(cal, now) -> "Kemarin"
        else -> df.format(date)
    }
}

fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean =
    cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)

fun isYesterday(cal1: Calendar, cal2: Calendar): Boolean {
    cal2.add(Calendar.DAY_OF_YEAR, -1)
    val result = isSameDay(cal1, cal2)
    cal2.add(Calendar.DAY_OF_YEAR, 1)
    return result
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun FullscreenImagePager(
    images: List<File>,
    startIndex: Int,
    onClose: () -> Unit,
    onDelete: (File) -> Unit,
    onRename: (File, String) -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(startIndex) }
    var previousIndex by remember { mutableIntStateOf(startIndex) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    val file = images.getOrNull(currentIndex) ?: return

    val dateFormat = remember {
        SimpleDateFormat("EEEE, dd MMMM yyyy • HH:mm", Locale("id", "ID"))
    }
    val dateText = dateFormat.format(Date(file.lastModified()))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (dragAmount > 40 && currentIndex > 0) {
                        previousIndex = currentIndex
                        currentIndex -= 1
                    } else if (dragAmount < -40 && currentIndex < images.size - 1) {
                        previousIndex = currentIndex
                        currentIndex += 1
                    }
                }
            }
    ) {
        val direction = if (currentIndex > previousIndex) 1 else -1

        AnimatedContent(
            targetState = file,
            transitionSpec = {
                slideInHorizontally(
                    initialOffsetX = { fullWidth -> fullWidth * direction }
                ) + fadeIn(animationSpec = tween(250)) togetherWith
                        slideOutHorizontally(
                            targetOffsetX = { fullWidth -> -fullWidth * direction }
                        ) + fadeOut(animationSpec = tween(250))
            },
            label = "ImageSlide"
        ) { currentFile ->
            Image(
                painter = rememberAsyncImagePainter(currentFile),
                contentDescription = currentFile.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .background(
                    Color.Black.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small
                )
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )

        TopAppBar(
            title = { Text(file.nameWithoutExtension) },
            navigationIcon = {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Kembali ke galeri")
                }
            },
            actions = {
                IconButton(onClick = { showRenameDialog = true }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit Nama")
                }
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Hapus Foto")
                }
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        Text(
            text = "${currentIndex + 1} / ${images.size}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Foto") },
            text = { Text("Yakin ingin menghapus foto ini?") },
            confirmButton = {
                TextButton(onClick = {
                    file.delete()
                    onDelete(file)
                    showDeleteDialog = false
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Ubah Nama Foto") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nama baru") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        onRename(file, newName.trim())
                    }
                    showRenameDialog = false
                    newName = ""
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Batal") }
            }
        )
    }
}