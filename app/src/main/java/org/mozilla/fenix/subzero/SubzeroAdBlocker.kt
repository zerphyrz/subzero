/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.subzero

import android.content.Context
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mozilla.components.concept.engine.webextension.InstallationMethod
import mozilla.components.support.base.log.logger.Logger
import org.mozilla.fenix.ext.components

/**
 * Subzero's ad blocker. It has two layers that are switched together:
 *
 * 1. Gecko's built-in content blocking, raised from "standard" to the strict list (blocks ad networks,
 *    trackers, cryptominers and fingerprinters) - works immediately and offline.
 * 2. uBlock Origin, a full cosmetic + network ad blocker, which is installed on first use and simply
 *    enabled / disabled together with the switch afterwards.
 */
object SubzeroAdBlocker {
    const val UBLOCK_ID = "uBlock0@raymondhill.net"
    private const val UBLOCK_URL = "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
    private val logger = Logger("SubzeroAdBlocker")

    /** Whether the ad blocker is currently switched on. */
    fun isEnabled(context: Context) = context.subzero.adBlockEnabled

    /** Turns the ad blocker on or off and applies the change right away. */
    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        appContext.subzero.adBlockEnabled = enabled
        applyContentBlocking(appContext)
        syncExtension(appContext, enabled)
    }

    /** Called once on startup: offers to install the blocker extension the first time Subzero runs. */
    fun bootstrapIfNeeded(context: Context) {
        val appContext = context.applicationContext
        val settings = appContext.subzero
        if (settings.adBlockBootstrapped) return
        settings.adBlockBootstrapped = true
        if (settings.adBlockEnabled) syncExtension(appContext, enabled = true)
    }

    private fun applyContentBlocking(context: Context) {
        val components = context.components
        val policy = components.core.trackingProtectionPolicyFactory.createTrackingProtectionPolicy()
        components.useCases.settingsUseCases.updateTrackingProtection(policy)
        components.useCases.sessionUseCases.reload()
    }

    private fun syncExtension(context: Context, enabled: Boolean) {
        val components = context.components
        val addonManager = components.addonManager
        components.applicationScope.launch(Dispatchers.Main) {
            val addon =
                try {
                    withContext(Dispatchers.IO) { addonManager.getAddons() }.firstOrNull { it.id == UBLOCK_ID }
                } catch (e: Exception) {
                    logger.warn("Could not query add-ons", e)
                    null
                }

            when {
                addon != null && addon.isInstalled() -> {
                    if (enabled && !addon.isEnabled()) {
                        addonManager.enableAddon(addon)
                    } else if (!enabled && addon.isEnabled()) {
                        addonManager.disableAddon(addon)
                    }
                }
                enabled -> {
                    addonManager.installAddon(
                        url = UBLOCK_URL,
                        installationMethod = InstallationMethod.MANAGER,
                        onError = { e ->
                            logger.warn("Could not install uBlock Origin", e)
                            Toast.makeText(
                                    context,
                                    "Ad blocker: couldn't download uBlock Origin, basic blocking is still on",
                                    Toast.LENGTH_LONG,
                                )
                                .show()
                        },
                    )
                }
            }
        }
    }
}
