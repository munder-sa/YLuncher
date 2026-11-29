package com.gt8d.launcher.weather

import java.util.Locale

internal fun roundedCoordinate(degrees: Double): String = String.format(Locale.ROOT, "%.2f", degrees)
