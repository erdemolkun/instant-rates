package dynoapps.exchange_rates.data

/**
 * Identifies a rate source. The server decides which sources exist and gives each its [id] and
 * [name] in `GET /v1/sources`. The app stores only the [id], so two of these are the same source
 * if their ids are; [name], such as the one `GET /v1/rates` uses, is empty when only the id is known.
 */
class SourceType(val id: Int, val name: String = "") {
    override fun equals(other: Any?) = other is SourceType && other.id == id
    override fun hashCode() = id
    override fun toString() = name.ifEmpty { "source $id" }
}
