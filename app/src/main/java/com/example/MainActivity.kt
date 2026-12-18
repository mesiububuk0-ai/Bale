package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ConnectivityObserver
import com.example.data.MadrasahRepository
import com.example.ui.AuthScreen
import com.example.ui.MadrasahViewModel
import com.example.ui.SimfoniApp
import com.example.ui.theme.SimfoniAlHikamTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SimfoniAlHikamTheme {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    val uid = user.uid
    key(uid) {
      AuthenticatedSimfoniHost(user = user)
    }
  }
}

@Composable
private fun AuthenticatedSimfoniHost(user: FirebaseUser) {
  val uid = user.uid
  val displayName = user.displayName ?: "Warga Al-Hikam"
  val email = user.email

  val viewModel: MadrasahViewModel =
    viewModel(
      key = uid,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val connectivityObserver = ConnectivityObserver(app)
            val repository = MadrasahRepository(app, connectivityObserver)
            MadrasahViewModel(
              repository = repository,
              connectivityObserver = connectivityObserver,
              currentUserId = uid,
              userDisplayName = displayName,
              userEmail = email,
            )
          }
        },
    )

  SimfoniApp(
    viewModel = viewModel,
    userDisplayName = displayName,
    userEmail = email,
  )
}
