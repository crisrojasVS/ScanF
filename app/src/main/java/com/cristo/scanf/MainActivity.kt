package com.cristo.scanf

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.cristo.scanf.core.navigation.AppNavHost
import com.cristo.scanf.core.navigation.DeepLinkHandler
import com.cristo.scanf.features.security.data.datasource.CurrentActivityHolder
import com.cristo.scanf.ui.theme.ScanFTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var deepLinkHandler: DeepLinkHandler
    @Inject lateinit var activityHolder: CurrentActivityHolder

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        activityHolder.set(this)
        // Solo en el arranque real: al rotar no se repite la navegación.
        if (savedInstanceState == null) deepLinkHandler.handle(intent)
        setContent {
            ScanFTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost()
                }
            }
        }
    }

    override fun onDestroy() {
        activityHolder.clear(this)
        super.onDestroy()
    }

    /** La app ya estaba abierta y el usuario tocó una notificación. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkHandler.handle(intent)
    }
}
