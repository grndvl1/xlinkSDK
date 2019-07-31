package io.xlink.wifi.sdk.encoder;

import java.net.InetAddress;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.buffer.WriteBuffer;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.listener.ConnectDeviceListener;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 发送的数据实体
 *
 * @author Liuxy
 * @2015年1月7日上午10:34:19 </br>
 * @explain
 */
public class EncodeBuffer {

    private int size = -1;
    public boolean isProduct_scan = false;
    public boolean isMac_scan = false;
    /**
     * 传入内容字节，不需要传入头部字节。
     *
     * @param len        内容长度
     * @param type       类型包
     * @param isResponse 是否响应包 (false 主动发起)(true 应答)
     */
    public EncodeBuffer(int len, int type, boolean isResponse) {
        buff = new WriteBuffer(len + SdkConstants.LENGTH_HEADER);
        this.size = len + SdkConstants.LENGTH_HEADER;
        setHeader(type, len, isResponse);
    }

    public EncodeBuffer(WriteBuffer buffer) {
        buff = buffer;
    }

    public void connectDevice(XDevice device, String auth,
                              ConnectDeviceListener connectListener) {
    }

    /**
     * @param type       类型
     * @param len        内容的大小
     * @param isResponse true 响应包 ，false请求包
     */
    private void setHeader(int type, int len, boolean isResponse) {
        this.type = type;
        this.isResponse = isResponse;
        this.dataLength = len;
        if (isResponse) {
            buff.writeByte(XTUtils.makeProtcol(type, 1));
        } else {
            buff.writeByte(XTUtils.makeProtcol(type, 0));
        }
        byte[] b = new byte[4]; // len 4个大小
        buff.writeBytes(XTUtils.intToBytes(len, b));
    }

    public int getSize() {
        return size;
    }

    // public ByteBuf buff;
    public WriteBuffer buff;
    private int port;
    private int type;
    private String meesagId;
    private XDevice device;
    private int channel_type = SdkConstants.PACKET_TYPE_TCP;

    public int getChannel_type() {
        return channel_type;
    }

    public XDevice getDevice() {
        return device;
    }

    public void setDevice(XDevice device) {
        this.device = device;
    }

    public void setMeesagId(String meesagId) {
        this.meesagId = meesagId;
    }

    private boolean isResponse;
    private int dataLength;

    /**
     * 获取 发送的数据长度
     *
     * @return
     */
    public int getDataLength() {
        return dataLength;
    }

    /**
     * 返回是否响应包
     *
     * @return
     */
    public boolean isResponse() {
        return isResponse;
    }

    @Override
    public String toString() {
        // TODO Auto-generated method stub
        StringBuffer sb = new StringBuffer();

        if (address != null) {
            sb.append("send address：");
            sb.append(address.getHostAddress());
        }
        sb.append("type ：");
        sb.append(type);
        sb.append(" isResponse：");
        sb.append(isResponse);
        sb.append(" dataLength：");
        sb.append(dataLength);
        sb.append(" msgId：");
        sb.append(getMeesagId());
        sb.append("size:");
        sb.append(size);
        return sb.toString();
    }

    public int getPort() {
        if (port == 0) {
            port = XlinkProperty.DEVICE_PORT;
        }
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    private InetAddress address;

    public InetAddress getAddress() {
        return address;
    }

    public void setAddress(InetAddress address) {
        this.address = address;
        channel_type = SdkConstants.PACKET_TYPE_UDP;
    }

    /**
     * 获取包的类型；如ping pipe
     *
     * @return
     */
    public int getType() {
        return type;
    }

    public String getMeesagId() {
        return meesagId + "";
    }

    public int getIntMeeesagId() {
        return intmsgId;
    }

    private int intmsgId;

    public void setMeesagId() {
        short id = (short) XTUtils.getPacketid();
        buff.writeShort(id);

        this.meesagId = id + "";
        intmsgId = Math.abs(id);
    }

}
