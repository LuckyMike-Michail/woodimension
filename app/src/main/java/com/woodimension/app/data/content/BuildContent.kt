package com.woodimension.app.data.content

/**
 * True in the debug and demo builds, which bundle the sample registration codes and their
 * demonstration features; false in release builds (see `src/release` and `src/demoData`).
 * Screens use it to word things for the build the user actually has.
 */
val isDemoBuild: Boolean get() = DemoCodes.records.isNotEmpty()
