package com.demonbothosting.mobile

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private const val TEST_REWARDED_UNIT = "ca-app-pub-3940256099942544/5224354917"
private val Panel = Color(0xFF15171B)
private val Silver = Color(0xFFD0D4DA)
private val Muted = Color(0xFF9299A3)

@Composable
fun RewardedHostingCard() {
    val context = LocalContext.current
    val activity = context as? Activity
    var snapshot by remember { mutableStateOf(HostingTimeStore.snapshot(context)) }
    var rewardedAd by remember { mutableStateOf<RewardedAd?>(null) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("A completed ad adds 240 minutes of hosting time.") }

    fun loadRewardedAd() {
        if (loading || rewardedAd != null || activity == null || !snapshot.canWatch) return
        loading = true
        RewardedAd.load(context, TEST_REWARDED_UNIT, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    loading = false
                    status = "Ad ready."
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    loading = false
                    status = "Ad unavailable: ${error.message.take(100)}"
                }
            })
    }

    LaunchedEffect(Unit) {
        MobileAds.initialize(context) { loadRewardedAd() }
        while (true) {
            delay(1000)
            snapshot = HostingTimeStore.snapshot(context)
        }
    }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("HOSTING TIME", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            val minutes = (snapshot.remainingMs / 60_000L).coerceAtLeast(0L)
            Text("${minutes / 60}h ${minutes % 60}m remaining", color = Silver, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Ads: ${snapshot.adsToday}/6", color = Muted, fontSize = 12.sp)
                Text("Earned: ${snapshot.earnedMinutes}/1440 min", color = Muted, fontSize = 12.sp)
            }
            Text("240 minutes per completed ad · maximum 6 ads / 1,440 earned minutes per day.",
                color = Muted, fontSize = 12.sp)
            Text(status, color = Muted, fontSize = 11.sp)
            Button(
                onClick = {
                    val ad = rewardedAd
                    if (ad == null) {
                        loadRewardedAd()
                    } else {
                        rewardedAd = null
                        var earned = false
                        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                if (!earned) status = "Ad closed without reward. No time was added."
                                snapshot = HostingTimeStore.snapshot(context)
                                loadRewardedAd()
                            }
                            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                                status = "Ad failed to show. No time was added."
                                snapshot = HostingTimeStore.snapshot(context)
                                loadRewardedAd()
                            }
                        }
                        ad.show(activity!!) {
                            if (!earned) {
                                earned = true
                                val granted = HostingTimeStore.grantReward(context)
                                snapshot = HostingTimeStore.snapshot(context)
                                status = if (granted) "240 minutes added!" else "Daily reward limit reached."
                            }
                        }
                    }
                },
                enabled = activity != null && snapshot.canWatch && !loading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Silver, contentColor = Color(0xFF090A0C))
            ) {
                Text(when {
                    !snapshot.canWatch -> "Daily ad limit reached"
                    loading -> "Loading ad…"
                    rewardedAd == null -> "Load rewarded ad"
                    else -> "Watch ad · +240 minutes"
                })
            }
        }
    }
}
