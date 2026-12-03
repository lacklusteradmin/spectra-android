package com.precipite.spectra.dashboard

import com.precipite.spectra.app.Navigator
import com.precipite.spectra.app.Routes
import uniffi.spectra_core.Chain

/** Settings' pages the dashboard opens: Tor's, from its indicator, and the endpoint catalog at a network, from its notice. */
internal fun Navigator.openTorSettings() = push(Routes.TorSettings)

internal fun Navigator.openEndpointSettings(chain: Chain) = push(Routes.EndpointSettings(chain))
