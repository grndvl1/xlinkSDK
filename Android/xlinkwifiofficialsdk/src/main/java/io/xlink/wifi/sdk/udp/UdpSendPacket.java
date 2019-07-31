package io.xlink.wifi.sdk.udp;

import java.net.InetAddress;
import java.util.List;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.bean.DataPoint;
import io.xlink.wifi.sdk.encoder.EncodeBuffer;
import io.xlink.wifi.sdk.encoder.PacketEncoder;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.event.HandshakeWithDeviceListener;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.listener.GetSubscribeKeyListener;
import io.xlink.wifi.sdk.listener.SendPipeListener;
import io.xlink.wifi.sdk.listener.SetDataPointListener;
import io.xlink.wifi.sdk.listener.SetDeviceAccessKeyListener;
import io.xlink.wifi.sdk.util.MyLog;

/**
 * udp发送数据编码
 *
 * @author Liuxy
 * @2015年1月22日上午11:00:40 </br>
 * @explain
 */
public class UdpSendPacket {
    private static UdpSendPacket instance;

    public static UdpSendPacket getInstance() {
        if (instance == null) {
            instance = new UdpSendPacket();
        }
        return instance;
    }

    public int sendLocalPassWord(XDevice device, String oldKey, String newKey,
                                 SetDeviceAccessKeyListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().setLocalPassWord(device, oldKey, newKey);
        SendTask task = new SendTask(buffer, listener);
        XlinkUdpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }


    public int sendLocalAccessKey(XDevice device, int accessKey ,SetDeviceAccessKeyListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().setLocalAccessKey(device, accessKey);
        SendTask task = new SendTask(buffer, listener);
        XlinkUdpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

//    // 发送数据端点包 V1 弃用
//    public int sendSetDataPoint(XDevice device, DataPoint point,
//                                SetDataPointListener listener) {
//        EncodeBuffer buffer = PacketEncoder.getInstance().setDataPointLocalBuffer(device, point);
//        SendTask task = new SendTask(buffer, listener);
//        XlinkUdpService.getInstance().sendPacket(task);
//        return buffer.getIntMeeesagId();
//    }
    // 发送数据端点包 V2
    public int sendSetDataPoint(XDevice device, List<DataPoint> dataPoints,
                                SetDataPointListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().setDataPointLocalBuffer(device, dataPoints);
        SendTask task = new SendTask(buffer, listener);
        XlinkUdpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

    public void sendPing(XDevice device) {
        EncodeBuffer buffer = PacketEncoder.getInstance().pingLocalBuffer(
                device);
        SendTask task = new SendTask(buffer);
        XlinkUdpService.getInstance().sendPacket(task);
//        XlinkUdpService.getInstance().sendPacketFront(task);
    }

    public void sendHandShake(XDevice device, String password, HandshakeWithDeviceListener listener, int timeout) {
        EncodeBuffer buffer = PacketEncoder.getInstance().handshakeBuffer(device, password);
        SendTask task = new SendTask(buffer, listener, timeout);
        XlinkUdpService.getInstance().sendPacket(task);
    }

    public void sendHandShake(XDevice device, int accessKey, HandshakeWithDeviceListener listener, int timeout) {
        EncodeBuffer buffer = PacketEncoder.getInstance().handshakeBuffer(device, accessKey);
        SendTask task = new SendTask(buffer, listener, timeout);
        XlinkUdpService.getInstance().sendPacket(task);
    }

    public void sendScanByPid(String pid) {

        EncodeBuffer buffer = PacketEncoder.getInstance().scanBuffer(
                SdkConstants.SCNA_PRODUCT, pid);
        buffer.isProduct_scan = true;
        SendTask task = new SendTask(buffer);
        // task.getEncodeBuff().setAddress(addr);
        XlinkUdpService.getInstance().sendPacket(task);
    }

    public void sendScanByMac(XDevice device, BaseListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().scanBuffer(device ,SdkConstants.SCNA_MAC);
        buffer.isMac_scan = true;
        SendTask task = new SendTask(buffer, listener, 2);
        buffer.setDevice(device);
        //MAC做为MSGID
        buffer.setMeesagId(device.getMacAddress() + SdkConstants.TYPE_LOCAL_SCAN);
        XlinkUdpService.getInstance().sendPacket(task);

    }

    /**
     * sync pipe 包应答
     * @param responseCode
     * @param address
     * @return
     */
    public int localPipeResponse(short msgId, byte responseCode, InetAddress address){
        EncodeBuffer buffer = PacketEncoder.getInstance().responseLocalPipe(msgId, responseCode, address);
        SendTask task = new SendTask(buffer, null);
        XlinkUdpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

    public int sendPipe(XDevice device, byte flag, byte[] data,int timeOut ,SendPipeListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().pipeLocalBuffer(device, flag, data);
        SendTask task = new SendTask(buffer, listener,timeOut);
        XlinkUdpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }


    public int sendGetDeviceSubKey(XDevice device, int accessKey, GetSubscribeKeyListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().getDeviceSubKey(device, accessKey);
        SendTask task = new SendTask(buffer, listener);
        XlinkUdpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }


     public int sendSetDeviceName( XDevice device, byte[] namebytes,BaseListener listener) {

         EncodeBuffer buffer=PacketEncoder.getInstance().renameDeviceLocalBuffer(device,namebytes);
         SendTask task = new SendTask(buffer, listener);
         XlinkUdpService.getInstance().sendPacket(task);
         return buffer.getIntMeeesagId();
     }
    //
    // public void sendScan(XlinkPacketListener listener, int type, String text)
    // {
    // // WriteBuffer writeBuffer = WriteBuffer
    // // .newByteBuf(Constants.Send_SCAN_LEN);
    // byte[] msg = XTUtils.string2buf(text);
    // EncodeBuffer buffer = new EncodeBuffer(SdkConstants.PROTOCOL_LEN
    // + SdkConstants.Send_SCAN_LEN + msg.length);
    // buffer.setAddress(XTUtils.newBroadcastInetAddress());
    // // 声明包类型
    // buffer.setHeader(SdkConstants.TYPE_SCAN, SdkConstants.Send_SCAN_LEN,
    // false);
    // // 版本
    // buffer.buff.writeByte(1);
    // // 监听端口
    // buffer.buff.writeShort(XTUtils.appPort);
    // byte flag = 0;
    // if (type == SdkConstants.SCAN_MAC) {
    // flag = XTUtils.setByteBit(0, flag);
    // } else {
    // flag = XTUtils.setByteBit(1, flag);
    // }
    // // 预留
    // buffer.buff.writeByte(flag);
    // buffer.buff.writeBytes(msg);
    // SendTask task = new SendTask(buffer, listener, 5);
    // task.setMeesagid(SdkConstants.Send_SCAN_LEN);
    // XlinkUdpService.getInstance().sendPacket(task);
    //
    // }

    // public void sendPipe(XDevice device, XlinkPacketListener listener,
    // byte[] data, byte flag) {
    // EncodeBuffer buffer = EncodeBuffer
    // .newSendBuffer(SdkConstants.Send_PIPE_LEN
    // + SdkConstants.PROTOCOL_LEN + data.length);
    // buffer.setAddress(device.getAddress());
    // buffer.setHeader(SdkConstants.TYPE_PIPE, SdkConstants.Send_PIPE_LEN
    // + data.length, false);
    // buffer.buff.writeShort(device.getSessionId());
    // buffer.addMeesagId();
    // buffer.buff.writeByte(flag);
    // buffer.buff.writeBytes(data);
    // SendTask task = new SendTask(buffer, listener, 5);
    // XlinkUdpService.getInstance().sendPacket(task);
    //
    // }

    // public void sendHandshake(XDevice device, XlinkPacketListener listener) {
    // EncodeBuffer buffer = EncodeBuffer
    // .newSendBuffer(SdkConstants.Send_HANDSHAKE_LEN
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setAddress(device.getAddress());
    // buffer.setPort(device.getPort());
    // buffer.setHeader(SdkConstants.TYPE_HANDSHAKE,
    // SdkConstants.Send_HANDSHAKE_LEN, false);
    // buffer.buff.writeByte(XlinkAgent.VERSION);
    // try {
    // // 密钥长度
    // buffer.buff
    // .writeShort(device.getDeviceKey().getBytes("UTF-8").length);
    // // 密钥
    // buffer.buff.writeBytes(device.getDeviceKey().getBytes("UTF-8"));
    // } catch (UnsupportedEncodingException e) {
    // e.printStackTrace();
    // }
    // // 端口
    // buffer.buff.writeShort(XTUtils.appPort);
    // // 预留
    // buffer.buff.writeByte(0);
    // // 指定超时时间
    // buffer.buff.writeShort(device.getTimeout());
    //
    // SendTask task = new SendTask(buffer, listener, 5);
    //
    // if (listener != null) {
    // // TimerTask timerTask = new TimerTask() {
    // //
    // // @Override
    // // public void run() {
    // // // TODO Auto-generated method stub
    // //
    // // }
    // // };
    // // SendTask. timer.schedule(timerTask, 4000);
    // int pid = XTUtils.getPid();
    // buffer.setMeesagId(pid);
    // DeviceAgent.getInstance().setHandShakeListener(device, listener,
    // pid);
    // }
    // // if (listener != null) {
    // // SubscriptionTemp temp = new SubscriptionTemp();
    // // temp.device = device;
    // // temp.listener = listener;
    // // temp.task = task;
    //
    // // }
    // // else {
    // // task = new SendTask(buffer);
    // // }
    // XlinkUdpService.getInstance().sendPacket(task);
    // }

    // /**
    // * 获取设备订阅认证码 TicKey
    // *
    // * @param device
    // * @param listener
    // */
    // public void sendTicKey(XDevice device, XlinkPacketListener listener) {
    // EncodeBuffer buffer = EncodeBuffer
    // .newSendBuffer(9 + SdkConstants.PROTOCOL_LEN);
    // buffer.setAddress(device.getAddress());
    // buffer.setHeader(SdkConstants.TYPE_TICKEY, 9, false);
    // buffer.buff.writeShort(device.getSessionId());
    // buffer.buff.writeInt(TcpSendPacket.id);
    // buffer.addMeesagId();
    // buffer.buff.writeByte(0);
    // buffer.setObject(device.getMac());
    // SendTask task = new SendTask(buffer, listener, 5);
    // XlinkUdpService.getInstance().sendPacket(task);
    // Log("sendTicKey device：" + device.getMac());
    // }

    // public void sendHandshake(XDevice device) {
    // sendHadshake(device, null);
    // }

    // public void sendSetDevicePoint(XlinkPacketListener listener,
    // XDevice device, int timeout, DataPoint point) {
    //
    //
    // WriteBuffer pointBuf = PacketEncoder.getDataPointByte(ProductManage
    // .getInstance().getFlagsPointSize(device.getProductId()), point);
    // int length = SdkConstants.Send_Set_LEN + pointBuf.array().length;
    // EncodeBuffer buffer = EncodeBuffer.newSendBuffer(length
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setAddress(device.getAddress());
    // buffer.setHeader(SdkConstants.TYPE_SET, length, false);
    // buffer.buff.writeShort(device.getSessionId());
    // buffer.addMeesagId();
    // // 指定set 是设置数据端点
    // buffer.buff.writeByte(XTUtils.setByteBit(1, (byte) 0));
    // buffer.buff.writeBytes(pointBuf.array());
    // SendTask task = new SendTask(buffer, listener, timeout);
    // XlinkUdpService.getInstance().sendPacket(task);
    // }

    // public void sendSetDeviceName(BaseListener listener, XDevice device,
    // byte[] name, int timeout) {
    // // byte[] namebyte = XTUtils.string2buf(name);
    // // 需要多少空间
    // int length = SdkConstants.Send_Set_LEN + SdkConstants.STRING_LEN
    // + name.length;
    // EncodeBuffer buffer = new EncodeBuffer(length
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setHeader(SdkConstants.TYPE_LOCAL_SET, length, false);
    // buffer.buff.writeShort(device.getSessionId());
    // buffer.setMeesagId();
    // /*
    // * 这里设置flags 第一个bit有值表示是设置字符串.
    // */
    // buffer.buff.writeByte(XTUtils.setByteBit(0, (byte) 0));
    // buffer.buff.writeShort(name.length);
    // buffer.buff.writeBytes(name);
    // SendTask task = new SendTask(buffer, listener, timeout);
    // XlinkUdpService.getInstance().sendPacket(task);
    // }

    // public void sendPing(XDevice device) {
    // EncodeBuffer buffer = EncodeBuffer
    // .newSendBuffer(SdkConstants.Send_PING_LEN
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setAddress(device.getAddress());
    // buffer.setHeader(SdkConstants.TYPE_PING, SdkConstants.Send_PING_LEN,
    // false);
    // buffer.buff.writeShort(device.getSessionId());
    // SendTask task = new SendTask(buffer);
    // XlinkUdpService.getInstance().sendPacket(task);
    //
    // }

    private void Log(String text) {
       // MyLog.e("UDPSend", text);
    }

    // public void sendLogout(XDevice device) {
    // if (device.getSessionId() < 0) {
    // return;
    // }
    // EncodeBuffer buffer = EncodeBuffer
    // .newSendBuffer(SdkConstants.Send_BYEBYE_LEN
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setAddress(device.getAddress());
    // buffer.setHeader(SdkConstants.TYPE_BYEBYE,
    // SdkConstants.Send_BYEBYE_LEN, false);
    // buffer.buff.writeShort(device.getSessionId());
    // SendTask task = new SendTask(buffer);
    // XlinkUdpService.getInstance().sendPacket(task);
    // }
}
