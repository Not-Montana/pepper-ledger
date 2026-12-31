package com.pepperledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.pepperledger.app.ui.PepperLedgerApp
import com.pepperledger.app.ui.PepperViewModel
import com.pepperledger.app.ui.theme.PepperLedgerTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PepperViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PepperLedgerTheme {
                PepperLedgerApp(viewModel = viewModel)
            }
        }
    }
}
