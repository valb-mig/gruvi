package gruvi.source

data class Fault(
    val kind: Kind,
    val code: Int? = null,
    val client: String? = null,
) {
    enum class Kind { Forbidden, Expired, Token, Unplayable, Network, Decode, Stall, Unknown }
}

class Broke(val fault: Fault, cause: Throwable? = null) : Exception(fault.toString(), cause)
