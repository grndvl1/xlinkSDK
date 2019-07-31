package io.xlink.wifi.sdk.bean;

/**
 * Created by CHENJIAHUI on 2017/3/22.
 */
public class DtlsCacheBuffer {

    private String ipAddress;
    private int port;
    private byte[] data;

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public byte[] getData() {
        return data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }
}
