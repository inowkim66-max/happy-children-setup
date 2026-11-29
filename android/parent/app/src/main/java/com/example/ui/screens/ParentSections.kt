package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import com.example.ui.components.HcGlassAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppPolicyEntity
import com.example.data.local.ChildAgeGroup
import com.example.data.local.NotificationEntity
import com.example.data.local.PinVerifyOutcome
import com.example.data.repository.ErrandAndGameManager
import com.example.permissions.AppBlockReason
import com.example.permissions.AppUsageLimitEvaluator
import com.example.permissions.PermissionManager
import com.example.permissions.ProtectionRemovalResult
import com.example.data.model.PerAppExtraTimeMode
import com.example.ui.components.AppDetailRestrictionDialog
import com.example.ui.components.AppUsageGuideDialog
import com.example.ui.components.DailyAllowanceStackedBarChart
import com.example.ui.components.DailyTotalAndRewardRulesCard
import com.example.ui.components.HcCard
import com.example.ui.components.LockTaskSetupGuideDialog
import com.example.ui.components.ParentProtectionRemovalCard
import com.example.ui.components.ParentScreensaverSettingsCard
import com.example.ui.components.SavedWallpaperGalleryCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UsageProgressRing
import com.example.ui.components.formatHourRangeKorean
import com.example.ui.components.formatMinutesKorean
import com.example.ui.components.formatTimestampKorean
import com.example.ui.theme.HcAmber
import com.example.ui.theme.HcAmberBg
import com.example.ui.theme.HcLightBlue
import com.example.ui.theme.HcNavy
import com.example.ui.theme.HcPrimaryBlue
import com.example.ui.theme.HcSuccessBg
import com.example.ui.theme.HcSuccessGreen
import com.example.ui.theme.HcSurfaceBorder
import com.example.ui.theme.HcTextPrimary
import com.example.ui.theme.HcTextSecondary
import com.example.ui.theme.HcWarningBg
import com.example.ui.theme.HcWarningRed
import com.example.ui.theme.TangerinePrimary
import com.example.ui.theme.TangerineSoft
import com.example.viewmodel.HappyChildrenUiState

@Composable
fun DashboardTabContent(
    state: HappyChildrenUiState,
    onPairDevice: (String, String) -> Unit,
    onUnlinkDevice: () -> Unit,
    onGoToAppLimits: () -> Unit,
    onOpenQuizManager: () -> Unit,
    onOpenErrandManager: () -> Unit = {},
    onOpenReadingMissionManager: () -> Unit = {},
    onOpenWizard: () -> Unit = {},
    onOpenVoiceTab: () -> Unit = {},
    onOpenScreenCaptureTab: () -> Unit = {},
    onSyncPendingLocations: () -> Unit = {},
    onRespondAlertWithMinutes: (NotificationEntity, Boolean, Int?) -> Unit = { _, _, _ -> },
    onOfferCounteroffer: (Long, Int) -> Unit = { _, _ -> }
) {
    var familyNameInput by remember(state.config.familyName) { mutableStateOf(state.config.familyName) }
    var childNameInput by remember(state.config.childName) { mutableStateOf(state.config.childName) }
    var selectedActivityCategory by remember { mutableStateOf<String?>(null) }
    val todayStartMs = ErrandAndGameManager.logicalDayStartMillis(System.currentTimeMillis(),
        state.config.dailyResetHour, state.config.dailyResetMinute)
    val todayNotifications = state.notifications.filter { it.createdAt >= todayStartMs }
    val pendingRequestCount = todayNotifications.count {
        it.status == "UNREAD" && it.type in setOf("PARENT_CALL", "EXTRA_TIME_REQUEST", "PARENT_MONEY_REQUEST")
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Card 5: 최근 활동 알림 (Photo 2)
        HcCard {
            Text(
                text = "최근 활동 알림",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = HcNavy
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("아이 요청", "학습 및 보상 내역", "기타 활동 알림").forEach { category ->
                    OutlinedButton(
                        onClick = { selectedActivityCategory = category },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor =
                            if (category == "아이 요청" && pendingRequestCount > 0) HcSuccessBg else Color.Transparent),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp)
                    ) { Text(category, style = MaterialTheme.typography.labelSmall,
                        color = if (category == "아이 요청" && pendingRequestCount > 0) HcSuccessGreen else HcNavy,
                        maxLines = 2) }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (todayNotifications.isEmpty()) {
                Text(
                    text = "최근 기록된 알림이 없습니다.",
                    style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    todayNotifications.take(3).forEach { item ->
                        Column {
                            Text(
                                text = item.message,
                                style = MaterialTheme.typography.bodyMedium.copy(color = HcTextPrimary)
                            )
                            Text(
                                text = "${item.type} · ${formatTimestampKorean(item.createdAt)}",
                                style = MaterialTheme.typography.labelSmall.copy(color = HcTextSecondary)
                            )
                        }
                    }
                }
            }
        }
        // Card 2: 오늘 사용 시간 현황 (Photo 1)
        HcCard {
            Text(
                text = "오늘 사용 시간 현황",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = HcNavy
                )
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UsageProgressRing(
                    usedMinutes = state.totalUsageMinutesToday,
                    limitMinutes = state.effectiveDailyLimitMinutes
                )
                Spacer(modifier = Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (state.hasUsageStatsAccess) {
                            "남은 시간: ${formatMinutesKorean(state.remainingMinutesToday)}"
                        } else {
                            "남은 시간: 확인 필요"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (state.hasUsageStatsAccess) HcPrimaryBlue else HcAmber,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.testTag("dashboard_remaining_time_text")
                    )
                    Text(
                        text = "기본 허용 ${formatMinutesKorean(state.effectiveDailyTotalLimitMinutes)} · 사용 ${formatMinutesKorean(state.totalUsageMinutesToday)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = HcTextPrimary)
                    )
                    Text(
                        text = "학습 보상 ${state.gameTimeSummary.learningRewardGameMinutesToday}분 · 심부름 쿠폰 ${state.gameTimeSummary.redeemedErrandCouponMinutesToday}분 · 부모 추가 ${state.gameTimeSummary.parentExtraApprovedMinutesToday}분",
                        style = MaterialTheme.typography.bodySmall.copy(color = HcTextPrimary)
                    )
                    Text(
                        text = "마지막 동기화: ${formatTimestampKorean(state.config.lastSyncTimestamp)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                    )
                    if (!state.hasUsageStatsAccess) {
                        Text(
                            text = "사용량 확인 필요 · 앱 사용 정보 접근 권한을 허용해 주세요",
                            style = MaterialTheme.typography.labelSmall.copy(color = HcAmber),
                            modifier = Modifier.testTag("dashboard_usage_permission_notice")
                        )
                    }
                }
            }
        }

        // Card 3: 학습 문제 & 보상 관리 (Merged Project 2 Entry)
        HcCard(
            containerColor = TangerineSoft.copy(alpha = 0.55f),
            borderColor = TangerinePrimary.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(TangerinePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = "학습 문제 관리",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "학습 문제 · 보상 관리",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = HcNavy
                            )
                        )
                        Text(
                            text = "${if (state.config.learningActivityEnabled) "학습 ON" else "학습 OFF"} · 남은 보상 ${state.gameTimeSummary.remainingLearningRewardCountToday}/${state.gameTimeSummary.dailyLearningRewardMaxCount}회",
                            style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                        )
                    }
                }
                Button(
                    onClick = onOpenQuizManager,
                    modifier = Modifier
                        .width(116.dp)
                        .height(48.dp)
                        .testTag("dashboard_open_quiz_manage_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TangerinePrimary)
                ) {
                    Text("문제 출제")
                }
            }
        }

        // Card 3-B: 참 잘했어요 · 심부름 보상 관리
        HcCard(
            containerColor = HcSuccessBg,
            borderColor = HcSuccessGreen.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(HcSuccessGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = "참 잘했어요 관리",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "참 잘했어요 · 심부름 보상",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = HcNavy
                            )
                        )
                        Text(
                            text = "심부름 ${state.errands.size}개 · 쿠폰 ${state.errandCoupons.size}장 · 적립금 ${state.totalMoneyWon}원",
                            style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                        )
                    }
                }
                Button(
                    onClick = onOpenErrandManager,
                    modifier = Modifier
                        .width(116.dp)
                        .height(48.dp)
                        .testTag("dashboard_open_errand_manage_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcSuccessGreen)
                ) {
                    Text("심부름 관리")
                }
            }
        }

        // Card 3-C: 독서 음성 미션 · 자녀 목소리 인증
        HcCard(
            containerColor = HcLightBlue,
            borderColor = HcPrimaryBlue.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(HcPrimaryBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = "독서 음성 미션 관리",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        val pendingReadingCount = state.readingSubmissions.count {
                            com.example.data.model.ReadingAnalysisStatus.fromRaw(it.analysisStatus) ==
                                com.example.data.model.ReadingAnalysisStatus.PENDING_REVIEW
                        }
                        Text(
                            text = "독서 음성 미션 · 부모 직접 확인",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = HcNavy
                            )
                        )
                        Text(
                            text = "확인 대기 ${pendingReadingCount}건 · 활성 미션 ${state.activeReadingMissions.size}개",
                            style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                        )
                    }
                }
                Button(
                    onClick = onOpenReadingMissionManager,
                    modifier = Modifier
                        .width(116.dp)
                        .height(48.dp)
                        .testTag("dashboard_open_reading_mission_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcPrimaryBlue)
                ) {
                    Text("독서 미션")
                }
            }
        }

        HcCard {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()) {
                Text("문제 출제", style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold, color = HcNavy))
                Button(onClick = onOpenQuizManager) { Text("문제 은행·출제·미리보기") }
            }
        }

        // Card 4: 설치된 앱 요약 (Photo 2)
        HcCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "설치된 앱 (${state.appPolicies.size})",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = HcNavy
                    )
                )
                TextButton(
                    onClick = onGoToAppLimits,
                    modifier = Modifier.testTag("dashboard_all_apps_button")
                ) {
                    Text("전체 설정", color = HcPrimaryBlue)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "앱 제한 전체 보기",
                        tint = HcPrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (state.appPolicies.isEmpty()) {
                Text(
                    text = "감지된 설치 앱이 없습니다.",
                    style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.appPolicies.take(4).forEach { policy ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bmp = state.appIcons[policy.packageName]
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HcLightBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = policy.appName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(38.dp)
                                    )
                                } else {
                                    Icon(Icons.Filled.Android, contentDescription = policy.appName, tint = HcPrimaryBlue)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = policy.appName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                val usedPart = if (state.hasUsageStatsAccess) "사용 ${policy.usageSinceResetSeconds(state.logicalDateKey) / 60L}분" else "사용 확인 필요"
                                val limitPart = if (policy.dailyLimitMinutes <= 0) "제한 없음" else "제한 ${policy.dailyLimitMinutes}분"
                                Text(
                                    text = "$usedPart · $limitPart",
                                    style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                                )
                            }
                            StatusPill(
                                text = if (policy.isAllowed) "허용" else "차단",
                                textColor = if (policy.isAllowed) HcSuccessGreen else HcWarningRed,
                                backgroundColor = if (policy.isAllowed) HcSuccessBg else HcWarningBg
                            )
                        }
                    }
                }
            }
        }

        DeviceRuntimeStatusCard(
            state = state,
            onOpenWizard = onOpenWizard,
            onOpenVoiceTab = onOpenVoiceTab,
            onOpenScreenCaptureTab = onOpenScreenCaptureTab,
            onSyncPendingLocations = onSyncPendingLocations
        )

        // Card 1: 가족 계정 및 기기 연결 (Photo 1)
        HcCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "가족 계정 및 기기 연결",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = HcNavy
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "기기명: ${state.config.deviceName} · 연결코드: ${state.config.pairingCode.ifBlank { "생성중" }}",
                        style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                    )
                }
                StatusPill(
                    text = if (state.config.isPaired) "연결됨" else "미연결",
                    textColor = if (state.config.isPaired) HcSuccessGreen else HcAmber,
                    backgroundColor = if (state.config.isPaired) HcSuccessBg else HcAmberBg
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = familyNameInput,
                    onValueChange = { familyNameInput = it },
                    label = { Text("가족 이름") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_family_name_input")
                )
                OutlinedTextField(
                    value = childNameInput,
                    onValueChange = { childNameInput = it },
                    label = { Text("자녀 이름") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_child_name_input")
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = { onPairDevice(familyNameInput, childNameInput) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("dashboard_pair_device_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HcPrimaryBlue)
            ) {
                Icon(Icons.Filled.Link, contentDescription = "기기 연결", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (state.config.isPaired) "기기 연결 정보 갱신" else "가족 기기 연결")
            }
            if (state.config.isPaired) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onUnlinkDevice,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("기기 연결 해제", color = HcTextSecondary)
                }
            }
        }

        selectedActivityCategory?.let { category ->
            val matching = todayNotifications.filter { notice ->
                val kind = notice.type.uppercase()
                when (category) {
                    "아이 요청" -> "REQUEST" in kind
                    "학습 및 보상 내역" -> listOf("QUIZ", "REWARD", "COUPON", "ERRAND", "READING").any { it in kind }
                    else -> "REQUEST" !in kind && listOf("QUIZ", "REWARD", "COUPON", "ERRAND", "READING").none { it in kind }
                }
            }.sortedByDescending { it.createdAt }
            AlertDialog(
                onDismissRequest = { selectedActivityCategory = null },
                title = { Text(category) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        if (matching.isEmpty()) Text("해당 활동 내역이 없습니다.")
                        if (category == "학습 및 보상 내역") {
                            Text("오늘 사용시간 ${state.totalUsageMinutesToday}분 · 보유 쿠폰 ${state.errandCoupons.size}장")
                            Text("학습 보상 ${state.gameTimeSummary.learningRewardGameMinutesToday}분 · " +
                                "부모 추가 ${state.gameTimeSummary.parentExtraApprovedMinutesToday}분")
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        }
                        matching.forEach { item ->
                            Text(item.message, style = MaterialTheme.typography.bodyMedium)
                            Text(formatTimestampKorean(item.createdAt), style = MaterialTheme.typography.labelSmall)
                            if (category == "아이 요청" && item.status == "UNREAD" &&
                                item.type in listOf("PARENT_CALL", "EXTRA_TIME_REQUEST", "PARENT_MONEY_REQUEST")) {
                                var proposed by remember(item.id) { mutableIntStateOf(
                                    if (item.type == "PARENT_MONEY_REQUEST") item.requestedMinutes.coerceIn(1000,10000)
                                    else item.requestedMinutes.coerceIn(10,360)) }
                                val isMoney = item.type == "PARENT_MONEY_REQUEST"
                                val step = if (isMoney) 1000 else 5
                                val min = if (isMoney) 1000 else 1
                                val max = if (isMoney) 10000 else 360
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("제안 ${proposed}${if (isMoney) "원" else "분"}", modifier = Modifier.weight(1f))
                                    OutlinedButton(onClick = { proposed = (proposed - step).coerceAtLeast(min) }) { Text("−") }
                                    OutlinedButton(onClick = { proposed = (proposed + step).coerceAtMost(max) }) { Text("+") }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onRespondAlertWithMinutes(item, false, 0) }) { Text("거절") }
                                    TextButton(onClick = { onOfferCounteroffer(item.id, proposed) }) { Text("다시 제안") }
                                    TextButton(onClick = { onRespondAlertWithMinutes(item, true, item.requestedMinutes.takeIf { it > 0 } ?: proposed) }) { Text("승인") }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { selectedActivityCategory = null }) { Text("닫기") } }
            )
        }
    }
}

@Composable
fun LocationTabContent(
    state: HappyChildrenUiState,
    onUpdateLocationSettings: (Boolean, Int) -> Unit,
    onUpdateGpsIntervals: (Int, Int, Int, Float) -> Unit = { _, _, _, _ -> },
    onRefreshLocation: () -> Unit,
    onSyncPendingLocations: () -> Unit = {},
    onRefreshPermissions: () -> Unit = {},
    onReconnectLocation: () -> Unit = onRefreshLocation
) {
    InteractiveLocationTabContent(
        state = state,
        onUpdateLocationSettings = onUpdateLocationSettings,
                                    onUpdateGpsIntervals = onUpdateGpsIntervals,
        onRefreshLocation = onRefreshLocation,
        onSyncPendingLocations = onSyncPendingLocations,
        onRefreshPermissions = onRefreshPermissions,
        onReconnectLocation = onReconnectLocation
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppLimitsTabContent(
    state: HappyChildrenUiState,
    onUpdatePolicy: (AppPolicyEntity) -> Unit,
    onUpdateAllAppsAllowed: (Set<String>?, Boolean) -> Unit = { _, _ -> },
    onUpdateAllAppsManaged: (Set<String>?, Boolean) -> Unit = { _, _ -> },
    onGrantAppExtraTime: (String, Int) -> Unit = { _, _ -> },
    onResetAndLockApp: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val todayKey = state.logicalDateKey
    var editingPolicy by remember { mutableStateOf<AppPolicyEntity?>(null) }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, ALLOWED, BLOCKED
    var searchQuery by remember { mutableStateOf("") }
    val gameSummary = state.gameTimeSummary

    val liveEvaluations = remember(
        state.appPolicies,
        state.monitorStatus.perAppUsedSeconds,
        state.totalManagedUsedSecondsToday,
        state.effectiveDailyTotalLimitMinutes,
        state.gameTimeSummary,
        state.hasUsageStatsAccess,
        todayKey
    ) {
        val perAppSec = state.appPolicies.associate { p ->
            p.packageName to maxOf(
                p.effectiveTodayUsageSeconds(),
                state.monitorStatus.perAppUsedSeconds[p.packageName] ?: 0L
            )
        }
        val totalGameSec = maxOf(
            gameSummary.usedGameMinutesToday * 60L,
            state.appPolicies.filter { it.isGameApp }.sumOf { perAppSec[it.packageName] ?: 0L }
        )
        AppUsageLimitEvaluator.evaluateAllPolicies(
            policies = state.appPolicies,
            perAppUsedSeconds = perAppSec,
            totalGameUsedSeconds = totalGameSec,
            gameSummary = gameSummary,
            todayDateKey = todayKey,
            nowWallMs = System.currentTimeMillis(),
            hcPackageName = context.packageName,
            hasUsageStatsPermission = state.hasUsageStatsAccess,
            totalManagedUsedSeconds = if (state.hasUsageStatsAccess) state.totalManagedUsedSecondsToday else null,
            dailyTotalLimitMinutes = state.effectiveDailyTotalLimitMinutes
        )
    }

    val normalizedQuery = searchQuery.trim()
    val filteredPolicies = remember(state.appPolicies, liveEvaluations, filterMode, normalizedQuery) {
        state.appPolicies.filter { policy ->
            val eval = liveEvaluations[policy.packageName]
            val matchesFilter = when (filterMode) {
                "ALLOWED" -> policy.isAllowed && eval != null && !eval.isBlocked && eval.reason != AppBlockReason.PERMISSION_MISSING
                "BLOCKED" -> !policy.isAllowed || eval?.isBlocked == true
                else -> true
            }
            val matchesSearch = normalizedQuery.isBlank() ||
                policy.appName.contains(normalizedQuery, ignoreCase = true) ||
                policy.packageName.contains(normalizedQuery, ignoreCase = true)
            matchesFilter && matchesSearch
        }.sortedWith(compareBy<AppPolicyEntity> { policy ->
            val evaluation = liveEvaluations[policy.packageName]
            when {
                !policy.isAllowed -> 3
                evaluation?.isBlocked == true -> 2
                evaluation == null || evaluation.reason == AppBlockReason.PERMISSION_MISSING -> 1
                else -> 0
            }
        }.thenBy { it.sortOrder }.thenBy { it.packageName })
    }

    val otherAllowedApps = remember(state.appPolicies) {
        state.appPolicies.filter { it.isAllowed }
    }
    val otherLimitedApps = remember(otherAllowedApps) {
        otherAllowedApps.filter { it.dailyLimitMinutes > 0 }
    }
    val otherUnlimitedCount = remember(otherAllowedApps) {
        otherAllowedApps.count { it.dailyLimitMinutes <= 0 }
    }
    val otherRemainingSumMinutes = remember(otherLimitedApps, todayKey) {
        otherLimitedApps.sumOf {
            val eff = it.effectiveDailyLimitMinutes(todayKey)
            (eff - (it.usageSinceResetSeconds(todayKey) / 60L).toInt()).coerceAtLeast(0)
        }
    }
    val bulkTargetPackages: Set<String>? = if (normalizedQuery.isBlank() && filterMode == "ALL") {
        null
    } else {
        filteredPolicies.map { it.packageName }.toSet()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. 앱 검색 바 (최상단)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("앱 이름 또는 패키지 검색") },
            placeholder = { Text("예: 유튜브, 카카오톡, 게임 이름") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "앱 검색", tint = HcPrimaryBlue) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("app_search_clear_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "검색어 지우기")
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_search_input")
        )

        // 1-A. 하루 전체 허용시간 · 가로형 누적 막대 차트
        DailyAllowanceStackedBarChart(state = state)

        // 1-B. 실시간 사용시간 감시·차단 엔진 상태 카드
        val monitor = state.monitorStatus
        val hasOverlay = PermissionManager.canDrawOverlays(context)
        val canEnforceRealBlock = state.hasUsageStatsAccess && (state.isDeviceOwner || hasOverlay)
        HcCard(
            modifier = Modifier.testTag("app_limits_engine_status_card"),
            containerColor = if (canEnforceRealBlock) HcSuccessBg else HcAmberBg,
            borderColor = if (canEnforceRealBlock) HcSuccessGreen.copy(alpha = 0.35f) else HcAmber.copy(alpha = 0.4f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "실시간 사용시간 감시 · 차단 엔진",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = HcNavy),
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = if (monitor.isServiceRunning) "감시 실행 중" else "대기 중",
                    textColor = if (monitor.isServiceRunning) HcSuccessGreen else HcAmber,
                    backgroundColor = Color.White
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = monitor.enforcementCapabilityKo,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, color = HcNavy)
            )
            Text(
                text = "최근 상태: ${monitor.lastEnforcementSummaryKo} · 차단 대상 ${monitor.blockedPackages.size}개",
                style = MaterialTheme.typography.labelSmall.copy(color = HcTextSecondary)
            )
            if (!state.isIgnoringBatteryOptimizations) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { PermissionManager.openBatteryOptimizationSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("app_limits_battery_opt_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("배터리 최적화 해제 설정 (백그라운드 차단 유지)")
                }
            }
        }

        // 2. 오늘 전체 사용시간 요약 카드
        HcCard(
            modifier = Modifier.testTag("app_limits_total_usage_card"),
            containerColor = Color.White,
            borderColor = HcSurfaceBorder
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "오늘 전체 사용시간",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = HcNavy)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.hasUsageStatsAccess) {
                            "일일 목표 ${formatMinutesKorean(state.effectiveDailyLimitMinutes)} · 남은 시간 ${formatMinutesKorean(state.remainingMinutesToday)}"
                        } else {
                            "앱 사용 정보 접근 권한 허용 후 실제 사용시간이 집계됩니다."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                    )
                }
                StatusPill(
                    text = if (state.hasUsageStatsAccess) formatMinutesKorean(state.totalUsageMinutesToday) else "확인 필요",
                    textColor = if (state.hasUsageStatsAccess) HcPrimaryBlue else HcAmber,
                    backgroundColor = if (state.hasUsageStatsAccess) HcLightBlue else HcAmberBg
                )
            }
        }

        // 4. 기타 관리 앱 남은 시간 요약 카드
        HcCard(
            modifier = Modifier.testTag("app_limits_other_apps_card"),
            containerColor = HcLightBlue,
            borderColor = Color(0xFFD2E3FA)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "기타 관리 앱 남은 시간",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = HcNavy)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "허용된 일반 앱 ${otherAllowedApps.size}개 (시간 제한 ${otherLimitedApps.size}개 · 제한 없음 ${otherUnlimitedCount}개)",
                        style = MaterialTheme.typography.bodySmall.copy(color = HcTextPrimary)
                    )
                }
                StatusPill(
                    text = when {
                        !state.hasUsageStatsAccess -> "확인 필요"
                        otherLimitedApps.isEmpty() && otherUnlimitedCount > 0 -> "제한 없음"
                        otherAllowedApps.isEmpty() -> "허용 앱 없음"
                        else -> "남음 ${formatMinutesKorean(otherRemainingSumMinutes)}"
                    },
                    textColor = if (state.hasUsageStatsAccess) HcNavy else HcAmber,
                    backgroundColor = Color.White
                )
            }
        }

        // 5. 전체 앱 허용 일괄 켜기 / 끄기 카드 (허용 여부만 변경, 시간 제한·사용량·게임 분류 유지)
        HcCard(modifier = Modifier.testTag("app_limits_bulk_toggle_card")) {
            val targetScopeLabel = if (bulkTargetPackages == null) {
                "전체 앱 (${state.appPolicies.size}개)"
            } else {
                "현재 표시된 앱 (${filteredPolicies.size}개)"
            }
            Text(
                text = "홈 아이콘 표시 일괄 관리 · $targetScopeLabel",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = HcNavy)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "숨기기/보이기는 자녀 홈 아이콘의 표시만 변경합니다. 시간 제한과 사용 기록은 그대로 유지됩니다.",
                style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onUpdateAllAppsAllowed(bulkTargetPackages, true) },
                    enabled = filteredPolicies.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bulk_allow_all_on_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcPrimaryBlue)
                ) {
                    Text("전체 보이기")
                }
                OutlinedButton(
                    onClick = { onUpdateAllAppsAllowed(bulkTargetPackages, false) },
                    enabled = filteredPolicies.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bulk_allow_all_off_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("전체 숨기기", color = HcWarningRed)
                }
            }
        }

        // 5-2. 앱 관리(시간·차단 감시) 일괄 켜기 / 끄기 카드
        HcCard(modifier = Modifier.testTag("app_limits_bulk_managed_card")) {
            val targetScopeLabel = if (bulkTargetPackages == null) {
                "전체 앱 (${state.appPolicies.size}개)"
            } else {
                "현재 표시된 앱 (${filteredPolicies.size}개)"
            }
            val managedCount = filteredPolicies.count { it.isManaged }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "시간 제한 적용 일괄 설정 · $targetScopeLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = HcNavy),
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = "관리 중 ${managedCount}/${filteredPolicies.size}",
                    textColor = HcSuccessGreen,
                    backgroundColor = HcSuccessBg
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "시간 제한·차단 감시 적용 여부만 일괄 변경합니다. 필수 안전 앱과 Android 설정 앱은 전체 켜기에서도 자동 보호됩니다.",
                style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onUpdateAllAppsManaged(bulkTargetPackages, true) },
                    enabled = filteredPolicies.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bulk_managed_all_on_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcSuccessGreen)
                ) {
                    Text("관리 전체 켜기")
                }
                OutlinedButton(
                    onClick = { onUpdateAllAppsManaged(bulkTargetPackages, false) },
                    enabled = filteredPolicies.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bulk_managed_all_off_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("관리 전체 끄기", color = HcTextSecondary)
                }
            }
        }

        // 6. 필터 칩 및 개별 앱 목록
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ALL" to "전체", "ALLOWED" to "사용 가능", "BLOCKED" to "제한·숨김").forEach { (key, label) ->
                FilterChip(
                    selected = filterMode == key,
                    onClick = { filterMode = key },
                    label = { Text(label) },
                    modifier = Modifier.testTag("app_filter_${key.lowercase()}")
                )
            }
        }

        if (filteredPolicies.isEmpty()) {
            HcCard {
                Text(
                    text = "검색 조건에 맞는 앱이 없습니다",
                    style = MaterialTheme.typography.bodyMedium.copy(color = HcTextSecondary),
                    modifier = Modifier.testTag("app_search_empty_text")
                )
            }
        }

        filteredPolicies.forEach { policy ->
            val eval = liveEvaluations[policy.packageName]
            val effectiveLimit = policy.effectiveDailyLimitMinutes(todayKey)
            val extraToday = policy.effectiveExtraMinutesForDate(todayKey)
            val usedLabel = if (state.hasUsageStatsAccess) {
                AppUsageLimitEvaluator.formatDurationKorean(eval?.usedSeconds ?: policy.usageSinceResetSeconds(todayKey))
            } else {
                "권한 확인 필요"
            }
            val limitLabel = when {
                policy.isResetLocked -> "0분(리셋 잠금)"
                policy.postResetMode -> "${policy.resetGrantedMinutes}분(리셋 후 지급)"
                effectiveLimit <= 0 -> "제한 없음"
                extraToday > 0 -> "${effectiveLimit}분(추가+${extraToday}분)"
                else -> "${effectiveLimit}분"
            }
            val remainingLabel = when {
                !policy.isManaged -> "관리 꺼짐"
                policy.isResetLocked -> "0분 남음"
                !policy.isAllowed -> "홈에서 숨김"
                !state.hasUsageStatsAccess -> "권한 확인 필요"
                eval?.isBlocked == true -> eval.statusBadgeKo
                else -> AppUsageLimitEvaluator.formatRemainingKorean(eval?.remainingSeconds)
            }
            val badgeText = when {
                policy.lastEnforcementFailed && eval?.isBlocked == true -> AppBlockReason.ENFORCEMENT_FAILED.shortBadgeKo
                eval != null -> eval.statusBadgeKo
                else -> AppBlockReason.NONE.shortBadgeKo
            }
            val (badgeColor, badgeBg) = when (eval?.reason) {
                AppBlockReason.NONE -> HcSuccessGreen to HcSuccessBg
                AppBlockReason.MANAGEMENT_DISABLED -> HcTextSecondary to Color(0xFFF1F5F9)
                AppBlockReason.PERMISSION_MISSING -> HcAmber to HcAmberBg
                null -> HcSuccessGreen to HcSuccessBg
                else -> HcWarningRed to HcWarningBg
            }

            HcCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingPolicy = policy }
                    .testTag("app_limit_row_${policy.packageName}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bmp = state.appIcons[policy.packageName]
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(HcLightBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = policy.appName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(42.dp)
                            )
                        } else {
                            Icon(Icons.Filled.Android, contentDescription = policy.appName, tint = HcPrimaryBlue)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = policy.appName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = HcTextPrimary
                                )
                            )
                            StatusPill(
                                text = badgeText,
                                textColor = badgeColor,
                                backgroundColor = badgeBg,
                                modifier = Modifier.testTag("app_limit_status_badge_${policy.packageName}")
                            )
                        }
                        Text(
                            text = "사용 $usedLabel · 허용 $limitLabel · $remainingLabel",
                            style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
                        )
                        val dayRuleText = when {
                            policy.weekdayAllowed && policy.weekendAllowed -> "평일·주말 허용"
                            policy.weekdayAllowed -> "평일만 허용"
                            policy.weekendAllowed -> "주말만 허용"
                            else -> "요일 전체 제한"
                        }
                        Text(
                            text = "${formatHourRangeKorean(policy.allowedStartHour, policy.allowedEndHour)} · $dayRuleText · 탭하여 세부 설정",
                            style = MaterialTheme.typography.labelSmall.copy(color = HcTextSecondary)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { onUpdatePolicy(policy.copy(isAllowed = !policy.isAllowed)) },
                        modifier = Modifier.testTag("app_limit_switch_${policy.packageName}")
                    ) { Text(if (policy.isAllowed) "어플이 보임" else "어플이 안 보임") }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (!policy.isManaged) "24시간 사용 가능" else "부모가 설정한 시간 내 사용 가능",
                        style = MaterialTheme.typography.labelMedium.copy(color = HcTextSecondary)
                    )
                    Switch(
                        checked = !policy.isManaged,
                        onCheckedChange = { use24Hours ->
                            onUpdatePolicy(policy.copy(isManaged = !use24Hours, isAllowed = if (use24Hours) true else policy.isAllowed))
                        },
                        modifier = Modifier.testTag("app_managed_switch_${policy.packageName}"),
                        colors = SwitchDefaults.colors(checkedTrackColor = HcNavy)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { editingPolicy = policy },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("app_edit_time_${policy.packageName}"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("시간 · 문제 수 세부 수정", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    editingPolicy?.let { selected ->
        val latestTarget = state.appPolicies.firstOrNull { it.packageName == selected.packageName } ?: selected
        val latestEval = liveEvaluations[latestTarget.packageName]
            ?: AppUsageLimitEvaluator.evaluateAppAccess(
                policy = latestTarget,
                appUsedSeconds = if (state.hasUsageStatsAccess) latestTarget.effectiveTodayUsageSeconds() else null,
                totalGameUsedSeconds = if (state.hasUsageStatsAccess) gameSummary.usedGameMinutesToday * 60L else null,
                gameSummary = gameSummary,
                todayDateKey = todayKey,
                nowWallMs = System.currentTimeMillis(),
                hcPackageName = context.packageName,
                hasUsageStatsPermission = state.hasUsageStatsAccess,
                totalManagedUsedSeconds = if (state.hasUsageStatsAccess) state.totalManagedUsedSecondsToday else null,
                dailyTotalLimitMinutes = state.effectiveDailyTotalLimitMinutes
            )

        AppDetailRestrictionDialog(
            target = latestTarget,
            iconBitmap = state.appIcons[latestTarget.packageName],
            evaluation = latestEval,
            hasUsageStatsAccess = state.hasUsageStatsAccess,
            todayDateKey = todayKey,
            dailyTotalLimitMinutes = state.effectiveDailyTotalLimitMinutes,
            otherAppAllocations = state.appPolicies
                .filter { it.packageName != latestTarget.packageName && it.isManaged && it.dailyLimitMinutes > 0 }
                .map { it.appName to it.dailyLimitMinutes },
            onSavePolicy = { updated ->
                // Only a committed change to the per-app time triggers visibility and timed mode.
                val timeWasChanged = updated.dailyLimitMinutes != latestTarget.dailyLimitMinutes
                val withAutomaticVisibility = if (timeWasChanged && updated.dailyLimitMinutes > 0) {
                    updated.copy(isAllowed = true, isManaged = true)
                } else updated
                onUpdatePolicy(withAutomaticVisibility)
            },
            onResetAndLockApp = onResetAndLockApp,
            onGrantExtraTime = onGrantAppExtraTime,
            onDismiss = { editingPolicy = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTabContent(
    state: HappyChildrenUiState,
    onSavePolicySettings: (String, ChildAgeGroup, Int, Int, Int, Boolean, Int, Int, Boolean, Int, Int, Boolean, Int, Boolean) -> Unit,
    onUpdateGpsIntervals: (Int, Int, Int, Float) -> Unit = { _, _, _, _ -> },
    onSaveDailyTotalRules: (Int, Int, Int, PerAppExtraTimeMode, Int, Int, Int, Int, Int, Boolean, Int, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onOpenWallpaperEditor: (String) -> Unit = {},
    onSelectSavedWallpaper: (String) -> Unit = {},
    onDeleteSavedWallpaper: (String) -> Unit = {},
    onRestoreDefaultWallpaper: () -> Unit = {},
    onSaveSupabaseConfig: (String, String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRefreshSystemStates: () -> Unit = {},
    onOpenQuizManager: () -> Unit,
    onOpenErrandManager: () -> Unit = {},
    onOpenReadingMissionManager: () -> Unit = {},
    onOpenAdminWizard: () -> Unit = {},
    onOpenPermissionSetup: () -> Unit = {},
    onVerifyPin: suspend (String) -> PinVerifyOutcome,
    onSetupPin: suspend (String) -> Unit,
    onRemoveProtectionAfterPin: suspend (Activity?, Boolean) -> ProtectionRemovalResult,
    onDeleteAllData: () -> Unit,
    onSaveScreensaverSettings: (Boolean, Int, Boolean, String, String) -> Unit = { _, _, _, _, _ -> },
    onSetScreensaverPin: (String) -> Unit = {},
    onClearScreensaverPin: () -> Unit = {},
    onPickScreensaverWallpaper: (Uri) -> Unit = {},
    onDeleteScreensaverWallpaper: () -> Unit = {},
    onOpenScreensaverPreview: () -> Unit = {},
    onOpenErrorLogs: () -> Unit = {},
    onSyncPendingLocations: () -> Unit = {}
) {
    val cfg = state.config
    var childName by remember(cfg.childName) { mutableStateOf(cfg.childName) }
    var ageGroup by remember(cfg.childAgeGroup) { mutableStateOf(cfg.childAgeGroup) }
    var weekdayLimit by remember(cfg.weekdayLimitMinutes) { mutableIntStateOf(cfg.weekdayLimitMinutes) }
    var weekendLimit by remember(cfg.weekendLimitMinutes) { mutableIntStateOf(cfg.weekendLimitMinutes) }
    var dailyGameLimit by remember(cfg.dailyGameLimitMinutes) { mutableIntStateOf(cfg.dailyGameLimitMinutes) }
    var bedtimeEnabled by remember(cfg.bedtimeEnabled) { mutableStateOf(cfg.bedtimeEnabled) }
    var bedtimeStart by remember(cfg.bedtimeStartHour) { mutableIntStateOf(cfg.bedtimeStartHour) }
    var bedtimeEnd by remember(cfg.bedtimeEndHour) { mutableIntStateOf(cfg.bedtimeEndHour) }
    var studyEnabled by remember(cfg.studyModeEnabled) { mutableStateOf(cfg.studyModeEnabled) }
    var studyStart by remember(cfg.studyStartHour) { mutableIntStateOf(cfg.studyStartHour) }
    var studyEnd by remember(cfg.studyEndHour) { mutableIntStateOf(cfg.studyEndHour) }
    var learningEnabled by remember(cfg.learningActivityEnabled) { mutableStateOf(cfg.learningActivityEnabled) }
    var learningBonus by remember(cfg.learningBonusMinutes) { mutableIntStateOf(cfg.learningBonusMinutes) }
    var allowChildWallpaper by remember(cfg.allowChildWallpaperChange) { mutableStateOf(cfg.allowChildWallpaperChange) }

    var supabaseUrl by remember(cfg.supabaseUrlOverride) { mutableStateOf(cfg.supabaseUrlOverride) }
    var supabaseAnonKey by remember(cfg.supabaseAnonKeyOverride) { mutableStateOf(cfg.supabaseAnonKeyOverride) }
    var confirmResetDialog by remember { mutableStateOf(false) }
    var showLockTaskGuide by remember { mutableStateOf(false) }
    var showAppUsageGuide by remember { mutableStateOf(false) }


    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Card 1: 자녀 프로필 및 연령대 (Photo 5)
        HcCard {
            Text(
                text = "자녀 프로필 및 연령대",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = HcNavy)
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = childName,
                onValueChange = { childName = it },
                label = { Text("자녀 이름") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_child_name_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChildAgeGroup.entries.forEach { group ->
                    FilterChip(
                        selected = ageGroup == group,
                        onClick = { ageGroup = group },
                        label = { Text(group.label) },
                        modifier = Modifier.testTag("settings_age_${group.name.lowercase()}")
                    )
                }
            }
        }

        // Card 1-B: 하루 전체 허용시간 · 초기화 시간 · 보상 규칙 설정
        DailyTotalAndRewardRulesCard(
            state = state,
            onSaveDailyTotalRules = onSaveDailyTotalRules
        )

        // A18/A19: child profile and daily rules remain the first two settings cards.
        LocationSyncSettingsCard(state, onSyncPendingLocations)
        ParentGpsSettingsCard(state, onUpdateGpsIntervals)

        // Card 1-C: 배경화면 갤러리 관리 (사진 추가 · 선택 · 적용 · 삭제)
        SavedWallpaperGalleryCard(
            savedWallpapers = state.config.savedWallpapers,
            activeWallpaperPath = state.config.wallpaper.customWallpaperPath,
            onOpenWallpaperEditor = onOpenWallpaperEditor,
            onSelectSavedWallpaper = onSelectSavedWallpaper,
            onDeleteSavedWallpaper = onDeleteSavedWallpaper,
            onRestoreDefaultWallpaper = onRestoreDefaultWallpaper
        )

        // Card 1-D: 해피칠드런 전용 화면 보호기 설정
        ParentScreensaverSettingsCard(
            config = state.config.screensaver,
            installedApps = state.appPolicies,
            onSaveSettings = onSaveScreensaverSettings,
            onSetPin = onSetScreensaverPin,
            onClearPin = onClearScreensaverPin,
            onPickWallpaperUri = onPickScreensaverWallpaper,
            onDeleteWallpaper = onDeleteScreensaverWallpaper,
            onPreviewScreensaver = onOpenScreensaverPreview
        )

        // v1.1.3: removed game-only budget selector; keep the existing weekday/weekend
        // allowances, sleep and study rules without changing original configuration data.
        HcCard {
            Text("하루 전체 사용 시간 · 총 일정", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = HcNavy))
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HcSurfaceBorder)
            Text("평일 일일 총 제한: ${formatMinutesKorean(weekdayLimit)}")
            Slider(
                value = weekdayLimit.toFloat(),
                onValueChange = { weekdayLimit = (it.toInt() / 15) * 15 },
                valueRange = 30f..480f
            )
            Text("주말 일일 총 제한: ${formatMinutesKorean(weekendLimit)}")
            Slider(
                value = weekendLimit.toFloat(),
                onValueChange = { weekendLimit = (it.toInt() / 15) * 15 },
                valueRange = 30f..480f
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HcSurfaceBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("취침 시간 제한 (${bedtimeStart}시~${bedtimeEnd}시)")
                Switch(
                    checked = bedtimeEnabled,
                    onCheckedChange = { bedtimeEnabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = HcPrimaryBlue)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("공부 시간 모드 (${studyStart}시~${studyEnd}시)")
                Switch(
                    checked = studyEnabled,
                    onCheckedChange = { studyEnabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = HcPrimaryBlue)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("학습 기능 켜기/끄기 (+${state.config.quizRules.learningRewardGameMinutes}분)")
                Switch(
                    checked = learningEnabled,
                    onCheckedChange = { learningEnabled = it },
                    modifier = Modifier.testTag("settings_learning_enabled_switch"),
                    colors = SwitchDefaults.colors(checkedTrackColor = HcPrimaryBlue)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("자녀 홈 배경화면 직접 꾸미기 허용")
                Switch(
                    checked = allowChildWallpaper,
                    onCheckedChange = { allowChildWallpaper = it },
                    modifier = Modifier.testTag("settings_allow_wallpaper_switch"),
                    colors = SwitchDefaults.colors(checkedTrackColor = HcPrimaryBlue)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenQuizManager,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_open_quiz_manage_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.School, contentDescription = "학습 문제 관리")
                Spacer(modifier = Modifier.width(8.dp))
                Text("학습 문제 출제 · 문제 은행 · 보상 내역 관리")
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenErrandManager,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_open_errand_manage_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = "심부름 관리")
                Spacer(modifier = Modifier.width(8.dp))
                Text("참 잘했어요 · 심부름 · 쿠폰 · 용돈 장부 관리")
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenReadingMissionManager,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_open_reading_mission_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.MenuBook, contentDescription = "독서 음성 미션 관리")
                Spacer(modifier = Modifier.width(8.dp))
                Text("독서 음성 미션 · 부모 직접 확인 관리")
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onSavePolicySettings(
                        childName,
                        ageGroup,
                        weekdayLimit,
                        weekendLimit,
                        dailyGameLimit,
                        bedtimeEnabled,
                        bedtimeStart,
                        bedtimeEnd,
                        studyEnabled,
                        studyStart,
                        studyEnd,
                        learningEnabled,
                        learningBonus,
                        allowChildWallpaper
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_save_apply_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HcPrimaryBlue)
            ) {
                Text("설정 저장 및 적용")
            }
        }

        // Card 3: 기본 홈 런처 & 이탈 방지(Lock Task Mode)
        HcCard {
            val diag = state.lockTaskDiagnostics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "이탈 방지 상태 (Lock Task)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = HcNavy),
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = diag.statusLabelKo,
                    textColor = if (diag.isReadyForLockTask) HcSuccessGreen else HcAmber,
                    backgroundColor = if (diag.isReadyForLockTask) HcSuccessBg else HcAmberBg,
                    modifier = Modifier.testTag("settings_lock_task_status_pill")
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = diag.nextActionTitleKo,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = HcNavy)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = diag.detailMessageKo,
                style = MaterialTheme.typography.bodySmall.copy(color = HcTextPrimary)
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRequestDefaultHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_default_home_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.Home, contentDescription = "기본 홈 설정")
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (state.isDefaultHomeLauncher) "기본 홈 앱 설정 확인 (Happy Children 활성)" else "기본 홈 앱으로 설정 (Happy Children)")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showLockTaskGuide = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_lock_task_guide_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (diag.isReadyForLockTask) "설정 완료 안내 보기" else "지금 해야 할 일 보기")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenAdminWizard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_open_admin_wizard_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("9단계 최초 관리자 동의·권한 마법사 다시 열기")
            }
        }

        // Card 4: Supabase 서버 연결 설정 (Photo 6)
        HcCard {
            Text(
                text = "Supabase 서버 연결 설정",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = HcNavy)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "보안을 위해 publishable/anon 공개 키만 입력하세요. service_role 비밀 키는 클라이언트 앱에서 차단됩니다.",
                style = MaterialTheme.typography.bodySmall.copy(color = HcTextSecondary)
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = supabaseUrl,
                onValueChange = { supabaseUrl = it },
                label = { Text("Supabase Project URL (https://...)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_supabase_url_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = supabaseAnonKey,
                onValueChange = { supabaseAnonKey = it },
                label = { Text("Publishable / Anon Key (공개 키 전용)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_supabase_key_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onSaveSupabaseConfig(supabaseUrl, supabaseAnonKey) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_supabase_save_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HcNavy)
            ) {
                Text("Supabase 설정 저장")
            }
        }

        // Card 5: 부모 전용 기기 보호 해제 및 앱 삭제
        ParentProtectionRemovalCard(
            state = state,
            onVerifyPin = onVerifyPin,
            onSetupPin = onSetupPin,
            onRemoveProtectionAfterPin = onRemoveProtectionAfterPin,
            onRequestDefaultHome = onRequestDefaultHome,
            onRefreshSystemStates = onRefreshSystemStates
        )

        // Card 6: 데이터 초기화
        OutlinedButton(
            onClick = { confirmResetDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_delete_all_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HcWarningRed.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = HcWarningRed)
        ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = "모든 데이터 삭제")
            Spacer(modifier = Modifier.width(8.dp))
            Text("앱 완전 초기화 (처음 설치 상태)")
        }

        // Card 7: 권한 설정 바로가기 및 앱 사용시간 설정 설명서 (설정 화면 하단)
        Button(
            onClick = onOpenPermissionSetup,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("settings_open_permissions_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = HcNavy)
        ) {
            Icon(Icons.Filled.Security, contentDescription = "권한 설정")
            Spacer(modifier = Modifier.width(8.dp))
            Text("권한 설정")
        }

        OutlinedButton(
            onClick = onOpenErrorLogs,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("settings_open_error_logs_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HcNavy.copy(alpha = 0.35f))
        ) {
            Icon(Icons.Filled.BugReport, contentDescription = "오류 로그 조회 및 내보내기", tint = HcNavy)
            Spacer(modifier = Modifier.width(8.dp))
            Text("오류 로그 조회 / 내보내기 (TXT · JSON) (${state.errorLogs.size})", fontWeight = FontWeight.Bold, color = HcNavy)
        }

        OutlinedButton(
            onClick = { showAppUsageGuide = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("settings_open_usage_guide_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HcPrimaryBlue.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = HcLightBlue,
                contentColor = HcNavy
            )
        ) {
            Icon(Icons.Filled.MenuBook, contentDescription = "앱 사용시간 설정 설명서", tint = HcPrimaryBlue)
            Spacer(modifier = Modifier.width(8.dp))
            Text("📖 앱 사용시간 설정 설명서", fontWeight = FontWeight.Bold)
        }
    }

    if (confirmResetDialog) {
        AlertDialog(
            onDismissRequest = { confirmResetDialog = false },
            title = { Text("앱을 처음 설치 상태로 초기화할까요?") },
            text = { Text("이 기기의 PIN, 앱 정책, 사용시간, GPS 기록, 사진·음성 등 앱 내부 데이터가 삭제되고 앱이 종료됩니다. 휴대폰 전체 및 서버 데이터는 삭제하지 않습니다. Android 기기 관리 설정은 별도로 남을 수 있습니다.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmResetDialog = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HcWarningRed)
                ) {
                    Text("앱 완전 초기화")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetDialog = false }) { Text("취소") }
            }
        )
    }

    if (showLockTaskGuide) {
        LockTaskSetupGuideDialog(
            diagnostics = state.lockTaskDiagnostics,
            isChildScreenContext = false,
            onOpenHomeSettings = onRequestDefaultHome,
            onRefreshStatus = { onRefreshSystemStates() },
            onDismiss = { showLockTaskGuide = false }
        )
    }

    if (showAppUsageGuide) {
        AppUsageGuideDialog(
            onDismiss = { showAppUsageGuide = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsTabContent(
    state: HappyChildrenUiState,
    onRespondAlert: (NotificationEntity, Boolean) -> Unit,
    onRespondAlertWithMinutes: (NotificationEntity, Boolean, Int?) -> Unit = { n, approve, _ -> onRespondAlert(n, approve) },
    onOfferCounteroffer: (Long, Int) -> Unit = { _, _ -> },
    onConfirmAlertOnly: (Long) -> Unit = {},
    onMarkRead: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HcCard {
            Text(
                text = "알림 및 요청 처리 (${state.notifications.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = HcNavy)
            )
        }

        if (state.notifications.isEmpty()) {
            HcCard {
                Text(
                    text = "수신된 알림이나 자녀 요청이 없습니다.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = HcTextSecondary)
                )
            }
        } else {
            state.notifications.forEach { item ->
                val isMoneyRequest = item.type == "PARENT_MONEY_REQUEST"
                val isActionableRequest = item.type in listOf("EXTRA_TIME_REQUEST", "PARENT_CALL", "PARENT_MONEY_REQUEST") && item.status == "UNREAD"
                var customMinutesText by remember(item.id, item.requestedMinutes) {
                    mutableStateOf((if (item.requestedMinutes > 0) item.requestedMinutes else 15).toString())
                }

                HcCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (item.status == "UNREAD") onMarkRead(item.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val typeLabel = when (item.type) {
                                "PARENT_CALL" -> "🔔 부모 호출 · 추가시간 요청"
                                "PARENT_MONEY_REQUEST" -> "용돈 요청"
                                "PARENT_MONEY_COUNTEROFFER" -> "부모 용돈 다시 제안"
                                "EXTRA_TIME_REQUEST" -> "추가시간 요청"
                                "USAGE_LIMIT" -> "사용시간 알림"
                                "POLICY_CHANGE" -> "정책 변경"
                                "POLICY_RESULT" -> "승인 결과"
                                "DEVICE_CONNECTED" -> "기기 연결"
                                else -> item.type
                            }
                            StatusPill(
                                text = typeLabel,
                                textColor = if (item.type == "PARENT_CALL") HcWarningRed else HcPrimaryBlue,
                                backgroundColor = if (item.type == "PARENT_CALL") HcWarningBg else HcLightBlue
                            )
                            val statusDisplayLabel = when (item.status) {
                                "APPROVED" -> "승인됨"
                                "DECLINED" -> "거절됨"
                                "CONFIRMED" -> "확인 완료"
                                "UNREAD" -> "확인 대기"
                                else -> item.status
                            }
                            StatusPill(
                                text = statusDisplayLabel,
                                textColor = when (item.status) {
                                    "APPROVED" -> HcSuccessGreen
                                    "DECLINED" -> HcWarningRed
                                    "CONFIRMED" -> HcPrimaryBlue
                                    "UNREAD" -> HcAmber
                                    else -> HcTextSecondary
                                },
                                backgroundColor = when (item.status) {
                                    "APPROVED" -> HcSuccessBg
                                    "DECLINED" -> HcWarningBg
                                    "CONFIRMED" -> HcLightBlue
                                    "UNREAD" -> HcAmberBg
                                    else -> Color(0xFFF1F5F9)
                                }
                            )
                        }
                        Text(
                            text = formatTimestampKorean(item.createdAt),
                            style = MaterialTheme.typography.labelSmall.copy(color = HcTextSecondary)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.message,
                        style = MaterialTheme.typography.bodyMedium.copy(color = HcTextPrimary)
                    )

                    if (isActionableRequest) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isMoneyRequest) "승인할 용돈 금액 (1,000원 단위)" else "승인할 추가 시간 (분)",
                            style = MaterialTheme.typography.labelSmall.copy(color = HcTextSecondary)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (if (isMoneyRequest) listOf(1000, 2000, 3000, 5000, 10000) else listOf(5, 10, 15, 30, 60)).forEach { m ->
                                FilterChip(
                                    selected = customMinutesText == m.toString(),
                                    onClick = { customMinutesText = m.toString() },
                                    label = { Text("$m${if (isMoneyRequest) "원" else "분"}") }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = customMinutesText,
                            onValueChange = { raw -> customMinutesText = raw.filter { it.isDigit() }.take(if (isMoneyRequest) 5 else 3) },
                            label = { Text(if (isMoneyRequest) "승인 용돈 (원)" else "승인 시간 (분)") },
                            suffix = { Text(if (isMoneyRequest) "원" else "분") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alert_custom_minutes_${item.id}")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val parsedMinutes = if (isMoneyRequest) {
                            (((customMinutesText.toIntOrNull() ?: item.requestedMinutes).coerceIn(1000,10000) / 1000) * 1000)
                        } else (customMinutesText.toIntOrNull() ?: 15).coerceIn(1, 360)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onConfirmAlertOnly(item.id) },
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("alert_confirm_${item.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("확인", fontWeight = FontWeight.Bold, color = HcNavy)
                            }
                            Button(
                                onClick = { onRespondAlertWithMinutes(item, true, parsedMinutes) },
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("alert_approve_${item.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HcSuccessGreen)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = "승인")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("승인 +$parsedMinutes${if (isMoneyRequest) "원" else "분"}")
                            }
                            TextButton(onClick = { onOfferCounteroffer(item.id, parsedMinutes) }) {
                                Text("다시 제안")
                            }
                            OutlinedButton(
                                onClick = { onRespondAlertWithMinutes(item, false, 0) },
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("alert_decline_${item.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "거절")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("거절")
                            }
                        }
                    }
                }
            }
        }
    }
}
