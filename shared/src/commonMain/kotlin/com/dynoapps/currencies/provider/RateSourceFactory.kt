package com.dynoapps.currencies.provider

import com.dynoapps.currencies.data.SourceType

/** Makes what fetches the rates of a source, for whichever sources the server lists. */
fun interface RateSourceFactory {
    fun create(source: SourceType): RateSource
}
