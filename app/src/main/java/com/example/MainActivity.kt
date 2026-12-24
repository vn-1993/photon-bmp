package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ai.configureAppCheck
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.studio.StudioViewModel
import com.example.ui.StudioScreen
import com.example.ui.theme.PhotonStudioTheme

class MainActivity : ComponentActivity() {

    // Misma instancia que usa StudioScreen (ViewModel con alcance de la Activity):
    // permite abrir el BMP del intent externo directo en el estudio.
    private val studioViewModel: StudioViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        val saved = LanguagePreferences.load(newBase)
        val effective = AppLanguage.resolveEffective(saved)
        super.attachBaseContext(LanguagePreferences.createLocalizedContext(newBase, effective))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            PhotonStudioTheme {
                StudioScreen(viewModel = studioViewModel)
            }
        }

        // Solo en arranque frío: en recreaciones (rotación) no recargar el archivo
        // para no perder la edición en curso.
        if (savedInstanceState == null) {
            handleViewIntent(intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleViewIntent(intent)
    }

    /**
     * ACTION_VIEW con un .bmp (app fijada como predeterminada o elegida en el
     * selector): se abre directo como lienzo base por la ruta nativa 8-bit,
     * sin recuantizar.
     */
    private fun handleViewIntent(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_VIEW) return
        val uri: Uri = intent.data
            ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            ?: return
        studioViewModel.loadImageFromUri(contentResolver, uri)
    }
}
