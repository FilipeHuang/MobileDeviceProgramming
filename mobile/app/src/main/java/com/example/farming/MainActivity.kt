package com.example.farming

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val health: HealthViewModel by viewModels()
    private val auth: AuthViewModel by viewModels()
    private val profile: ProfileViewModel by viewModels()
    private val search: SearchViewModel by viewModels()
    private val feed: FeedViewModel by viewModels()
    private val social: SocialViewModel by viewModels()
    private val notifications: NotificationsViewModel by viewModels()
    private val messaging: MessagingViewModel by viewModels()
    private val farm: FarmViewModel by viewModels()
    private val trades: TradesViewModel by viewModels()
    private val favorites: FavoritesViewModel by viewModels()
    private val shares: SharesViewModel by viewModels()
    private val dashboard: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SessionStore.init(applicationContext)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val user = auth.currentUser
                    if (user == null && auth.isVisitor) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text("Browsing as visitor")
                            Button(onClick = { auth.exitVisitor() }) {
                                Text("Log in / Register")
                            }
                            FeedScreen(feed, social, -1, readOnly = true)
                        }
                    } else if (user == null) {
                        AuthScreen(auth)
                    } else {
                        var tab by rememberSaveable { mutableIntStateOf(0) }
                        val chatUser = messaging.openUserId

                        BackHandler(enabled = chatUser != null) {
                            messaging.closeThread()
                        }

                        val notifPermission = rememberLauncherForActivityResult(
                            ActivityResultContracts.RequestPermission()
                        ) { }

                        LaunchedEffect(user.id) {
                            if (Build.VERSION.SDK_INT >= 33) {
                                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            notifications.resetPolling()
                            while (true) {
                                notifications.poll(applicationContext)
                                delay(15000)
                            }
                        }

                        if (chatUser != null) {
                            ChatScreen(messaging, chatUser) { messaging.closeThread() }
                        } else {
                            val tabs = listOf(
                                "🏠" to "Feed",
                                "⭐" to "Library",
                                "🌾" to "Farm",
                                "💬" to "Inbox",
                                "👤" to "Profile"
                            )
                            Scaffold(
                                bottomBar = {
                                    NavigationBar {
                                        tabs.forEachIndexed { index, item ->
                                            NavigationBarItem(
                                                selected = tab == index,
                                                onClick = { tab = index },
                                                icon = { Text(item.first) },
                                                label = { Text(item.second) }
                                            )
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Column(
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .padding(horizontal = 16.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    when (tab) {
                                        0 -> {
                                            FeedScreen(
                                                feed,
                                                social,
                                                user.id,
                                                favorites = favorites,
                                                shares = shares
                                            )
                                        }
                                        1 -> {
                                            FavoritesScreen(favorites, user.id)
                                            SharesScreen(shares, user.id)
                                        }
                                        2 -> {
                                            FarmScreen(farm, user.id)
                                            TradesScreen(trades, user.id)
                                        }
                                        3 -> {
                                            MessagingScreen(messaging, user.id)
                                            NotificationsScreen(notifications)
                                        }
                                        else -> {
                                            Text("Logged in as " + user.username)
                                            Button(onClick = { auth.logout() }) { Text("Log out") }
                                            ProfileScreen(user, profile)
                                            DashboardScreen(dashboard, user.id)
                                            SearchScreen(
                                                search,
                                                user.id,
                                                { messaging.openThread(it) },
                                                { farm.visit(it); tab = 2 }
                                            )
                                            Button(onClick = { health.check() }) {
                                                Text("Check services")
                                            }
                                            health.results.entries.forEach {
                                                Text(it.key + ": " + it.value)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}