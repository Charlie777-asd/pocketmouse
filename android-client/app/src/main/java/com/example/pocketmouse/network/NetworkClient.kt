package com.example.pocketmouse.network

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object NetworkClient {
    private const val TAG = "NetworkClient"
    
    private val _ipAddress = MutableStateFlow("192.168.1.15")
    val ipAddress: StateFlow<String> = _ipAddress

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected

    private val _connectionFailed = MutableStateFlow(false)
    val connectionFailed: StateFlow<Boolean> = _connectionFailed

    private const val PORT = 5000
    private val scope = CoroutineScope(Dispatchers.IO)
    private var socket: DatagramSocket? = null

    private var lastReceivedTime = 0L
    private var sharedPrefs: SharedPreferences? = null

    private val sendChannel = Channel<DatagramPacket>(Channel.UNLIMITED)
    private var cachedAddress: InetAddress? = null
    private var cachedIp: String? = null
    private var moveSeqNum = 0L

    init {
        try {
            socket = DatagramSocket()
            startListening()
            startHeartbeat()
            startSendingQueue()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create socket", e)
        }
    }

    private fun startSendingQueue() {
        scope.launch(Dispatchers.IO) {
            for (packet in sendChannel) {
                try {
                    socket?.send(packet)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to send packet from channel", e)
                }
            }
        }
    }

    fun initialize(context: Context) {
        sharedPrefs = context.getSharedPreferences("pocket_mouse_prefs", Context.MODE_PRIVATE)
        val savedIp = sharedPrefs?.getString("server_ip", null)
        if (savedIp != null) {
            _ipAddress.value = savedIp
            connect()
        } else {
            discoverServer()
        }
    }

    fun discoverServer() {
        scope.launch(Dispatchers.IO) {
            try {
                socket?.broadcast = true
                val message = "DISCOVER:"
                val data = message.toByteArray(Charsets.UTF_8)
                val address = InetAddress.getByName("255.255.255.255")
                val packet = DatagramPacket(data, data.size, address, PORT)
                
                Log.d(TAG, "Broadcasting DISCOVER: to find server...")
                for (i in 1..3) {
                    socket?.send(packet)
                    kotlinx.coroutines.delay(300)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Discovery broadcast failed", e)
            }
        }
    }

    private fun startListening() {
        scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(1024)
            while (true) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket?.receive(packet)
                    val message = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                    
                    if (message.startsWith("POCKET_MOUSE_SERVER")) {
                        val serverIp = packet.address.hostAddress ?: continue
                        Log.d(TAG, "Discovered server at: $serverIp")
                        _ipAddress.value = serverIp
                        sharedPrefs?.edit()?.putString("server_ip", serverIp)?.apply()
                        connect()
                    } else if (message == "CONNECTED_ACK" || message == "PONG") {
                        _isConnected.value = true
                        lastReceivedTime = System.currentTimeMillis()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Socket receive error", e)
                    break
                }
            }
        }
    }

    private fun startHeartbeat() {
        scope.launch(Dispatchers.IO) {
            while (true) {
                kotlinx.coroutines.delay(3000)
                if (_isConnected.value) {
                    sendRaw("PING:")
                    if (System.currentTimeMillis() - lastReceivedTime > 8000) {
                        Log.w(TAG, "Ping timeout, disconnecting")
                        _isConnected.value = false
                    }
                } else {
                    sendRaw("CONNECT:")
                    discoverServer()
                }
            }
        }
    }

    fun setIpAddress(ip: String) {
        _ipAddress.value = ip
        sharedPrefs?.edit()?.putString("server_ip", ip)?.apply()
        connect()
    }

    fun disconnect() {
        sendRaw("DISCONNECT:")
        _isConnected.value = false
        _connectionFailed.value = false
    }

    fun connect() {
        scope.launch(Dispatchers.IO) {
            _isConnected.value = false
            _connectionFailed.value = false
            var success = false
            for (i in 1..5) {
                if (_isConnected.value) {
                    success = true
                    break
                }
                sendRaw("CONNECT:")
                kotlinx.coroutines.delay(500)
            }
            if (!success && !_isConnected.value) {
                _connectionFailed.value = true
            }
        }
    }

    fun clearConnectionFailure() {
        _connectionFailed.value = false
    }

    fun sendRaw(message: String) {
        val ip = _ipAddress.value
        if (ip.isEmpty()) return
        
        var address = cachedAddress
        if (ip != cachedIp || address == null) {
            try {
                address = InetAddress.getByName(ip)
                cachedAddress = address
                cachedIp = ip
            } catch (e: Exception) {
                Log.e(TAG, "Failed to resolve IP: $ip", e)
                return
            }
        }

        try {
            val data = message.toByteArray(Charsets.UTF_8)
            val packet = DatagramPacket(data, data.size, address, PORT)
            sendChannel.trySend(packet)
            Log.d(TAG, "Queued raw message: $message to $ip:$PORT")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to queue packet: $message", e)
        }
    }

    fun send(message: String) {
        // Send command best effort (allow sending even if connection state handshake is delayed)
        sendRaw(message)
    }

    fun moveMouse(dx: Float, dy: Float) {
        moveSeqNum++
        val dxStr = String.format(java.util.Locale.US, "%.2f", dx)
        val dyStr = String.format(java.util.Locale.US, "%.2f", dy)
        send("MOVE:$moveSeqNum,$dxStr,$dyStr")
    }

    fun moveMouse(dx: Int, dy: Int) {
        moveMouse(dx.toFloat(), dy.toFloat())
    }

    fun clickMouse(button: String) {
        send("CLICK:$button")
    }

    fun scrollMouse(direction: String) {
        send("SCROLL:$direction")
    }

    fun sendKey(key: String) {
        send("KEY:$key")
    }

    fun sendHotkey(keys: String) {
        send("HOTKEY:$keys")
    }

    fun sendText(text: String) {
        send("TEXT:$text")
    }

    fun sendMedia(action: String) {
        send("MEDIA:$action")
    }

    fun sendDpad(direction: String) {
        send("DPAD:$direction")
    }
}
