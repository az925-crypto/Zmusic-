package com.zaaam.Ztube.ui.profile

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zaaam.Ztube.ui.theme.Bg2
import com.zaaam.Ztube.ui.theme.GradientAccent
import com.zaaam.Ztube.ui.theme.LineColor
import com.zaaam.Ztube.ui.theme.TextFaint

@Composable
fun ProfileScreen(viewModel: ProfileViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val name by viewModel.name.collectAsState()
    val incognito by viewModel.incognito.collectAsState()
    var showEdit by remember { mutableStateOf(false) }

    if (showEdit) {
        var newName by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text("Ganti nama") },
            text = { OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("Nama") }) },
            confirmButton = { TextButton(onClick = { viewModel.setName(newName); showEdit = false }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Batal") } }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(end = 12.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", tint = MaterialTheme.colorScheme.onBackground) }
            Text("Profil", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        }

        // Header profil
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(GradientAccent))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("Akun lokal · tanpa login", style = MaterialTheme.typography.bodySmall, color = TextFaint)
            }
            IconButton(onClick = { showEdit = true }) { Icon(Icons.Default.Edit, "Ganti nama", tint = MaterialTheme.colorScheme.primary) }
        }

        // Mode Samaran
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp)).background(Bg2).border(1.dp, LineColor, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Icon(Icons.Default.VisibilityOff, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Mode Samaran", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Text("Video yang ditonton nggak dicatat ke Riwayat", style = MaterialTheme.typography.bodySmall, color = TextFaint)
            }
            Switch(
                checked = incognito,
                onCheckedChange = { viewModel.setIncognito(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary)
            )
        }

        Spacer(Modifier.size(8.dp))
        // Tombol akun (kosmetik — tanpa sistem akun)
        listOf("Akun Google", "Ganti akun").forEach { label ->
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
                    .clickable { Toast.makeText(context, "Ztube tanpa sistem akun (lokal aja)", Toast.LENGTH_SHORT).show() }
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            )
        }
    }
}
