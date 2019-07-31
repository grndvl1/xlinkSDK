package io.xlink.wifi.sdk.decoder;

import java.net.DatagramPacket;
import java.net.SocketAddress;

import io.xlink.wifi.sdk.util.XTUtils;

/**
 * Created by CHENJIAHUI on 2017/3/9.
 */
public class ReciveTask {

    private DatagramPacket receivePacket;
    private SocketAddress remoteSocket;

    public DatagramPacket getReceivePacket() {
        return receivePacket;
    }

    public void setReceivePacket(DatagramPacket receivePacket) {
        this.receivePacket = receivePacket;
    }

    public SocketAddress getRemoteSocket() {
        return remoteSocket;
    }

    public void setRemoteSocket(SocketAddress remoteSocket) {
        this.remoteSocket = remoteSocket;
    }

    public byte[] getData(){
       return XTUtils.subBytes(receivePacket.getData(), 0,
                receivePacket.getLength());
    }
}
