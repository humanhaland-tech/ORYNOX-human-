package com.example

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.example.ui.theme.MyApplicationTheme
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) { innerPadding ->
                    ClipForgeWebViewScreen(
                        activity = this,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

class WebAppInterface(
    private val activity: Activity,
    private val apiKey: String
) {
    @JavascriptInterface
    fun getGeminiApiKey(): String = apiKey

    @JavascriptInterface
    fun shareVideo(base64Data: String, filename: String) {
        try {
            // Clean base64 string (remove potential data:video/webm;base64, header)
            val cleanBase64 = if (base64Data.contains(",")) {
                base64Data.substring(base64Data.indexOf(",") + 1)
            } else {
                base64Data
            }
            
            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            val cacheDir = activity.cacheDir
            val file = File(cacheDir, filename)
            FileOutputStream(file).use { it.write(bytes) }
            
            val uri = FileProvider.getUriForFile(
                activity,
                "${activity.packageName}.fileprovider",
                file
            )
            
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (filename.endsWith(".mp4")) "video/mp4" else "video/webm"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(Intent.createChooser(intent, "Share Video"))
        } catch (e: Exception) {
            Log.e("ClipForge", "Error sharing video: ${e.message}", e)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ClipForgeWebViewScreen(activity: Activity, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.databaseEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                settings.mediaPlaybackRequiresUserGesture = false
                
                webChromeClient = object : WebChromeClient() {
                    // For modern APIs, WebChromeClient is useful for console logs
                }
                
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                        return false // load links inside the WebView
                    }
                }
                
                // Add Android JS interface
                val apiKey = BuildConfig.GEMINI_API_KEY
                addJavascriptInterface(WebAppInterface(activity, apiKey), "Android")
                
                loadUrl("file:///android_asset/index.html")
            }
        },
        update = { webView ->
            // Update logic if needed
        }
    )
}

