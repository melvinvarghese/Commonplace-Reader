package im.commonplace.reader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import im.commonplace.reader.CommonplaceApplication
import im.commonplace.reader.data.SourceAvailability
import im.commonplace.reader.imports.ImportResult
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun LibraryScreen(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val container = (LocalContext.current.applicationContext as CommonplaceApplication).container
    val viewModel = viewModel { LibraryViewModel(container.readerRepository, container.documentImporter) }
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val result by viewModel.importResult.collectAsStateWithLifecycle()
    val selected by viewModel.selectedSource.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importDocument(uri)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 24.dp,
            top = contentPadding.calculateTopPadding() + 24.dp,
            end = 24.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your reading room",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Your library",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Books to return to. Ideas to keep.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { picker.launch(arrayOf("application/pdf", "application/epub+zip")) },
                    enabled = !importing && state !is LibraryUiState.Loading && state !is LibraryUiState.Error,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(if (importing) "Adding to this device…" else "Import PDF or EPUB") }
                Text("PDFs and EPUBs stay on this device. Nothing is uploaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val books = state as? LibraryUiState.Books
        if (books != null) {
            books.latestEpub?.let { source ->
                item(key = "continue-reading") {
                    OutlinedButton(
                        onClick = { viewModel.openExisting(source.id) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Text("Continue reading", style = MaterialTheme.typography.labelLarge)
                            Text(source.title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                        }
                    }
                }
            }
            items(books.sources, key = { it.id }) { source ->
                Surface(onClick = { viewModel.openExisting(source.id) }, modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium, tonalElevation = 0.dp) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(source.title, style = MaterialTheme.typography.titleLarge)
                        Text(if (source.availability == SourceAvailability.AVAILABLE) "${source.format.name} · Stored on this device" else "Document missing · Writing retained",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { testTag = "library-empty-card" },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
            ) {
                when (val current = state) {
                    LibraryUiState.Empty -> EmptyLibraryState()
                    is LibraryUiState.Books -> Unit
                    LibraryUiState.Loading -> LoadingLibraryState()
                    is LibraryUiState.Error -> ErrorLibraryState(current.message)
                }
            }
        }
    }
    result?.let { outcome ->
        AlertDialog(
            onDismissRequest = viewModel::dismissResult,
            title = { Text(when (outcome) {
                is ImportResult.Imported -> "Added to your library"
                is ImportResult.Duplicate -> "Already in your library"
                is ImportResult.Unsupported -> "Unsupported document"
                is ImportResult.Failed -> "Import failed"
            }) },
            text = { Text(when (outcome) {
                is ImportResult.Imported -> "This book stays on your device. Nothing was uploaded. The original file is unchanged."
                is ImportResult.Duplicate -> "This exact document is already stored on this device. No second copy was added."
                is ImportResult.Unsupported -> outcome.reason
                is ImportResult.Failed -> outcome.reason
            }) },
            confirmButton = {
                if (outcome is ImportResult.Duplicate) TextButton(onClick = { viewModel.openExisting(outcome.sourceId) }) { Text("Open existing book") }
                else TextButton(onClick = viewModel::dismissResult) { Text("Done") }
            },
            dismissButton = { if (outcome is ImportResult.Duplicate) TextButton(onClick = viewModel::dismissResult) { Text("Cancel") } },
        )
    }
    selected?.let { source ->
        if (source.availability == SourceAvailability.AVAILABLE &&
            (source.format == im.commonplace.reader.reader.DocumentFormat.EPUB || im.commonplace.reader.BuildConfig.PDF_ENGINE_ID.isNotBlank())) {
            androidx.compose.runtime.LaunchedEffect(source.id) {
                viewModel.closeSource()
                context.startActivity(android.content.Intent(context, im.commonplace.reader.ReaderActivity::class.java).putExtra("sourceId", source.id))
            }
        } else AlertDialog(onDismissRequest = viewModel::closeSource,
            title = { Text(source.title) },
            text = { Text(if (source.availability == SourceAvailability.MISSING)
                "The app-owned document is missing. Source metadata and writing are retained. Reattachment is not implemented yet."
                else "This PDF comparison is not implemented yet.") },
            confirmButton = { TextButton(onClick = viewModel::closeSource) { Text("Close") } })
    }
}

@Composable
private fun EmptyLibraryState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OpenBookMark()
        Spacer(Modifier.height(22.dp))
        Text(
            text = "No books yet",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Add a book to begin reading.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Your library is stored locally.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LoadingLibraryState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun ErrorLibraryState(message: String) {
    Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Library unavailable", style = MaterialTheme.typography.titleMedium)
        Text(message, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun OpenBookMark() {
    val color = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.Canvas(
        modifier = Modifier
            .size(width = 74.dp, height = 54.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.secondaryContainer),
    ) {
        val x = size.width / 2f
        val top = size.height * .14f
        val bottom = size.height * .84f
        val fold = androidx.compose.ui.graphics.Path().apply {
            moveTo(8f, top)
            quadraticTo(x * .72f, top - 2f, x, top + 7f)
            quadraticTo(x * 1.28f, top - 2f, size.width - 8f, top)
            lineTo(size.width - 8f, bottom)
            quadraticTo(x * 1.26f, bottom - 5f, x, bottom + 1f)
            quadraticTo(x * .74f, bottom - 5f, 8f, bottom)
            close()
        }
        drawPath(fold, color)
        drawLine(
            color,
            androidx.compose.ui.geometry.Offset(x, top + 7f),
            androidx.compose.ui.geometry.Offset(x, bottom + 1f),
            strokeWidth = 1.5.dp.toPx(),
        )
        listOf(.34f, .49f, .64f).forEach { fraction ->
            val y = size.height * fraction
            drawLine(
                color.copy(alpha = .55f),
                androidx.compose.ui.geometry.Offset(14f, y),
                androidx.compose.ui.geometry.Offset(x - 6f, y),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color.copy(alpha = .55f),
                androidx.compose.ui.geometry.Offset(x + 6f, y),
                androidx.compose.ui.geometry.Offset(size.width - 14f, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}
