package com.shizuku.gamebooster

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizuku.gamebooster.overlay.FloatingWindowService
import com.shizuku.gamebooster.shizuku.ShizukuShell
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    private val isShizukuReady = mutableStateOf(false)

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        isShizukuReady.value = grantResult == PackageManager.PERMISSION_GRANTED
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        checkShizukuStatus()

        setContent {
            val darkColors = darkColorScheme(
                primary = Color(0xFF00E5FF),
                background = Color(0xFF0D0D14),
                surface = Color(0xFF171722),
                onPrimary = Color.Black,
                onBackground = Color.White,
                onSurface = Color.White
            )

            MaterialTheme(colorScheme = darkColors) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    GameBoosterDashboard(
                        isShizukuReady = isShizukuReady.value,
                        onRequestShizuku = {
                            if (ShizukuShell.isShizukuAvailable()) {
                                ShizukuShell.requestPermission()
                            } else {
                                Toast.makeText(this, "Jalankan layanan Shizuku terlebih dahulu!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onToggleOverlay = {
                            if (!Settings.canDrawOverlays(this)) {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                                startActivity(intent)
                                Toast.makeText(this, "Izinkan tampil di atas aplikasi lain", Toast.LENGTH_LONG).show()
                            } else {
                                val serviceIntent = Intent(this, FloatingWindowService::class.java)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    startForegroundService(serviceIntent)
                                } else {
                                    startService(serviceIntent)
                                }
                                Toast.makeText(this, "Floating Window diaktifkan!", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }

    private fun checkShizukuStatus() {
        isShizukuReady.value = ShizukuShell.hasPermission()
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(permissionListener)
    }
}

@Composable
fun GameBoosterDashboard(
    isShizukuReady: Boolean,
    onRequestShizuku: () -> Unit,
    onToggleOverlay: () -> Unit
) {
    val context = LocalContext.current
    var statusLog by remember { mutableStateOf("Siap digunakan.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "SHIZUKU BOOSTER",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Kartu Status Shizuku
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = if (isShizukuReady) Color(0xFF00E676) else Color(0xFFFF5252)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isShizukuReady) "Shizuku Terhubung" else "Izin Diperlukan",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isShizukuReady) "Akses shell aktif" else "Ketuk tombol di kanan",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
                if (!isShizukuReady) {
                    Button(onClick = onRequestShizuku) {
                        Text("Izinkan")
                    }
                }
            }
        }

        // Kartu Floating Window
        Button(
            onClick = onToggleOverlay,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Layers, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Aktifkan Floating Window Overlay", fontWeight = FontWeight.Bold)
        }

        Text("Optimasi Cepat (Shizuku)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionCard(
                title = "Lock 120Hz",
                icon = Icons.Default.Speed,
                modifier = Modifier.weight(1f),
                onClick = {
                    thread {
                        val res = ShizukuShell.setRefreshRate(120)
                        statusLog = if (res.isEmpty()) "Refresh rate dikunci ke 120Hz" else res
                    }
                }
            )
            ActionCard(
                title = "Matikan Animasi",
                icon = Icons.Default.Bolt,
                modifier = Modifier.weight(1f),
                onClick = {
                    thread {
                        val res = ShizukuShell.disableAnimations()
                        statusLog = if (res.isEmpty()) "Animasi sistem dimatikan (0x)" else res
                    }
                }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionCard(
                title = "Reset Animasi",
                icon = Icons.Default.Bolt,
                modifier = Modifier.weight(1f),
                onClick = {
                    thread {
                        val res = ShizukuShell.resetAnimations()
                        statusLog = if (res.isEmpty()) "Animasi dikembalikan normal (1x)" else res
                    }
                }
            )
            ActionCard(
                title = "Reset Resolusi",
                icon = Icons.Default.Layers,
                modifier = Modifier.weight(1f),
                onClick = {
                    thread {
                        val res = ShizukuShell.resetResolution()
                        statusLog = if (res.isEmpty()) "Resolusi layar di-reset" else res
                    }
                }
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF171722), RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Text(text = "Log: $statusLog", fontSize = 12.sp, color = Color(0xFFB0BEC5))
        }
    }
}

@Composable
fun ActionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.height(90.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
