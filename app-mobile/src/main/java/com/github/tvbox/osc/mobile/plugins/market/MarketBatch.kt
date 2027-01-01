package com.github.tvbox.osc.mobile.plugins.market

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class MarketInstallOutcome(
    val error: String? = null,
    val hostInstallerLaunched: Boolean = false,
    val hostInstallPermissionNeeded: Boolean = false,
)

/** One sequential queue. Completed entries remain available if a transfer is cancelled. */
internal class MarketBatch(private val targets: List<MarketUpdateTarget>) {
    private val succeeded = mutableListOf<String>()
    private val failures = mutableListOf<Pair<String, String>>()
    val failed: List<Pair<String, String>> get() = failures
    var firstFailure: MarketUpdateTarget? = null
        private set
    private var host: MarketInstallOutcome? = null
    val hostPending get() = host != null
    val restartRequired get() = succeeded.isNotEmpty()

    suspend fun run(
        state: () -> PluginMarketState,
        install: suspend (MarketUpdateTarget, PluginMarketState, Int) -> MarketInstallOutcome,
    ) {
        targets.forEachIndexed { index, target ->
            currentCoroutineContext().ensureActive()
            val latest = state()
            // Recheck the exact installed and proposed versions after each download.
            val outcome = if (target in latest.updateTargets) {
                install(target, latest, index + 1)
            } else {
                MarketInstallOutcome(error = "市场或已安装版本已变更，请重新检查更新")
            }
            when {
                outcome.error != null -> {
                    failures += target.entry.name to outcome.error
                    if (firstFailure == null) firstFailure = target
                }
                target.entry.kind == "host" -> host = outcome
                else -> succeeded += target.entry.name
            }
        }
    }

    fun summary() = marketBatchSummaryText(succeeded, failures,
        host?.hostInstallerLaunched == true, host?.hostInstallPermissionNeeded == true)

    fun cancelledSummary(): String {
        val done = succeeded.size + failures.size
        val details = if (done == 0) "" else summary()
        return "已取消全部更新，已处理 $done/${targets.size} 个。" + details
    }
}
