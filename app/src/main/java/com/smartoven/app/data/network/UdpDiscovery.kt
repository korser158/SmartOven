package com.smartoven.app.data.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object UdpDiscovery {
    private const val DISCOVERY_PORT = 8888
    private const val DISCOVERY_MSG = "SMART_OVEN_DISCOVER"

    suspend fun findOvenIp(timeoutMs: Int = 3000): String? = withContext(Dispatchers.IO) {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket()
            socket.broadcast = true
            socket.soTimeout = timeoutMs

            // Отправляем на широковещательный адрес
            val broadcastAddress = InetAddress.getByName("255.255.255.255")
            val sendData = DISCOVERY_MSG.toByteArray()
            val sendPacket = DatagramPacket(sendData, sendData.size, broadcastAddress, DISCOVERY_PORT)

            Log.d("UdpDiscovery", "Sending UDP broadcast...")
            socket.send(sendPacket)

            val receiveData = ByteArray(1024)
            val receivePacket = DatagramPacket(receiveData, receiveData.size)

            socket.receive(receivePacket)
            val senderIp = receivePacket.address.hostAddress
            Log.d("UdpDiscovery", "Received response from: $senderIp")
            return@withContext senderIp

        } catch (e: Exception) {
            Log.e("UdpDiscovery", "Discovery failed: ${e.message}")
            return@withContext null
        } finally {
            socket?.close()
        }
    }
}