package vn.io.zy.svmail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import vn.io.zy.svmail.ui.SvMailScreen
import vn.io.zy.svmail.ui.theme.SvMailTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SvMailTheme {
                SvMailScreen()
            }
        }
    }
}
