package io.xlink.wifi.sdk.tcp;

import java.util.List;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkTcpService;
import io.xlink.wifi.sdk.bean.DataPoint;
import io.xlink.wifi.sdk.encoder.EncodeBuffer;
import io.xlink.wifi.sdk.encoder.PacketEncoder;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.listener.SendPipeListener;
import io.xlink.wifi.sdk.listener.SetDataPointListener;
import io.xlink.wifi.sdk.listener.SetDeviceAccessKeyListener;
import io.xlink.wifi.sdk.listener.SubscribeDeviceListener;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 通过TCP来传递数据
 *
 * @author Liuxy
 * @2015年1月7日上午10:06:20 </br>
 * @ModifiedBy
 */
public class TcpSendPacket {
    private static TcpSendPacket instance;

    // public static int id;
    // public static String keys;

    public static TcpSendPacket getInstance() {
        if (instance == null) {
            instance = new TcpSendPacket();
        }
        // if (XlinkTcpService.getInstance() == null) {
        // throw new NullPointerException(
        // "TcpService instance is null, Can't send Packet ");
        // }
        return instance;
    }

    /*
     * 注册
     */
    public void sendRegister(String uid, String name, String pwd,
                             BaseListener listener) {
        // HttpAgent.getInstance().onRegister(uid, name, pwd, listener);
    }

    public void doLogin(int id, String authorize, BaseListener listener,
                        int timeout) {
        if ((authorize==null)||("".equals(authorize))){
            return;
        }
        EncodeBuffer buffer = PacketEncoder.getInstance().doLoginBuffer(id,
                authorize);
        buffer.setMeesagId(SdkConstants.TYPE_OUTER_LOGIN + "");
        SendTask task = new SendTask(buffer, listener, timeout);
        PacketWriter.getInstance().workerThreadSendPacket(task);
        // XlinkTcpService.getInstance().packetWriter.sendPacket(task);
    }

    public void subscriptionDevice(XDevice device, String key, SubscribeDeviceListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().subscriptionBuffer(device, key, true, listener);
        //订阅包超时时间临时改为20秒
        SendTask task = new SendTask(buffer, listener,20);
        XlinkTcpService.getInstance().sendPacket(task);
    }

    public void subscriptionDevice(XDevice device, int accessKey, SubscribeDeviceListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().subscriptionBuffer(device, accessKey, true, listener);
        //订阅包超时时间临时改为20秒
        SendTask task = new SendTask(buffer, listener,20);
        XlinkTcpService.getInstance().sendPacket(task);
    }


    public void unsubscribeDevice(XDevice device, String key,
                                  SubscribeDeviceListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().subscriptionBuffer(
                device, key, false, listener);
        SendTask task = new SendTask(buffer, listener);
        XlinkTcpService.getInstance().sendPacket(task);

    }

    public void unsubscribeDevice(XDevice device, int accessKey, SubscribeDeviceListener listener) {
        EncodeBuffer buffer = PacketEncoder.getInstance().subscriptionBuffer(device, accessKey, false, listener);
        SendTask task = new SendTask(buffer, listener);
        XlinkTcpService.getInstance().sendPacket(task);

    }

    public int sendPipe(XDevice device, byte flag, byte[] data, SendPipeListener listener, int timeOut) {
        EncodeBuffer buffer = PacketEncoder.getInstance().pipeBuffer(device, flag, data, listener, timeOut);
        SendTask task = new SendTask(buffer, listener,timeOut);
        XlinkTcpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

    public int sendPipe(int deviceId, byte flag, byte[] data, SendPipeListener listener, int timeOut) {
        EncodeBuffer buffer = PacketEncoder.getInstance().pipeBuffer(deviceId, flag, data, listener, timeOut);
        SendTask task = new SendTask(buffer, listener);
        XlinkTcpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

    /**
     * sync pipe 包应答
     * @param deviceId
     * @param responseCode
     * @param timeOut
     * @return
     */
    public int syncPipeResponse(int deviceId,short msgId, byte responseCode,int timeOut){
        EncodeBuffer buffer = PacketEncoder.getInstance().pipeBufferResponse(deviceId,msgId, responseCode, timeOut);
        SendTask task = new SendTask(buffer, null);
        XlinkTcpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

    public SendTask sendPing() {
        EncodeBuffer buffer = PacketEncoder.getInstance().pingBuffer();
        SendTask task = new SendTask(buffer);
        return task;

    }

    public int sendSetPWD(XDevice device, String oldkey, String newkey,
                          SetDeviceAccessKeyListener listener, int timeout) {
        EncodeBuffer buffer = PacketEncoder.getInstance().setPassWord(device,
                oldkey, newkey);
        SendTask task = new SendTask(buffer, listener, timeout);
        XlinkTcpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

    public void sendDisconnect(int reason) {
        EncodeBuffer buffer = PacketEncoder.getInstance().disconnectBuffer(
                (byte) reason);
        final SendTask task = new SendTask(buffer);

        XTUtils.postToWorkerThread(new Runnable() {

            @Override
            public void run() {
                // TODO Auto-generated method stub
                PacketWriter.getInstance().sendTcpData(task);
            }
        });

        // PacketWriter.getInstance().mainThreadSendPacket(task);
    }

    /**
     * 公网发送探测包
     *
     * @param device
     * @param flags
     * @param listener
     * @param timeout
     */
    public void sendProbe(XDevice device, int flags, BaseListener listener,
                          int timeout) {
        EncodeBuffer buffer = PacketEncoder.getInstance().probeDevice(device,
                flags);
        SendTask task = new SendTask(buffer, listener, timeout);
        XlinkTcpService.getInstance().sendPacket(task);
    }

    //V1 弃用
//    public int sendSetDataPoint(XDevice device, DataPoint point,
//                                SetDataPointListener listener) {
//        EncodeBuffer buffer = PacketEncoder.getInstance().setDataPointBuffer(
//                device, point);
//        SendTask task = new SendTask(buffer, listener);
//        XlinkTcpService.getInstance().sendPacket(task);
//        return buffer.getIntMeeesagId();
//    }
    //V2版本数据端点
    public int sendSetDataPoint(XDevice device, List<DataPoint> dataPoints,
                                SetDataPointListener listener) {



        EncodeBuffer buffer = PacketEncoder.getInstance().setDataPointBuffer(device, dataPoints);
        SendTask task = new SendTask(buffer, listener);
        XlinkTcpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }


    public int sendSetDeviceName( XDevice device, byte[] namebytes,BaseListener listener) {
        EncodeBuffer buffer=PacketEncoder.getInstance().renameDeviceOuterBuffer(device,namebytes);
        SendTask task = new SendTask(buffer, listener);
        XlinkTcpService.getInstance().sendPacket(task);
        return buffer.getIntMeeesagId();
    }

    // public void sendHttpHead(BaseListener listener) {
    //
    // XlinkTcpService.getInstance().sendPacket(task);
    // }

    // public void sendPipe(XDevice device, byte[] data,
    // SendPipeListener listener, int timeout) {
    // EncodeBuffer buffer = PacketEncoder.getInstance().pipeBuffer(
    // device.getDeviceId(), (byte) 0, data, listener, timeout);
    // SendTask task = new SendTask(buffer, listener);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }

    // /*
    // * 登录认证
    // */
    // public void doLogin(int id, String authorize, XlinkPacketListener
    // listener,
    // int timeOut) {
    // Log("   doLogin  --   id :" + id + " authorize :" + authorize);
    // byte[] aut = XTUtils.string2buf(authorize);
    // int length = SdkConstants.Send_Login_LEN + aut.length;
    // // new 的空间 协议头+下面数据大小
    // EncodeBuffer buffer =
    // EncodeBuffer.newSendBuffer(SdkConstants.PROTOCOL_LEN
    // + length);
    // // 写头部
    // buffer.setHeader(SdkConstants.TYPE_LOGIN, length, false);
    // buffer.buff.writeByte(XlinkAgent.VERSION);
    // buffer.setDeviceId(id);
    // buffer.buff.writeShort(aut.length);
    // buffer.buff.writeBytes(aut);
    // buffer.buff.writeByte(0);
    // buffer.buff.writeShort(180);
    // SendTask task = new SendTask(buffer, listener, timeOut);
    // XlinkTcpService.getInstance().packetWriter.sendPacket(task);
    // }

    // /*
    // * 公网发送Ping包
    // */
    // public void sendPing() {
    // EncodeBuffer buffer =
    // EncodeBuffer.newSendBuffer(SdkConstants.PROTOCOL_LEN);
    // buffer.setHeader(SdkConstants.TYPE_OuterPing, 0, false);
    // SendTask task = new SendTask(buffer);
    // XlinkTcpService.getInstance().sendPacket(task);
    // Log("   sendPing --    ");
    // }
    //
    // /*
    // * 订阅包
    // */
    // public void sendSubscription(int deviceId, String deviceKey,
    // boolean isSubscription, XlinkPacketListener listener) {
    // Log("send subscription   deviceId :" + deviceId + "是订阅:"
    // + isSubscription + " 如果为true则订阅，false 解除订阅");
    // byte[] bytekey = XTUtils.string2buf(deviceKey);
    // // 加上bytekey长度
    // int length = bytekey.length + SdkConstants.SEND_SUBSCRIPTION_Len;
    // EncodeBuffer buffer =
    // EncodeBuffer.newSendBuffer(SdkConstants.PROTOCOL_LEN
    // + length);
    // buffer.setHeader(SdkConstants.TYPE_SUBSCRIPTION, length, false);
    // buffer.setDeviceId(deviceId);
    // // buffer.buff.writeInt(deviceId);
    // buffer.buff.writeShort(bytekey.length);
    // buffer.buff.writeBytes(bytekey);
    // buffer.addMeesagId();
    // // 这里是订阅
    // if (isSubscription) { // 写第一个bit 为1
    // buffer.buff.writeByte(XTUtils.setByteBit(0, (byte) 0));
    // } else {
    // // 这里是反订阅 //写个空的byte
    // buffer.buff.writeByte((byte) 0);
    // }
    // buffer.setSubscription(isSubscription);
    // SendTask task = new SendTask(buffer, listener, 10);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }
    //
    // /*
    // * 数据透传
    // */
    // public void sendPipe1(int deviceId, byte flag, byte[] payload,
    // XlinkPacketListener listener, int timeOut) {
    // int length = payload.length + SdkConstants.send_pipe;
    // EncodeBuffer buffer =
    // EncodeBuffer.newSendBuffer(SdkConstants.PROTOCOL_LEN
    // + length);
    // buffer.setHeader(SdkConstants.TYPE_Outer_PIPE, length, false);
    // buffer.setDeviceId(deviceId);
    // buffer.addMeesagId();
    // buffer.buff.writeByte(flag);
    // buffer.buff.writeBytes(payload);
    // SendTask task = new SendTask(buffer, listener, timeOut);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }

    // /*
    // * 数据透传
    // */
    // public void sendPipe2(int deviceId, byte flag, byte[] payload,
    // XlinkPacketListener listener, int timeOut) {
    // int length = payload.length + SdkConstants.send_pipe;
    // EncodeBuffer buffer =
    // EncodeBuffer.newSendBuffer(SdkConstants.PROTOCOL_LEN
    // + length);
    // buffer.setHeader(SdkConstants.TYPE_PIPE_2, length, false);
    // buffer.setDeviceId(deviceId);
    // buffer.addMeesagId();
    // buffer.buff.writeByte(flag);
    // buffer.buff.writeBytes(payload);
    // SendTask task = new SendTask(buffer, listener, timeOut);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }
    //
    /*
     * // * 设置包 //
     */
    // public void sendSet(XDevice device, DataPoint point,
    // XlinkPacketListener listener, int timeOut) {
    // WriteBuffer pointBuf = PacketEncoder.getDataPointByte(ProductManage
    // .getInstance().getFlagsPointSize(device.getProductId()), point);
    //
    // int length = SdkConstants.send_OuterSet_len + pointBuf.array().length;
    // EncodeBuffer buffer = EncodeBuffer.newSendBuffer(length
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setHeader(SdkConstants.TYPE_OuterSET, length, false);
    // buffer.setDeviceId(device.getDeviceId());
    // buffer.addMeesagId();
    // // 指定set 是设置数据端点
    // buffer.buff.writeByte(XTUtils.setByteBit(1, (byte) 0));
    // buffer.buff.writeBytes(pointBuf.array());
    // SendTask task = new SendTask(buffer, listener, timeOut);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }
    //
    // /*
    // * 设置名称包
    // */
    // public void sendDeviceName(XDevice device, byte[] name,
    // XlinkPacketListener listener, int timeOut) {
    // int length = SdkConstants.send_OuterSet_len + name.length + 2;
    // EncodeBuffer buffer = EncodeBuffer.newSendBuffer(length
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setHeader(SdkConstants.TYPE_OuterSET, length, false);
    // buffer.setDeviceId(device.getDeviceId());
    // buffer.addMeesagId();
    // // 指定set 是设置名称
    // buffer.buff.writeByte(XTUtils.setByteBit(0, (byte) 0));
    // buffer.buff.writeShort(name.length);
    // buffer.buff.writeBytes(name);
    // SendTask task = new SendTask(buffer, listener, timeOut);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }
    //
    // public void sendProbe(final XDevice device) {
    // EncodeBuffer buffer = EncodeBuffer
    // .newSendBuffer(SdkConstants.Send_OuterProbe_LEN
    // + SdkConstants.PROTOCOL_LEN);
    // buffer.setHeader(SdkConstants.TYPE_Outer_PROBE,
    // SdkConstants.Send_OuterProbe_LEN, false);
    // buffer.setDeviceId(device.getDeviceId());
    // buffer.addMeesagId();
    // buffer.buff.writeByte(0);
    // SendTask task = new SendTask(buffer, new XlinkPacketListener() {
    //
    // @Override
    // public void onResponse(ReceiveResponse receiveBind) {
    //
    // // TODO 暂时不处理
    // // if (device.getState() != Constants.DEVICE_STATE_Inner) {
    // // device.setState(Constants.DEVICE_STATE_OFFLINE);
    // // // }
    // // Log("sendProbe  err  code :" + receiveBind.code);
    // }
    // }, 10);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }

    // /*
    // * 断开包
    // */
    // public void sendDisconnect(byte reason) {
    // Log("tcp sendDisconnect  reason :" + reason);
    // EncodeBuffer buffer = EncodeBuffer
    // .newSendBuffer(1 + SdkConstants.PROTOCOL_LEN);
    // buffer.setHeader(SdkConstants.TYPE_Outer_DISCONNECT, 1, false);
    // buffer.buff.writeByte(reason);
    // SendTask task = new SendTask(buffer);
    // XlinkTcpService.getInstance().sendPacket(task);
    // }

    private void Log(String text) {
        MyLog.e("TCPSend", text);
    }
}
