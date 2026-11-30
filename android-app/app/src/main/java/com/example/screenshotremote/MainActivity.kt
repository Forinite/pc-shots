package com.example.screenshotremote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) { ScreenshotScreen() }
            }
        }
    }
}

@Composable
fun ScreenshotScreen() {
    var address by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("1234") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var screenshot by remember { mutableStateOf<Bitmap?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Screenshot Remote", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("PC address (e.g. 192.168.1.20:8765)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it },
            label = { Text("PIN") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            enabled = !loading && address.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                loading = true
                error = null
                scope.launch {
                    try {
                        screenshot = fetchScreenshot(address.trim(), pin.trim())
                    } catch (e: Exception) {
                        error = e.message ?: "Something went wrong"
                    } finally {
                        loading = false
                    }
                }
            },
        ) {
            Text(if (loading) "Waiting for PC..." else "Take screenshot")
        }

        if (loading) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
            }
        }

        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        screenshot?.let { bmp ->
            Spacer(Modifier.height(4.dp))
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Screenshot from PC",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private suspend fun fetchScreenshot(address: String, pin: String): Bitmap =
    withContext(Dispatchers.IO) {
        val hostPort = if (address.contains(":")) address else "$address:8765"
        val conn = URL("http://$hostPort/screenshot").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 5_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("X-Pin", pin)
            when (val code = conn.responseCode) {
                200 -> conn.inputStream.use {
                    BitmapFactory.decodeStream(it)
                        ?: throw IllegalStateException("Could not decode image")
                }
                401 -> throw IllegalStateException("Wrong PIN")
                else -> throw IllegalStateException("PC replied with error $code")
            }
        } catch (e: java.net.SocketTimeoutException) {
            throw IllegalStateException("Timed out. Check the address and that both devices are on the same Wi-Fi.")
        } catch (e: java.io.IOException) {
            throw IllegalStateException("Can't reach the PC (${e.message}). Check address, Wi-Fi and firewall.")
        } finally {
            conn.disconnect()
        }
    }
