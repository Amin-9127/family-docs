package com.aminx.familydocs.ui

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aminx.familydocs.R
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

class Capture(val scan: () -> Unit, val importPdf: () -> Unit, val importPhotos: () -> Unit)

/** Google document scanner + PDF import. Pages land in vm.pendingPages, then [onReady] runs. */
@Composable
fun rememberCapture(vm: AppViewModel, append: Boolean = false, onReady: () -> Unit): Capture {
    val ctx = LocalContext.current
    val ready by rememberUpdatedState(onReady)
    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val result = GmsDocumentScanningResult.fromActivityResultIntent(res.data)
            val uris: List<Uri> = result?.pages?.map { it.imageUri } ?: emptyList()
            if (uris.isNotEmpty()) vm.loadPendingFromUris(uris, append) { ready() }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.loadPendingFromPdf(uri, append) { ready() }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) vm.loadPendingFromPhotos(uris, append) { ready() }
    }
    return Capture(
        scan = {
            val options = GmsDocumentScannerOptions.Builder()
                .setGalleryImportAllowed(true)
                .setPageLimit(10)
                .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
                .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
                .build()
            GmsDocumentScanning.getClient(options).getStartScanIntent(ctx.findActivity())
                .addOnSuccessListener { sender ->
                    vm.externalActivity = true
                    scanLauncher.launch(IntentSenderRequest.Builder(sender).build())
                }
                .addOnFailureListener { vm.toast(R.string.err_scanner) }
        },
        importPdf = {
            vm.externalActivity = true
            pdfLauncher.launch(arrayOf("application/pdf"))
        },
        importPhotos = {
            vm.externalActivity = true
            photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    )
}

@Composable
fun CaptureDialog(capture: Capture, onManual: (() -> Unit)? = null, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_document)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onDismiss(); capture.scan() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Outlined.DocumentScanner, null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.scan_camera), modifier = Modifier.weight(1f))
                }
                OutlinedButton(onClick = { onDismiss(); capture.importPhotos() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Outlined.PhotoLibrary, null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.upload_photos), modifier = Modifier.weight(1f))
                }
                OutlinedButton(onClick = { onDismiss(); capture.importPdf() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Outlined.PictureAsPdf, null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.import_pdf), modifier = Modifier.weight(1f))
                }
                if (onManual != null) OutlinedButton(onClick = { onDismiss(); onManual() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Outlined.EditNote, null)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.enter_manually), modifier = Modifier.weight(1f))
                }
                Text(stringResource(R.string.scan_hint), modifier = Modifier.padding(top = 4.dp))
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
