package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPolicyEntity
import com.example.data.local.ChildAgeGroup
import com.example.data.local.NotificationEntity
import com.example.data.local.PinVerifyOutcome
import com.example.data.remote.RemoteConnectionState
import com.example.permissions.PermissionManager
import com.example.permissions.ProtectionRemovalResult
import com.example.ui.components.HcBrandLogo
import com.example.ui.components.StatusPill
import com.example.ui.theme.HcAmber
import com.example.ui.theme.HcAmberBg
import com.example.ui.theme.HcBackground
import com.example.ui.theme.HcLightBlue
import com.example.ui.theme.HcNavy
import com.example.ui.theme.HcPrimaryBlue
import com.example.ui.theme.HcSurfaceBorder
import com.example.ui.theme.HcSurfaceWhite
import com.example.ui.theme.HcTextSecondary
import com.example.viewmodel.HappyChildrenUiState
import com.example.viewmodel.ParentMainTab

import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import com.example.data.local.ScreenCaptureEntity
import com.example.data.local.VoiceMessageEntity
import com.example.data.model.PerAppExtraTimeMode

@Composable
fun ParentDashboardScreen(
    state: HappyChildrenUiState,
    onSelectTab: (ParentMainTab) -> Unit,
    onPairDevice: (String, String) -> Unit,
    onUnlinkDevice: () -> Unit,
    onUpdateAppPolicy: (AppPolicyEntity) -> Unit,
    onUpdateAllAppsAllowed: (Set<String>?, Boolean) -> Unit = { _, _ -> },
    onUpdateAllAppsManaged: (Set<String>?, Boolean) -> Unit = { _, _ -> },
    onGrantAppExtraTime: (String, Int) -> Unit = { _, _ -> },
    onResetAndLockApp: (String) -> Unit = {},
    onUpdateLocationSettings: (Boolean, Int) -> Unit,
    onUpdateGpsIntervals: (Int, Int, Int, Float) -> Unit = { _, _, _, _ -> },
    onRefreshLocation: () -> Unit,
    onReconnectLocation: () -> Unit = onRefreshLocation,
    onSyncPendingLocations: () -> Unit = {},
    onSavePolicySettings: (String, ChildAgeGroup, Int, Int, Int, Boolean, Int, Int, Boolean, Int, Int, Boolean, Int, Boolean) -> Unit,
    onSaveDailyTotalRules: (Int, Int, Int, PerAppExtraTimeMode, Int, Int, Int, Int, Int, Boolean, Int, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onOpenWallpaperEditor: (String) -> Unit = {},
    onSelectSavedWallpaper: (String) -> Unit = {},
    onDeleteSavedWallpaper: (String) -> Unit = {},
    onRestoreDefaultWallpaper: () -> Unit = {},
    onSaveSupabaseConfig: (String, String) -> Unit,
    onRespondAlert: (NotificationEntity, Boolean) -> Unit,
    onRespondAlertWithMinutes: (NotificationEntity, Boolean, Int?) -> Unit = { n, approve, _ -> onRespondAlert(n, approve) },
    onOfferCounteroffer: (Long, Int) -> Unit = { _, _ -> },
    onConfirmAlertOnly: (Long) -> Unit = {},
    onMarkAlertRead: (Long) -> Unit,
    onOpenQuizManager: () -> Unit,
    onOpenErrandManager: () -> Unit = {},
    onOpenReadingMissionManager: () -> Unit = {},
    onOpenAdminWizard: () -> Unit = {},
    onOpenPermissionSetup: () -> Unit = {},
    onSelectVoiceMaxDuration: (Int) -> Unit = {},
    onStartVoiceRecording: () -> Unit = {},
    onStopVoiceRecording: () -> Unit = {},
    onToggleVoicePreview: () -> Unit = {},
    onReRecordVoice: () -> Unit = {},
    onSaveVoiceDraft: () -> Unit = {},
    onSendVoiceMessage: () -> Unit = {},
    onSendDraftVoice: (VoiceMessageEntity) -> Unit = {},
    onDeleteVoiceMessage: (String) -> Unit = {},
    onSyncVoiceMessages: () -> Unit = {},
    onPlayAudioClip: (String) -> Unit = {},
    onPauseAudioClip: () -> Unit = {},
    onStopAudioClip: () -> Unit = {},
    onApproveReadingSubmission: (String, String) -> Unit = { _, _ -> },
    onRequestReadingRetry: (String, String) -> Unit = { _, _ -> },
    onRequestScreenCapture: () -> Unit = {},
    onTriggerOsConsentCapture: (ScreenCaptureEntity) -> Unit = {},
    onDeleteScreenCapture: (String) -> Unit = {},
    onDeleteAllScreenCaptures: () -> Unit = {},
    onSaveScreensaverSettings: (Boolean, Int, Boolean, String, String) -> Unit = { _, _, _, _, _ -> },
    onSetScreensaverPin: (String) -> Unit = {},
    onClearScreensaverPin: () -> Unit = {},
    onPickScreensaverWallpaper: (Uri) -> Unit = {},
    onDeleteScreensaverWallpaper: () -> Unit = {},
    onOpenScreensaverPreview: () -> Unit = {},
    onOpenErrorLogs: () -> Unit = {},
    onVerifyPin: suspend (String) -> PinVerifyOutcome,
    onSetupPin: suspend (String) -> Unit,
    onRemoveProtectionAfterPin: suspend (Activity?, Boolean) -> ProtectionRemovalResult,
    onDeleteAllData: () -> Unit,
    onRefreshSystemStates: () -> Unit,
    onClearBanner: () -> Unit,
    onLogoutExit: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshSystemStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK || result.resultCode == Activity.RESULT_CANCELED) {
            onRefreshSystemStates()
        }
    }

    LaunchedEffect(state.bannerMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearBanner()
        }
    }

    BackHandler(onBack = onLogoutExit)

    val phoneBottomItems = remember {
        listOf(
            Triple(ParentMainTab.DASHBOARD, Icons.Filled.Dashboard, 0),
            Triple(ParentMainTab.LOCATION, Icons.Filled.LocationOn, 0),
            Triple(ParentMainTab.DEVELOPER, Icons.Filled.Mic, 0),
            Triple(ParentMainTab.SCREEN_CAPTURE, Icons.Filled.CameraAlt, 0),
            Triple(ParentMainTab.SETTINGS, Icons.Filled.Settings, 0)
        )
    }

    val railItems = remember(state.unreadAlertsCount) {
        listOf(
            Triple(ParentMainTab.DASHBOARD, Icons.Filled.Dashboard, 0),
            Triple(ParentMainTab.LOCATION, Icons.Filled.LocationOn, 0),
            Triple(ParentMainTab.DEVELOPER, Icons.Filled.Mic, 0),
            Triple(ParentMainTab.SCREEN_CAPTURE, Icons.Filled.CameraAlt, 0),
            Triple(ParentMainTab.APP_LIMITS, Icons.Filled.Apps, 0),
            Triple(ParentMainTab.SETTINGS, Icons.Filled.Settings, 0),
            Triple(ParentMainTab.ALERTS, Icons.Filled.Notifications, state.unreadAlertsCount)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = HcBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Surface(
                    color = HcSurfaceWhite,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, HcSurfaceBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HcBrandLogo(size = 38.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "부모 관리자 대시보드",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = HcNavy
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_header_title")
                            )
                            IconButton(
                                onClick = { onSelectTab(ParentMainTab.ALERTS) },
                                modifier = Modifier.testTag("parent_header_alerts_button")
                            ) {
                                NavTabIcon(Icons.Filled.Notifications, "알림", state.unreadAlertsCount)
                            }
                            IconButton(
                                onClick = onLogoutExit,
                                modifier = Modifier.testTag("parent_header_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                    contentDescription = "자녀 모드 또는 초기 화면으로 나가기",
                                    tint = HcNavy
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${state.config.childName}의 스마트폰 · ${state.selectedParentTab.labelKo}",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val (pillColor, pillBg) = when (state.remoteConnectionState) {
                                RemoteConnectionState.CONNECTED -> HcPrimaryBlue to HcLightBlue
                                RemoteConnectionState.CONFIGURED_OFFLINE -> HcAmber to HcAmberBg
                                RemoteConnectionState.LOCAL_ONLY -> HcTextSecondary to Color(0xFFF1F5F9)
                            }
                            StatusPill(
                                text = state.remoteConnectionState.labelKo,
                                textColor = pillColor,
                                backgroundColor = pillBg,
                                modifier = Modifier.testTag("parent_header_connection_pill")
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    Surface(
                        color = HcSurfaceWhite,
                        border = BorderStroke(1.dp, HcSurfaceBorder),
                        shadowElevation = 6.dp
                    ) {
                        NavigationBar(
                            containerColor = HcSurfaceWhite,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            phoneBottomItems.forEach { (tab, icon, badge) ->
                                NavigationBarItem(
                                    selected = state.selectedParentTab == tab,
                                    onClick = { onSelectTab(tab) },
                                    alwaysShowLabel = true,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("parent_tab_${tab.name.lowercase()}"),
                                    icon = { NavTabIcon(icon, tab.labelKo, badge) },
                                    label = {
                                        Text(
                                            text = tab.labelKo,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (state.selectedParentTab == tab) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = HcNavy,
                                        selectedTextColor = HcNavy,
                                        indicatorColor = HcLightBlue,
                                        unselectedIconColor = HcTextSecondary,
                                        unselectedTextColor = HcTextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = HcSurfaceWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        railItems.forEach { (tab, icon, badge) ->
                            NavigationRailItem(
                                selected = state.selectedParentTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = { NavTabIcon(icon, tab.labelKo, badge) },
                                label = { Text(tab.labelKo) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = HcNavy,
                                    selectedTextColor = HcNavy,
                                    indicatorColor = HcLightBlue
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = state.selectedParentTab.name) {
                            when (state.selectedParentTab) {
                                ParentMainTab.DASHBOARD -> DashboardTabContent(
                                    state = state,
                                    onPairDevice = onPairDevice,
                                    onUnlinkDevice = onUnlinkDevice,
                                    onGoToAppLimits = { onSelectTab(ParentMainTab.APP_LIMITS) },
                                    onOpenQuizManager = onOpenQuizManager,
                                    onOpenErrandManager = onOpenErrandManager,
                                    onOpenReadingMissionManager = onOpenReadingMissionManager,
                                    onOpenWizard = onOpenAdminWizard,
                                    onOpenVoiceTab = { onSelectTab(ParentMainTab.VOICE_MESSAGES) },
                                    onOpenScreenCaptureTab = { onSelectTab(ParentMainTab.SCREEN_CAPTURE) },
                                    onSyncPendingLocations = onSyncPendingLocations,
                                    onRespondAlertWithMinutes = onRespondAlertWithMinutes,
                                    onOfferCounteroffer = onOfferCounteroffer
                                )
                                ParentMainTab.LOCATION -> LocationTabContent(
                                    state = state,
                                    onUpdateLocationSettings = onUpdateLocationSettings,
                                    onUpdateGpsIntervals = onUpdateGpsIntervals,
                                    onRefreshLocation = onRefreshLocation,
                                    onSyncPendingLocations = onSyncPendingLocations,
                                    onRefreshPermissions = onRefreshSystemStates,
                                    onReconnectLocation = onReconnectLocation
                                )
                                ParentMainTab.DEVELOPER -> ParentDeveloperScreen(
                                    onOpenVoice = { onSelectTab(ParentMainTab.VOICE_MESSAGES) }
                                )
                                ParentMainTab.VOICE_MESSAGES -> VoiceMessagesTabContent(
                                    state = state,
                                    onSelectMaxDuration = onSelectVoiceMaxDuration,
                                    onStartRecording = onStartVoiceRecording,
                                    onStopRecording = onStopVoiceRecording,
                                    onTogglePreview = onToggleVoicePreview,
                                    onReRecord = onReRecordVoice,
                                    onSaveDraft = onSaveVoiceDraft,
                                    onSendVoice = onSendVoiceMessage,
                                    onSendDraft = onSendDraftVoice,
                                    onDeleteVoice = onDeleteVoiceMessage,
                                    onSyncVoices = onSyncVoiceMessages,
                                    onRefreshPermissions = onRefreshSystemStates,
                                    onPlayAudioClip = onPlayAudioClip,
                                    onPauseAudioClip = onPauseAudioClip,
                                    onStopAudioClip = onStopAudioClip,
                                    onApproveReadingSubmission = onApproveReadingSubmission,
                                    onRequestReadingRetry = onRequestReadingRetry
                                )
                                ParentMainTab.SCREEN_CAPTURE -> ScreenCaptureTabContent(
                                    state = state,
                                    onRequestScreenCapture = onRequestScreenCapture,
                                    onTriggerOsConsentCapture = onTriggerOsConsentCapture,
                                    onDeleteCapture = onDeleteScreenCapture,
                                    onDeleteAllCaptures = onDeleteAllScreenCaptures
                                )
                                ParentMainTab.APP_LIMITS -> AppLimitsTabContent(
                                    state = state,
                                    onUpdatePolicy = onUpdateAppPolicy,
                                    onUpdateAllAppsAllowed = onUpdateAllAppsAllowed,
                                    onUpdateAllAppsManaged = onUpdateAllAppsManaged,
                                    onGrantAppExtraTime = onGrantAppExtraTime,
                                    onResetAndLockApp = onResetAndLockApp
                                )
                                ParentMainTab.SETTINGS -> SettingsTabContent(
                                    state = state,
                                    onSavePolicySettings = onSavePolicySettings,
                                    onUpdateGpsIntervals = onUpdateGpsIntervals,
                                    onSaveDailyTotalRules = onSaveDailyTotalRules,
                                    onOpenWallpaperEditor = onOpenWallpaperEditor,
                                    onSelectSavedWallpaper = onSelectSavedWallpaper,
                                    onDeleteSavedWallpaper = onDeleteSavedWallpaper,
                                    onRestoreDefaultWallpaper = onRestoreDefaultWallpaper,
                                    onSaveSupabaseConfig = onSaveSupabaseConfig,
                                    onRequestDefaultHome = {
                                        val roleIntent = PermissionManager.buildRequestHomeRoleIntent(context)
                                        if (roleIntent != null) {
                                            roleLauncher.launch(roleIntent)
                                        } else {
                                            roleLauncher.launch(PermissionManager.buildHomeSettingsIntent())
                                        }
                                    },
                                    onRefreshSystemStates = onRefreshSystemStates,
                                    onOpenQuizManager = onOpenQuizManager,
                                    onOpenErrandManager = onOpenErrandManager,
                                    onOpenReadingMissionManager = onOpenReadingMissionManager,
                                    onOpenAdminWizard = onOpenAdminWizard,
                                    onOpenPermissionSetup = onOpenPermissionSetup,
                                    onVerifyPin = onVerifyPin,
                                    onSetupPin = onSetupPin,
                                    onRemoveProtectionAfterPin = onRemoveProtectionAfterPin,
                                    onDeleteAllData = onDeleteAllData,
                                    onSaveScreensaverSettings = onSaveScreensaverSettings,
                                    onSetScreensaverPin = onSetScreensaverPin,
                                    onClearScreensaverPin = onClearScreensaverPin,
                                    onPickScreensaverWallpaper = onPickScreensaverWallpaper,
                                    onDeleteScreensaverWallpaper = onDeleteScreensaverWallpaper,
                                    onOpenScreensaverPreview = onOpenScreensaverPreview,
                                    onOpenErrorLogs = onOpenErrorLogs,
                                    onSyncPendingLocations = onSyncPendingLocations
                                )
                                ParentMainTab.ALERTS -> AlertsTabContent(
                                    state = state,
                                    onRespondAlert = onRespondAlert,
                                    onRespondAlertWithMinutes = onRespondAlertWithMinutes,
                                    onOfferCounteroffer = onOfferCounteroffer,
                                    onConfirmAlertOnly = onConfirmAlertOnly,
                                    onMarkRead = onMarkAlertRead
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(icon: ImageVector, description: String, badgeCount: Int) {
    if (badgeCount > 0) {
        BadgedBox(badge = { Badge { Text(badgeCount.coerceAtMost(99).toString()) } }) {
            Icon(imageVector = icon, contentDescription = description)
        }
    } else {
        Icon(imageVector = icon, contentDescription = description)
    }
}
