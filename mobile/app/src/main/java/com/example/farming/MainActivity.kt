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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
private fun OfflineBanner() {
    if (!Connectivity.online) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Text(
                "📡 Offline - showing saved content. Posting and interactions are paused.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

class MainActivity : ComponentActivity() {

    private val health: HealthViewModel by viewModels()
    private val auth: AuthViewModel by viewModels()
    private val profile: ProfileViewModel by viewModels()
    private val publicProfile: PublicProfileViewModel by viewModels()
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
        FeedCache.init(applicationContext)
        Connectivity.start(applicationContext)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val user = auth.currentUser
                    if (user == null && auth.isVisitor) {
                        var vTab by rememberSaveable { mutableIntStateOf(0) }
                        var vProfile by rememberSaveable { mutableStateOf<Int?>(null) }
                        val openedProfile = vProfile

                        BackHandler(enabled = openedProfile != null) { vProfile = null }

                        if (openedProfile != null) {
                            PublicProfileScreen(
                                publicProfile,
                                openedProfile,
                                null,
                                { vProfile = null },
                                { },
                                { }
                            )
                        } else {
                            Scaffold(
                                bottomBar = {
                                    NavigationBar {
                                        NavigationBarItem(
                                            selected = vTab == 0,
                                            onClick = { vTab = 0 },
                                            icon = { Text("🏠") },
                                            label = { Text("Feed") }
                                        )
                                        NavigationBarItem(
                                            selected = vTab == 1,
                                            onClick = { vTab = 1 },
                                            icon = { Text("🔍") },
                                            label = { Text("People") }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Column(
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .padding(horizontal = 16.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("👀 Visitor mode")
                                        Button(onClick = { auth.exitVisitor() }) {
                                            Text("Log in / Register")
                                        }
                                    }
                                    OfflineBanner()
                                    if (vTab == 0) {
                                        FeedScreen(
                                            feed,
                                            social,
                                            -1,
                                            readOnly = true,
                                            onOpenProfile = { vProfile = it }
                                        )
                                    } else {
                                        SearchScreen(
                                            search,
                                            -1,
                                            { },
                                            { },
                                            { vProfile = it },
                                            readOnly = true
                                        )
                                    }
                                }
                            }
                        }
                    } else if (user == null) {
                        AuthScreen(auth)
                    } else {
                        var tab by rememberSaveable { mutableIntStateOf(0) }
                        var profileId by rememberSaveable { mutableStateOf<Int?>(null) }
                        val chatUser = messaging.openUserId
                        val openedProfile = profileId

                        BackHandler(enabled = chatUser != null) {
                            messaging.closeThread()
                        }
                        BackHandler(enabled = chatUser == null && openedProfile != null) {
                            profileId = null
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
                        } else if (openedProfile != null) {
                            PublicProfileScreen(
                                publicProfile,
                                openedProfile,
                                user.id,
                                { profileId = null },
                                {
                                    profileId = null
                                    messaging.openThread(it)
                                },
                                {
                                    profileId = null
                                    farm.visit(it)
                                    tab = 2
                                }
                            )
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
                                    OfflineBanner()
                                    when (tab) {
                                        0 -> {
                                            FeedScreen(
                                                feed,
                                                social,
                                                user.id,
                                                favorites = favorites,
                                                shares = shares,
                                                onOpenProfile = { profileId = it }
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
                                            ProfileScreen(user, profile) { auth.logout() }
                                            DashboardScreen(dashboard, user.id)
                                            SearchScreen(
                                                search,
                                                user.id,
                                                { messaging.openThread(it) },
                                                { farm.visit(it); tab = 2 },
                                                { profileId = it }
                                            )
                                            Button(onClick = { health.check() }) {
                                                Text("🩺 Check services")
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