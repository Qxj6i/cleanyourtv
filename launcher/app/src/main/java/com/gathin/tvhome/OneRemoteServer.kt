package com.gathin.tvhome

import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class OneRemoteServer(
    private val pin: () -> String,
    private val command: (String, String) -> String
) {
    private val running = AtomicBoolean(false)
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var workers: ExecutorService? = null
    @Volatile var port: Int = 8765
        private set

    fun start(): Boolean {
        if (running.get()) return true
        return try {
            val server = ServerSocket()
            server.reuseAddress = true
            server.bind(InetSocketAddress("0.0.0.0", port), 16)
            server.soTimeout = 1000
            val pool = Executors.newFixedThreadPool(4)
            serverSocket = server
            workers = pool
            running.set(true)
            Thread({
                while (running.get()) {
                    try {
                        val client = server.accept()
                        pool.execute { handle(client) }
                    } catch (_: SocketTimeoutException) {
                        // Periodically observe stop().
                    } catch (_: Exception) {
                        if (running.get()) stop()
                    }
                }
            }, "ONE-Remote-Acceptor").apply { isDaemon = true; start() }
            true
        } catch (_: Exception) {
            running.set(false)
            runCatching { serverSocket?.close() }
            serverSocket = null
            workers?.shutdownNow()
            workers = null
            false
        }
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        workers?.let { pool ->
            pool.shutdown()
            if (!runCatching { pool.awaitTermination(500, TimeUnit.MILLISECONDS) }.getOrDefault(false)) pool.shutdownNow()
        }
        workers = null
    }

    fun isRunning() = running.get()

    private data class Request(val method: String, val target: String, val headers: Map<String, String>, val body: ByteArray)

    private fun handle(client: Socket) {
        client.use { socket ->
            socket.soTimeout = 4000
            val input = socket.getInputStream()
            val headerBytes = ArrayList<Byte>(1024)
            var matched = 0
            while (headerBytes.size < 16 * 1024) {
                val next = input.read()
                if (next < 0) break
                headerBytes.add(next.toByte())
                matched = when {
                    matched == 0 && next == 13 -> 1
                    matched == 1 && next == 10 -> 2
                    matched == 2 && next == 13 -> 3
                    matched == 3 && next == 10 -> 4
                    next == 13 -> 1
                    else -> 0
                }
                if (matched == 4) break
            }
            if (matched != 4) { respond(socket, 400, "Bad Request", "Malformed HTTP headers"); return }
            val headerText = headerBytes.toByteArray().toString(StandardCharsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull()?.split(' ') ?: emptyList()
            if (requestLine.size < 2) { respond(socket, 400, "Bad Request", "Malformed request"); return }
            val headers = lines.drop(1).mapNotNull { line ->
                val at = line.indexOf(':')
                if (at <= 0) null else line.substring(0, at).trim().lowercase() to line.substring(at + 1).trim()
            }.toMap()
            val length = headers["content-length"]?.toIntOrNull() ?: 0
            if (length < 0 || length > 8192) { respond(socket, 413, "Payload Too Large", "Request body too large"); return }
            val body = ByteArray(length)
            var offset = 0
            while (offset < length) {
                val count = input.read(body, offset, length - offset)
                if (count < 0) break
                offset += count
            }
            if (offset != length) { respond(socket, 400, "Bad Request", "Incomplete request body"); return }
            val request = Request(requestLine[0].uppercase(), requestLine[1], headers, body)
            route(socket, request)
        }
    }

    private fun route(socket: Socket, request: Request) {
        val path = request.target.substringBefore('?')
        if (request.method == "OPTIONS") {
            respond(socket, 204, "No Content", "", "application/json")
            return
        }
        if (request.method == "GET" && path == "/") {
            val queryPin = request.target.substringAfter('?', "").split('&')
                .firstOrNull { it.startsWith("pin=") }?.substringAfter('=')?.takeIf { it.matches(Regex("\\d{6}")) }
            respond(socket, 200, "OK", controlPage(queryPin ?: ""), "text/html; charset=utf-8")
            return
        }
        if (path !in setOf("/api/nav", "/api/volume", "/api/display", "/api/inputs")) {
            respond(socket, 404, "Not Found", """{"error":"not_found"}""")
            return
        }
        if (request.method != "POST") {
            respond(socket, 405, "Method Not Allowed", """{"error":"method_not_allowed"}""")
            return
        }
        val payload = request.body.toString(StandardCharsets.UTF_8)
        val suppliedPin = runCatching { org.json.JSONObject(payload).optString("pin") }.getOrDefault("")
        if (suppliedPin != pin()) {
            respond(socket, 401, "Unauthorized", """{"error":"unauthorized"}""")
            return
        }
        val action = path.removePrefix("/api/")
        val response = runCatching { command(action, payload) }.getOrElse { """{"error":"command_failed"}""" }
        respond(socket, 200, "OK", response)
    }

    private fun respond(socket: Socket, code: Int, reason: String, body: String, contentType: String = "application/json; charset=utf-8") {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val header = "HTTP/1.1 $code $reason\r\nContent-Type: $contentType\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\nAccess-Control-Allow-Origin: *\r\nAccess-Control-Allow-Headers: Content-Type\r\nAccess-Control-Allow-Methods: GET, POST, OPTIONS\r\n\r\n"
        val out = socket.getOutputStream()
        out.write(header.toByteArray(StandardCharsets.ISO_8859_1))
        out.write(bytes)
        out.flush()
    }

    private fun controlPage(qrPin: String): String {
        val safePin = qrPin.replace("&", "").replace("<", "").replace(">", "")
        return """<!doctype html><html lang="en"><meta name="viewport" content="width=device-width,initial-scale=1"><meta charset="utf-8"><title>ONE Remote</title>
<style>*{box-sizing:border-box}body{margin:0;background:#090d15;color:#f5f7fb;font:16px system-ui;display:grid;place-items:center;min-height:100vh}.panel{width:min(94vw,430px);padding:22px;border:1px solid #ffffff22;border-radius:26px;background:linear-gradient(145deg,#202a3b,#101722);box-shadow:0 20px 70px #0008}h1{margin:0 0 14px}input,button{border:1px solid #ffffff28;border-radius:14px;background:#ffffff12;color:white;padding:14px;font:inherit}input{width:100%;margin-bottom:14px}button{cursor:pointer;min-width:64px}button:active{background:#6b8dc8}.grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin:14px 0}.wide{display:flex;gap:10px;flex-wrap:wrap}.wide button{flex:1}.status{color:#b8c9e7;font-size:13px;min-height:20px}</style>
<div class="panel"><h1>oneOS Remote</h1><input id="pin" inputmode="numeric" maxlength="6" placeholder="6-digit PIN" value="$safePin"><div class="grid"><span></span><button onclick="nav('up')">▲</button><span></span><button onclick="nav('left')">◀</button><button onclick="nav('ok')">OK</button><button onclick="nav('right')">▶</button><span></span><button onclick="nav('down')">▼</button><span></span></div><div class="wide"><button onclick="nav('back')">Back</button><button onclick="nav('home')">Home</button><button onclick="volume('down')">Vol −</button><button onclick="volume('up')">Vol +</button></div><h3>Display size</h3><div class="wide"><button onclick="display(32)">32.0″</button><button onclick="display(55)">55.0″</button></div><h3>Inputs</h3><button onclick="inputs()">Open inputs</button><p class="status" id="status">Connected to local TV</p></div>
<script>const root=location.origin;async function send(path,data){const p=document.getElementById('pin').value;const r=await fetch(root+path,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({...data,pin:p})});document.getElementById('status').textContent=r.ok?'Command sent':('Error '+r.status);return r}function nav(value){send('/api/nav',{value})}function volume(value){send('/api/volume',{value})}function display(value){send('/api/display',{value:String(value)})}function inputs(){send('/api/inputs',{})}</script></html>"""
    }

    companion object {
        fun localIpv4(): String = try {
            NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>().firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }?.hostAddress ?: "غير متصل"
        } catch (_: Exception) { "غير متصل" }
    }
}
