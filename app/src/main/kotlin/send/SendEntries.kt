package com.precipite.spectra.send

import androidx.navigation3.runtime.EntryProviderScope
import com.precipite.spectra.app.Route
import com.precipite.spectra.app.Routes

/**
 * The send flow's pages. The composer is one route: its steps follow each
 * other inside it, and Back inside it is a step back.
 */
fun EntryProviderScope<Route>.sendEntries() {
    entry<Routes.Send> { SendScreen() }
}
