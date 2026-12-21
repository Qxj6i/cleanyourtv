package com.gathin.tvhome

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class OneRemoteServer(private val pin: () -> String, private val command: (String, String) -> String) {
    private val running = AtomicBoolean(false)
    private var socket: ServerSocket? = null
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile var port: Int = 8765
        private set
    fun start(): Boolean {
        if (!running.compareAndSet(false,true)) return true
        return try {
            socket = ServerSocket(port, 8, java.net.InetAddress.getByName("0.0.0.0"))
            executor.execute {
                while (running.get()) {
                    try { handle(socket!!.accept()) } catch (_: Exception) { if (running.get()) stop() }
                }
            }
            true
        } catch (_: Exception) { running.set(false); false }
    }
    fun stop() {
        running.set(false)
        try { socket?.close() } catch (_: Exception) {}
        socket = null
    }
    fun isRunning() = running.get()
    private fun handle(client: Socket) {
        client.use { s ->
            s.soTimeout = 2500
            val reader = BufferedReader(InputStreamReader(s.getInputStream()))
            val line = reader.readLine() ?: return
            val path = line.split(" ").getOrNull(1) ?: "/"
            var length = 0
            while (true) { val h=reader.readLine() ?: break; if (h.isBlank()) break; if (h.startsWith("Content-Length:",true)) length=h.substringAfter(":").trim().toIntOrNull() ?: 0 }
            val body = CharArray(length.coerceIn(0,4096))
            if (body.isNotEmpty()) reader.read(body,0,body.size)
            val payload = String(body)
            val token = Regex("\"pin\"\\s*:\\s*\"(\\d{6})\"").find(payload)?.groupValues?.get(1)
            val authorized = token == pin()
            val response = if (!authorized) "{\"error\":\"unauthorized\"}" else {
                val endpoint = path.substringBefore("?")
                val action = when(endpoint) { "/api/nav"->"nav"; "/api/volume"->"volume"; "/api/display"->"display"; "/api/inputs"->"inputs"; else->"invalid" }
                if(action=="invalid") "{\"error\":\"not_found\"}" else command(action,payload)
            }
            val bytes=response.toByteArray()
            val out=s.getOutputStream()
            out.write(("HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nAccess-Control-Allow-Origin: *\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray())
            out.write(bytes); out.flush()
        }
    }
    companion object {
        fun localIpv4(): String = try {
            NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>().firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }?.hostAddress ?: "غير متصل"
        } catch (_: Exception) { "غير متصل" }
    }
}
