package com.woodimension.app.designsystem

import androidx.compose.runtime.staticCompositionLocalOf
import com.woodimension.app.data.model.MeasurementUnit

/** User setting (Appearance › Measurements): centimetres or inches. */
val LocalMeasurementUnit = staticCompositionLocalOf { MeasurementUnit.Centimetres }
