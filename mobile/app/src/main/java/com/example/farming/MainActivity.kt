package com.example.farming

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text("Logged in as " + user.username)
                            Button(onClick = { auth.logout() }) { Text("Log out") }
                            FarmScreen(farm, user.id)
                            TradesScreen(trades, user.id)
                            MessagingScreen(messaging, user.id)
                            NotificationsScreen(notifications)
                            ProfileScreen(user, profile)
                            DashboardScreen(dashboard, user.id)
                            SearchScreen(
                                search,
                                user.id,
                                { messaging.openThread(it) },
                                { farm.visit(it) }
                            )
                            FavoritesScreen(favorites, user.id)
                            SharesScreen(shares, user.id)
                            FeedScreen(
                                feed,
                                social,
                                user.id,
                                favorites = favorites,
                                shares = shares
                            )
                            Button(onClick = { health.check() }) { Text("Check services") }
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