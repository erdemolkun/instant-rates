package com.dynoapps.currencies.model.rates

import com.dynoapps.currencies.ui.resources.*
import org.jetbrains.compose.resources.DrawableResource

/** The icon of this rate type. */
val RateType.icon: DrawableResource
    get() = when (this) {
        RateType.USD -> Res.drawable.ic_dollar
        RateType.EUR -> Res.drawable.ic_euro
        RateType.EUR_USD -> Res.drawable.ic_euro_dollar
        RateType.ONS, RateType.ONS_TRY -> Res.drawable.ic_gold
    }
