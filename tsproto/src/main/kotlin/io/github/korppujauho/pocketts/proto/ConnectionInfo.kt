package io.github.korppujauho.pocketts.proto

/**
 * What someone's app reports about its line, as the server passes it on (`getconnectioninfo`, answered with
 * `notifyconnectioninfo`). Null: not told. What we report about ours is in [ConnectionStats].
 */
data class ConnectionInfo(
    val clientId: Int,
    val pingMs: Double? = null,
    val lossPercent: Double? = null, // 0 - 100
    val connectedSeconds: Long? = null,
    val bytesSent: Long? = null,
    val bytesReceived: Long? = null,
    val sentPerSecond: Long? = null,
    val receivedPerSecond: Long? = null,
) {
    /** The server told nothing that can be shown. */
    val isEmpty: Boolean get() = this == ConnectionInfo(clientId)

    companion object {
        fun request(clientId: Int, returnCode: String) = Commands.build("getconnectioninfo", "clid" to clientId, "return_code" to returnCode)

        /** Reads a `notifyconnectioninfo`; null for any other command. */
        fun parse(cmd: Command): ConnectionInfo? {
            if (cmd.name != "notifyconnectioninfo") return null
            val id = cmd["clid"]?.toIntOrNull() ?: return null
            fun num(key: String) = cmd[key]?.toDoubleOrNull()?.takeIf { it.isFinite() }
            fun whole(key: String) = num(key)?.let { Math.round(it) }
            // Counted by kind of packet (some servers give the sum as well)
            fun sum(field: String): Long? = whole("connection_${field}_total")
                ?: listOf("speech", "keepalive", "control").mapNotNull { whole("connection_${field}_$it") }.ifEmpty { null }?.sum()
            return ConnectionInfo(
                clientId = id,
                pingMs = num("connection_ping"),
                // A fraction (0.02 = 2 %), one each way: the worse one is what people notice
                lossPercent = listOf("connection_client2server_packetloss_total", "connection_server2client_packetloss_total", "connection_packetloss_total")
                    .mapNotNull { num(it) }.maxOrNull()?.let { (it * 100).coerceIn(0.0, 100.0) },
                connectedSeconds = whole("connection_connected_time")?.let { it / 1000 },
                bytesSent = sum("bytes_sent"),
                bytesReceived = sum("bytes_received"),
                sentPerSecond = sum("bandwidth_sent_last_second"),
                receivedPerSecond = sum("bandwidth_received_last_second"),
            )
        }
    }
}
