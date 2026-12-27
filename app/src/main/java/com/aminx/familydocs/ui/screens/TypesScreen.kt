package com.aminx.familydocs.ui.screens

import androidx.compose.foundation.layout.Arrangement
import com.aminx.familydocs.ui.theme.TypeScale
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aminx.familydocs.R
import com.aminx.familydocs.data.AppData
import com.aminx.familydocs.data.DocTypes
import com.aminx.familydocs.ui.AppViewModel
import com.aminx.familydocs.ui.FdCard
import com.aminx.familydocs.ui.SectionTitle
import com.aminx.familydocs.ui.theme.LocalFd

@Composable
fun TypesScreen(vm: AppViewModel, data: AppData, onBack: () -> Unit) {
    val fd = LocalFd.current
    val ctx = LocalContext.current
    var editKey by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleteKey by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = fd.bg,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.doc_types)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = fd.bg)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true }, containerColor = fd.accent, contentColor = fd.onAccent,
                icon = { Icon(Icons.Outlined.Add, null) }, text = { Text(stringResource(R.string.add_type), fontWeight = FontWeight.Bold) }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text(stringResource(R.string.types_sub), color = fd.muted, style = TypeScale.sm) }
            item { SectionTitle(stringResource(R.string.built_in_types)) }
            items(DocTypes.builtIn, key = { it.first }) { (key, _) ->
                FdCard {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(DocTypes.name(ctx, data, key), color = fd.ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { editKey = key }) { Icon(Icons.Outlined.Edit, stringResource(R.string.rename), tint = fd.muted) }
                        Switch(checked = key !in data.hiddenTypes, onCheckedChange = { vm.toggleHidden(key) })
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.custom_types)) }
            if (data.customTypes.isEmpty()) item { Text(stringResource(R.string.no_custom_types), color = fd.muted) }
            items(data.customTypes, key = { it.key }) { t ->
                FdCard {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(t.name, color = fd.ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { editKey = t.key }) { Icon(Icons.Outlined.Edit, stringResource(R.string.rename), tint = fd.muted) }
                        IconButton(onClick = { deleteKey = t.key }) { Icon(Icons.Outlined.Delete, stringResource(R.string.delete), tint = fd.muted) }
                    }
                }
            }
        }
    }

    if (adding) NameDialog(stringResource(R.string.add_type), "", onDismiss = { adding = false }) { adding = false; vm.addType(it) }
    editKey?.let { key ->
        NameDialog(stringResource(R.string.rename), DocTypes.name(ctx, data, key), onDismiss = { editKey = null }) { editKey = null; vm.renameType(key, it) }
    }
    deleteKey?.let { key ->
        AlertDialog(
            onDismissRequest = { deleteKey = null },
            title = { Text(stringResource(R.string.delete_type_q)) },
            text = { Text(stringResource(R.string.delete_type_msg)) },
            confirmButton = { TextButton(onClick = { deleteKey = null; vm.deleteType(key) }) { Text(stringResource(R.string.delete), color = fd.red) } },
            dismissButton = { TextButton(onClick = { deleteKey = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column { OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.type_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        },
        confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
