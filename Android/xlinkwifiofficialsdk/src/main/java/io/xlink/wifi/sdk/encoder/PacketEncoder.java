package io.xlink.wifi.sdk.encoder;

import java.net.InetAddress;
import java.util.List;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.bean.DataPoint;
import io.xlink.wifi.sdk.buffer.WriteBuffer;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.manage.ProductManage;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 封包操作
 *
 * @author Liuxy
 * @2015年3月6日上午11:25:36 </br>
 * @explain
 */
public class PacketEncoder {

    private static PacketEncoder instance;

    public static PacketEncoder getInstance() {
        if (instance == null) {
            instance = new PacketEncoder();
        }
        return instance;

    }

    /**
     * 发送handshake 包
     *
     * @param device
     * @param password
     * @return
     */
    public EncodeBuffer handshakeBuffer(XDevice device, String password) {

        EncodeBuffer buffer = new EncodeBuffer(
                SdkConstants.LENGTH_LOCAL_HANDSHAKE,
                SdkConstants.TYPE_LOCAL_HANDSHAKE, false);
        buffer.setDevice(device);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());
        // 设置mac地址为 消息id
        buffer.setMeesagId(device.getMacAddress());

        buffer.buff.writeByte(device.getVersion());
        // 密钥
        buffer.buff.writeBytes(XTUtils.hashAuth(password));
        // 端口
        buffer.buff.writeShort(XlinkProperty.APP_PORT);
        // 预留参数
        buffer.buff.writeByte(0);
        // 指定超时时间
        buffer.buff.writeShort(device.getTimeout());
        return buffer;

    }

    /**
     * 发送handshake 包
     *
     * @param device
     * @param accessKey
     * @return
     */
    public EncodeBuffer handshakeBuffer(XDevice device, int accessKey) {
        int len = SdkConstants.LENGTH_LOCAL_HANDSHAKE;

        if (device.getVersion() >= 3) {
            len = SdkConstants.LENGTH_LOCAL_HANDSHAKE + 2;
        }
        EncodeBuffer buffer = new EncodeBuffer(len, SdkConstants.TYPE_LOCAL_HANDSHAKE, false);
        buffer.setDevice(device);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());


        buffer.buff.writeByte(device.getVersion());

        if (device.getVersion() >= 3) {
            //V3加MESSAGEID
            buffer.setMeesagId();
        } else {
            // 设置mac地址为 消息id
            buffer.setMeesagId(device.getMacAddress());
        }
        //AccessKey MD5
        buffer.buff.writeBytes(XTUtils.MD5byte(accessKey));
        // 端口
        buffer.buff.writeShort(XlinkProperty.APP_PORT);
        // 预留参数
        buffer.buff.writeByte(0);
        // 指定超时时间
        buffer.buff.writeShort(device.getTimeout());
        return buffer;

    }

    public EncodeBuffer encodeSetLocalDatapoint(XDevice device,
                                                DataPoint[] points) {
        int len = SdkConstants.LENGTH_LOCAL_SET;
        // 获取当前产品id的flags的长度,<8+1位
        int flagsLen = ProductManage.getInstance().getFlagsPointSize(
                device.getProductId());
        int point_size = 0;
        for (DataPoint point : points) {

        }
        EncodeBuffer buffer = new EncodeBuffer(len,
                SdkConstants.TYPE_LOCAL_SET, false);

        return buffer;
    }

    public EncodeBuffer pipeLocalBuffer(XDevice device, byte flag, byte[] data) {

        int len = SdkConstants.LENGTH_LOCAL_PIPE + data.length;
        EncodeBuffer buffer = new EncodeBuffer(len,
                SdkConstants.TYPE_LOCAL_PIPE, false);
        buffer.setDevice(device);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.buff.writeShort(device.getSessionId());
        buffer.setMeesagId();
        buffer.buff.writeByte(flag);
        buffer.buff.writeBytes(data);
        return buffer;
    }

    public void sendLocalProbe(XDevice device, BaseListener listener) {
        EncodeBuffer buffer = new EncodeBuffer(SdkConstants.LENGTH_LOCAL_PROBE,
                SdkConstants.TYPE_LOCAL_PROBE, false);
        buffer.setDevice(device);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.buff.writeShort(device.getSessionId());
        buffer.buff.writeByte(0);
        SendTask task = new SendTask(buffer, listener);
        XlinkUdpService.getInstance().sendPacket(task);

    }

    public EncodeBuffer setLocalPassWord(XDevice device, String oldkey, String newkey) {
        EncodeBuffer buffer = new EncodeBuffer(
                SdkConstants.LENGTH_LOCAL_SETPWD, SdkConstants.TYPE_LOCAL_SPW,
                false);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.setDevice(device);
        buffer.setMeesagId();
        buffer.buff.writeByte(0);
        buffer.buff.writeShort(XlinkProperty.APP_PORT);
        buffer.buff.writeBytes(XTUtils.hashAuth(oldkey));
        buffer.buff.writeBytes(XTUtils.hashAuth(newkey));
        return buffer;
    }

    public EncodeBuffer setLocalAccessKey(XDevice device, int accessKey) {
        EncodeBuffer buffer = new EncodeBuffer(SdkConstants.LENGTH_LOCAL_SETACK, SdkConstants.TYPE_LOCAL_SETACK, false);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.setDevice(device);
        buffer.setMeesagId();
        buffer.buff.writeByte(0);
        buffer.buff.writeShort(XlinkProperty.APP_PORT);
        buffer.buff.writeInt(accessKey);
        return buffer;
    }


    public EncodeBuffer getDeviceSubKey(XDevice device, int accessKey) {
        EncodeBuffer buffer = new EncodeBuffer(SdkConstants.LENGTH_LOCAL_GETSUBKEY, SdkConstants.TYPE_LOCAL_GETSUBKEY, false);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.setDevice(device);
        buffer.buff.writeByte(device.getVersion());
        buffer.setMeesagId();
        buffer.buff.writeBytes(XTUtils.MD5byte(accessKey));
        buffer.buff.writeByte(0);
        return buffer;
    }

    public EncodeBuffer setPassWord(XDevice device, String oldkey, String newkey) {
        EncodeBuffer buffer = new EncodeBuffer(
                SdkConstants.LENGTH_OUTER_SETPWD,
                SdkConstants.TYPE_OUTER_SETPWD, false);
        buffer.setDevice(device);
        buffer.buff.writeInt(device.getDeviceId());
        buffer.setMeesagId();
        buffer.buff.writeByte(0);
        buffer.buff.writeBytes(XTUtils.hashAuth(oldkey));
        buffer.buff.writeBytes(XTUtils.hashAuth(newkey));
        return buffer;
    }

    public EncodeBuffer scanBuffer(int type, String text) {
        // WriteBuffer writeBuffer = WriteBuffer
        // .newByteBuf(Constants.Send_SCAN_LEN);
        byte[] msg;
        if (type == SdkConstants.SCNA_MAC) {
            msg = XTUtils.MacToByteArray(text);
        } else {
            msg = XTUtils.string2buf(text);
        }

        int len = SdkConstants.LENGTH_LOCAL_SCAN + msg.length;
        EncodeBuffer buffer = new EncodeBuffer(len, SdkConstants.TYPE_LOCAL_SCAN, false);
        buffer.setAddress(XTUtils.newBroadcastInetAddress());
        // 版本
        buffer.buff.writeByte(XlinkProperty.VERSION);
        // 监听端口
        buffer.buff.writeShort(XlinkProperty.APP_PORT);
        byte flag = 0;
        if (type == SdkConstants.SCNA_MAC) {
            flag = XTUtils.setByteBit(0, flag);
            flag = XTUtils.setByteBit(4, flag);
        } else if (type == SdkConstants.SCNA_PRODUCT) {
            flag = XTUtils.setByteBit(1, flag);
        }
        // // 预留
        buffer.buff.writeByte(flag);
        buffer.buff.writeBytes(msg);
        return buffer;

    }

    public EncodeBuffer scanBuffer(XDevice device, int type) {
        // WriteBuffer writeBuffer = WriteBuffer
        // .newByteBuf(Constants.Send_SCAN_LEN);
        byte[] msg;
        if (type == SdkConstants.SCNA_MAC) {
            msg = XTUtils.MacToByteArray(device.getMacAddress());
        } else {
            msg = XTUtils.string2buf(device.getMacAddress());
        }

        int len = SdkConstants.LENGTH_LOCAL_SCAN + msg.length;
        if (device.getVersion() >= 3) {
            len = len + 2;//加2个字节MAC长度
        }
        EncodeBuffer buffer = new EncodeBuffer(len, SdkConstants.TYPE_LOCAL_SCAN, false);
        buffer.setAddress(XTUtils.newBroadcastInetAddress());
        // 版本
        buffer.buff.writeByte(XlinkProperty.VERSION);
        // 监听端口
        buffer.buff.writeShort(XlinkProperty.APP_PORT);
        byte flag = 0;
        if (type == SdkConstants.SCNA_MAC) {
            flag = XTUtils.setByteBit(0, flag);
            flag = XTUtils.setByteBit(4, flag);
        } else if (type == SdkConstants.SCNA_PRODUCT) {
            flag = XTUtils.setByteBit(1, flag);
        }
        // // 预留
        buffer.buff.writeByte(flag);
        if (device.getVersion() >= 3) {
            //V3版本支持不定长MAC， 需要加MAC长度
            buffer.buff.writeShort(msg.length);
        }
        buffer.buff.writeBytes(msg);
        return buffer;

    }

    // 默认 msgId为999;
    public EncodeBuffer sendHttpHead(BaseListener listener) {
        byte[] data = XTUtils.string2buf(XlinkProperty.getHttpHead());
        WriteBuffer write = new WriteBuffer(data.length);
        write.writeBytes(data);
        EncodeBuffer buffer = new EncodeBuffer(write);
        buffer.setMeesagId(SdkConstants.HTTP_TASK_MSGID + "");
        return buffer;
    }

    //    public EncodeBuffer setDataPointLocalBuffer(XDevice device, DataPoint point) {
//        WriteBuffer pointBuf = PacketEncoder.getDataPointByte(ProductManage
//                .getInstance().getFlagsPointSize(device.getProductId()), point);
//        int length = SdkConstants.LENGTH_LOCAL_SET + pointBuf.array().length;
//        EncodeBuffer buffer = new EncodeBuffer(length, SdkConstants.TYPE_LOCAL_SET, false);
//        buffer.setDevice(device);
//        buffer.setAddress(device.getAddress());
//        buffer.buff.writeShort(device.getSessionId());
//        buffer.setMeesagId();
//        // 指定set 是设置数据端点
//        buffer.buff.writeByte(XTUtils.setByteBit(1, (byte) 0));
//        buffer.buff.writeBytes(pointBuf.array());
//        return buffer;
//    }
    public EncodeBuffer setDataPointLocalBuffer(XDevice device, List<DataPoint> dataPoints) {
        WriteBuffer pointBuf = PacketEncoder.getDataPointByte(dataPoints);
        int length = SdkConstants.LENGTH_LOCAL_SET + pointBuf.array().length;
        EncodeBuffer buffer = new EncodeBuffer(length, SdkConstants.TYPE_LOCAL_SET, false);
        buffer.setDevice(device);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.buff.writeShort(device.getSessionId());
        buffer.setMeesagId();
        // 指定set 是设置数据端点
        byte flag=6;
        buffer.buff.writeByte(flag);
        buffer.buff.writeBytes(pointBuf.array());
        return buffer;
    }

    public EncodeBuffer setDataPointBuffer(XDevice device, List<DataPoint> dataPoints) {
        WriteBuffer pointBuf = PacketEncoder.getDataPointByte(dataPoints);
        int length = SdkConstants.LENGTH_OUTER_SET + pointBuf.array().length;
        EncodeBuffer buffer = new EncodeBuffer(length, SdkConstants.TYPE_OUTER_SET, false);
        buffer.setDevice(device);
        // 这里是写id
        buffer.buff.writeInt(device.getDeviceId());
        buffer.setMeesagId();
        // 指定set 是设置数据端点
        byte flag=6;
        buffer.buff.writeByte(flag);
        buffer.buff.writeBytes(pointBuf.array());

        return buffer;
    }
//    public EncodeBuffer setDataPointBuffer(XDevice device, DataPoint point) {
//        WriteBuffer pointBuf = PacketEncoder.getDataPointByte(ProductManage
//                .getInstance().getFlagsPointSize(device.getProductId()), point);
//
//        int len = SdkConstants.LENGTH_OUTER_SET + pointBuf.array().length;
//        EncodeBuffer buffer = new EncodeBuffer(len,
//                SdkConstants.TYPE_OUTER_SET, false);
//        buffer.setDevice(device);
//        // 这里是写id
//        buffer.buff.writeInt(device.getDeviceId());
//        buffer.setMeesagId();
//        // 指定set 是设置数据端点
//        buffer.buff.writeByte(XTUtils.setByteBit(1, (byte) 0));
//        buffer.buff.writeBytes(pointBuf.array());
//
//        return buffer;
//    }

    public EncodeBuffer pingLocalBuffer(XDevice device) {
        EncodeBuffer buffer = new EncodeBuffer(SdkConstants.LENGTH_LOCAL_PING,
                SdkConstants.TYPE_LOCAL_PING, false);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.setDevice(device);
        buffer.buff.writeShort(device.getSessionId());
        return buffer;
    }

    public EncodeBuffer byebyeBuffer(XDevice device) {
        if (device.getSessionId() < 0) {
            return null;
        }
        EncodeBuffer buffer = new EncodeBuffer(
                SdkConstants.LENGTH_LOCAL_BYEBYE,
                SdkConstants.TYPE_LOCAL_BYEBYE, false);
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.setDevice(device);
        buffer.buff.writeShort(device.getSessionId());
        return buffer;
    }


    /**
     * 设备重命名(内网)
     * @return
     */
    public EncodeBuffer renameDeviceLocalBuffer(XDevice device,byte[] namesbyte){

        int length = SdkConstants.LENGTH_LOCAL_SET+2+ namesbyte.length;
        EncodeBuffer buffer = new EncodeBuffer(length,SdkConstants.TYPE_LOCAL_SET,false);
        buffer.setDevice(device);
        // 这里是写id
        buffer.setAddress(device.getAddress());
        buffer.setPort(device.getPort());

        buffer.buff.writeShort(device.getSessionId());
        buffer.setMeesagId();

        buffer.buff.writeByte(XTUtils.setByteBit(0, (byte) 0));
        buffer.buff.writeShort(namesbyte.length);
        buffer.buff.writeBytes(namesbyte);
        return buffer;
    }

    /**
     * 设备重命名(云端)
     * @param device
     * @param namesbyte
     * @return
     */
    public EncodeBuffer renameDeviceOuterBuffer(XDevice device,byte[] namesbyte){

        int length = SdkConstants.LENGTH_OUTER_SET +2+ namesbyte.length;
        EncodeBuffer buffer = new EncodeBuffer(length,SdkConstants.TYPE_OUTER_SET,false);
        buffer.setDevice(device);

        buffer.buff.writeInt(device.getDeviceId());
        buffer.setMeesagId();

        buffer.buff.writeByte(XTUtils.setByteBit(0, (byte) 0));
        buffer.buff.writeShort(namesbyte.length);
        buffer.buff.writeBytes(namesbyte);
        return buffer;
    }


    public void Log(String text) {
        MyLog.e("PacketEncoder", text + "");
    }

//    public static Object parseValue(ReadBuffer dataBuf, int type) {
//        Object ob = null;
//        switch (type) {
//            case XlinkCode.POINT_TYPE_SHORT:
//                ob = dataBuf.readShort();
//                break;
//            case XlinkCode.POINT_TYPE_INT:
//                ob = dataBuf.readInt();
//                break;
//            case XlinkCode.POINT_TYPE_BYTE:
//                ob = dataBuf.readByte();
//                break;
//            case XlinkCode.POINT_TYPE_STRING:
//                int size = dataBuf.readShort();
//                String data = new String(dataBuf.readBytes(size),
//                        Charset.forName(XTUtils.ENCODING));
//                ob = data;
//                break;
//
//            default:
//                break;
//        }
//        return ob;
//    }

//    /**
//     * 把外面传入的obj类型转化成 该端点 的值类型(如果错误，返回null)
//     *
//     * @param object
//     * @param point
//     * @return
//     */
//    public static DataPoint ob2value(Object object, DataPoint point) {
//        Object value = null;
//        try {
//            switch (point.getType()) {
//                case XlinkCode.POINT_TYPE_SHORT:
//                    value = (Short) object;
//                    break;
//                case XlinkCode.POINT_TYPE_INT:
//                    value = (Integer) object;
//                    break;
//                case XlinkCode.POINT_TYPE_BYTE:
//                    value = (Byte) object;
//                    break;
//                case XlinkCode.POINT_TYPE_STRING:
//                    value = (String) object;
//                    break;
//                default:
//                    break;
//            }
//            point.setValue(value);
//            return point;
//        } catch (Exception e) {
//            return null;
//        }
//
//    }

//    public static WriteBuffer writeValue(WriteBuffer buf, int type, Object value) {
//        switch (type) {
//            case XlinkCode.POINT_TYPE_SHORT:
//                buf.writeShort((Integer) value);
//                break;
//            case XlinkCode.POINT_TYPE_INT:
//                buf.writeInt((Integer) value);
//                break;
//            case XlinkCode.POINT_TYPE_BYTE:
//                buf.writeByte((Byte) value);
//                break;
//            case XlinkCode.POINT_TYPE_STRING:
//                int size = value.toString().getBytes().length;
//                buf.writeShort(size);
//                buf.writeBytes(value.toString().getBytes());
//                break;
//
//            default:
//                break;
//        }
//        return buf;
//    }

    /*
     * 登录认证
     */
    public EncodeBuffer doLoginBuffer(int id, String authorize) {
        Log("   doLogin  --   id :" + id + " authorize :" + authorize);

        byte[] aut = XTUtils.string2buf(authorize);
        int length = SdkConstants.LENGTH_OUTER_LOGIN + aut.length;

        // new 的空间 协议头+下面数据大小
        EncodeBuffer buffer = new EncodeBuffer(length, SdkConstants.TYPE_OUTER_LOGIN, false);
        buffer.buff.writeByte(XlinkProperty.VERSION);
        buffer.buff.writeInt(id);
        buffer.buff.writeShort(aut.length);
        buffer.buff.writeBytes(aut);
        buffer.buff.writeByte(0);
        buffer.buff.writeShort(XlinkProperty.KEEPALIVE_SERVER_TIMEOUT);
        return buffer;
    }

    /*
     * 公网发送Ping包
     */
    public EncodeBuffer pingBuffer() {
        EncodeBuffer buffer = new EncodeBuffer(0, SdkConstants.TYPE_OUTER_PING,
                false);
        return buffer;
    }

    /*
     * 订阅包
     */
    public EncodeBuffer subscriptionBuffer(XDevice device, String deviceKey, boolean isSubscription, BaseListener listener) {
        byte[] pidbyte = XTUtils.string2buf(device.getProductId());

        byte[] byteMac = XTUtils.MacToByteArray(device.getMacAddress());

        byte[] bytekey = XTUtils.hashAuth(deviceKey);

        EncodeBuffer buffer;
        byte falg = 0x00;
        // 加上bytekey长度
        if (XlinkProperty.VERSION < 3) {
            int len =SdkConstants.LENGTH_OUTER_SUBSCRIPTION+byteMac.length;
            buffer = new EncodeBuffer(len, SdkConstants.TYPE_OUTER_SUBSCRIPTION, false);
            // buffer.setHeader(SdkConstants.TYPE_SUBSCRIPTION,
            // SdkConstants.SEND_SUBSCRIPTION_Len, false);
            buffer.setDevice(device);
            buffer.buff.writeShort(pidbyte.length);
            buffer.buff.writeBytes(pidbyte);
            buffer.buff.writeBytes(byteMac);
            buffer.buff.writeBytes(bytekey);
            buffer.setMeesagId();
            // 这里是订阅
            if (isSubscription) { // 写第一个bit 为1
                falg = 0x03;
            } else {
                // 这里是反订阅 //写个空的byte
                falg = 0x02;
            }
        } else {
            //V3版本
            int len =SdkConstants.LENGTH_OUTER_SUBSCRIPTION+byteMac.length+2;
            buffer = new EncodeBuffer(len, SdkConstants.TYPE_OUTER_SUBSCRIPTION, false);
            // buffer.setHeader(SdkConstants.TYPE_SUBSCRIPTION,
            // SdkConstants.SEND_SUBSCRIPTION_Len, false);
            buffer.setDevice(device);
            buffer.buff.writeShort(pidbyte.length);
            buffer.buff.writeBytes(pidbyte);
            buffer.buff.writeShort(byteMac.length);
            buffer.buff.writeBytes(byteMac);
            buffer.buff.writeBytes(bytekey);
            buffer.setMeesagId();

            // 这里是订阅
            /**
             * Bit 0：表示订阅（1）反订阅（0）
             Bit 1：表示使用AccessKey认证。
             Bit 2：表示使用SubKey认证。（SubKey和AccessKey只能选一个）
             Bit 3~7：预留
             */
            if (device.getVersion() >= 3) {
                if (isSubscription) { // 写第一个bit 为1
                    falg = 0x05;
                } else {
                    // 这里是反订阅 //写个空的byte
                    falg = 0x04;
                }
            } else {
                if (isSubscription) { // 写第一个bit 为1
                    falg = 0x03;
                } else {
                    // 这里是反订阅 //写个空的byte
                    falg = 0x02;
                }
            }
        }

        buffer.buff.writeByte(falg);
        return buffer;
    }

    /*
  * 订阅包
  */
    public EncodeBuffer subscriptionBuffer(XDevice device, int accessKey, boolean isSubscription, BaseListener listener) {
        byte[] pidbyte = XTUtils.string2buf(device.getProductId());

        byte[] byteMac = XTUtils.MacToByteArray(device.getMacAddress());

        byte[] bytekey = XTUtils.MD5byte(accessKey);
        EncodeBuffer buffer;
        byte falg = 0x00;
        // 加上bytekey长度
        if (XlinkProperty.VERSION < 3) {
            int len =SdkConstants.LENGTH_OUTER_SUBSCRIPTION+byteMac.length;
            buffer = new EncodeBuffer(len, SdkConstants.TYPE_OUTER_SUBSCRIPTION, false);
            // buffer.setHeader(SdkConstants.TYPE_SUBSCRIPTION,
            // SdkConstants.SEND_SUBSCRIPTION_Len, false);
            buffer.setDevice(device);
            buffer.buff.writeShort(pidbyte.length);
            buffer.buff.writeBytes(pidbyte);
            buffer.buff.writeBytes(byteMac);
            buffer.buff.writeBytes(bytekey);
            buffer.setMeesagId();
            // 这里是订阅
            if (isSubscription) { // 写第一个bit 为1
                falg = 0x03;
            } else {
                // 这里是反订阅 //写个空的byte
                falg = 0x02;
            }
        } else {
            //V3版本
            int len =SdkConstants.LENGTH_OUTER_SUBSCRIPTION+byteMac.length+2;
            buffer = new EncodeBuffer(len, SdkConstants.TYPE_OUTER_SUBSCRIPTION, false);
            // buffer.setHeader(SdkConstants.TYPE_SUBSCRIPTION,
            // SdkConstants.SEND_SUBSCRIPTION_Len, false);
            buffer.setDevice(device);
            buffer.buff.writeShort(pidbyte.length);
            buffer.buff.writeBytes(pidbyte);
            buffer.buff.writeShort(byteMac.length);
            buffer.buff.writeBytes(byteMac);
            buffer.buff.writeBytes(bytekey);
            buffer.setMeesagId();

            // 这里是订阅
            /**
             * Bit 0：表示订阅（1）反订阅（0）
             Bit 1：表示使用AccessKey认证。
             Bit 2：表示使用SubKey认证。（SubKey和AccessKey只能选一个）
             Bit 3~7：预留
             */
            if (device.getVersion() >= 3) {
                if (isSubscription) { // 写第一个bit 为1
                    falg = 0x05;
                } else {
                    // 这里是反订阅 //写个空的byte
                    falg = 0x04;
                }
            } else {
                if (isSubscription) { // 写第一个bit 为1
                    falg = 0x03;
                } else {
                    // 这里是反订阅 //写个空的byte
                    falg = 0x02;
                }
            }
        }

        buffer.buff.writeByte(falg);
        return buffer;
    }

    /*
     * 数据透传
     */
    public EncodeBuffer pipeBuffer(XDevice device, byte flag, byte[] data, BaseListener listener, int timeOut) {
        int length = data.length + SdkConstants.LENGTH_OUTER_PIPE;
        EncodeBuffer buffer = new EncodeBuffer(length, SdkConstants.TYPE_OUTER_PIPE, false);
        buffer.setDevice(device);
        buffer.buff.writeInt(device.getDeviceId());
        buffer.setMeesagId();
        buffer.buff.writeByte(flag);
        buffer.buff.writeBytes(data);
        return buffer;
    }

    /*
     * 数据透传
     */
    public EncodeBuffer pipeBuffer(int id, byte flag, byte[] data, BaseListener listener, int timeOut) {
        int length = data.length + SdkConstants.LENGTH_OUTER_PIPE;
        EncodeBuffer buffer = new EncodeBuffer(length, SdkConstants.TYPE_OUTER_PIPE, false);
        buffer.buff.writeInt(id);
        buffer.setMeesagId();
        buffer.buff.writeByte(flag);
        buffer.buff.writeBytes(data);
        return buffer;
    }

    /*
    * 数据透传回包
    */
    public EncodeBuffer pipeBufferResponse(int id,int messageId, byte code, int timeOut) {
        int length = SdkConstants.LENGTH_OUTER_PIPE_RESPONSE;
        EncodeBuffer buffer = new EncodeBuffer(length, SdkConstants.TYPE_OUTER_PIPE, true);
        buffer.buff.writeInt(id);
        buffer.buff.writeShort(messageId);
        buffer.setMeesagId(messageId+"");//设置messageId
        buffer.buff.writeByte(code);
        return buffer;
    }

    /*
     * 断开包
     */
    public EncodeBuffer disconnectBuffer(byte reason) {
        Log("tcp sendDisconnect  reason :" + reason);
        EncodeBuffer buffer = new EncodeBuffer(
                SdkConstants.LENGTH_OUTER_DISCONNECT,
                SdkConstants.TYPE_OUTER_DISCONNECT, false);
        buffer.buff.writeByte(reason);
        return buffer;
    }

    public EncodeBuffer responseLocalPipe(int msgId, int code,
                                          InetAddress address) {
        // 构建回包
        EncodeBuffer buffer = new EncodeBuffer(
                SdkConstants.LENGTH_LOCAL_response_PIPE,
                SdkConstants.TYPE_LOCAL_PIPE, true);
        buffer.setAddress(address);
        buffer.buff.writeShort(msgId);
        buffer.buff.writeByte(code);

        return buffer;

    }

    public EncodeBuffer probeDevice(XDevice device, int flags) {
        // 构建回包
        EncodeBuffer buffer = new EncodeBuffer(SdkConstants.LENGTH_OUTER_PROBE,
                SdkConstants.TYPE_OUTER_PROBE, false);
        buffer.setDevice(device);
        buffer.buff.writeInt(device.getDeviceId());
        buffer.setMeesagId();
        buffer.buff.writeByte(flags);

        return buffer;
    }

    /**
     * 获取端点的Bytes数据
     *
     * @param dataPoints 需要封装的端点
     * @return 该数据端点封装好的byte
     */
    public static WriteBuffer getDataPointByte(List<DataPoint> dataPoints) {
        WriteBuffer buff = new WriteBuffer(1000);
        for (DataPoint dataPoint : dataPoints) {
            buff.writeBytes(dataPoint.getByteValue());
        }

        WriteBuffer writeBuffer = new WriteBuffer(buff.getIndex());
        byte[] bytes = new byte[buff.getIndex()];
        System.arraycopy(buff.array(), 0, bytes, 0, buff.getIndex());
        writeBuffer.writeBytes(bytes);
        return writeBuffer;
    }

    // public void subscriptionDevice(final XlinkPacketListener listener,
    // XDevice dev, XDevice oldDev) {
    //
    // // 如果该设备已经在内网订阅成功。
    // if (dev != null) {
    // // 如果设备已经订阅成功
    // if (dev.isSubscription() && dev.getDeviceId() != 0) {
    // Log("该设备已经订阅成功..code" + ResponseCode.SUB_All_SUCCEED);
    // listener.onResponse(new ReceiveResponse(
    // ResponseCode.SUB_All_SUCCEED));
    // } else {
    // subDevice(dev, listener, false);
    // }
    // // 未订阅在内网，发送握手，看设备是否在线。
    // } else {
    // DeviceManage.getInstance().addDevice(oldDev);
    // Log("设备初次订阅 发送 握手包 ,");
    // UdpSendPacket.getInstance().sendHandshake(oldDev,
    // new XlinkPacketListener() { // 该监听器已经在解析握手包 封装过，可以直接回调订阅状态。
    //
    // @Override
    // public void onResponse(ReceiveResponse receiveBind) {
    // XDevice device = DeviceManage.getInstance()
    // .getDevice(receiveBind.msg);
    // if (receiveBind.code == SdkConstants.SERVER_CODE_SUCCEED) {
    // subDevice(device, listener, true);
    // } else {
    // if (device.getSessionId() == -1) {
    // DeviceManage.getInstance().removeDevice(
    // device.getMac());
    // listener.onResponse(receiveBind);
    // }
    // }
    // // 返回给外部调用者.
    //
    // }
    // });
    // }
    // }
    //
    // private void subDevice(XDevice oldDevice,
    // final XlinkPacketListener listener, boolean isNotification) {
    // final XDevice device = DeviceManage.getInstance().getDevice(
    // oldDevice.getMac());
    // // TODO 这里只操作 发送handShake的监听器,而不操作 sub 的监听器，统一扔给外围处理
    // if (isNotification) {
    // XlinkDeviceDispatcher.dispatchHandshake(device);
    // }
    // // temp.listener.onResponse(new ReceiveBind(code));
    // if (XlinkTcpService.isConnected() && device.getDeviceId() != 0) {
    // UdpSendPacket.getInstance().sendTicKey(device,
    // new XlinkPacketListener() {
    //
    // @Override
    // public void onResponse(ReceiveResponse receiveBind) {
    // switch (receiveBind.code) {
    // // 获取key成功
    // case SdkConstants.SERVER_CODE_SUCCEED:
    // Log("read key 成功..发送订阅包");
    // TcpSendPacket.getInstance().sendSubscription(
    // device.getDeviceId(), receiveBind.msg,
    // true, new XlinkPacketListener() {
    //
    // @Override
    // public void onResponse(
    // ReceiveResponse receive) {
    // if (receive.code == SdkConstants.SERVER_CODE_SUCCEED) {
    // receive.code = ResponseCode.SUB_All_SUCCEED;
    // } else {
    // receive.code = ResponseCode.SUB_INNER_SUCCEED;
    // }
    //
    // listener.onResponse(receive);
    // }
    // });
    // break;
    // default:
    // Log("获取设备订阅Key 失败 code：" + receiveBind.code);
    // receiveBind.code = ResponseCode.SUB_INNER_SUCCEED;
    // listener.onResponse(receiveBind);
    // break;
    // }
    //
    // }
    // });
    // // // 如果有公网，就向公网发送,但是不确保能在公网订阅成功. 把监听器给公网
    // // TcpSendPacket.getInstance().sendSubscription(dev.getDeviceId(),
    // // dev.getDeviceKey(), true, temp.task.getListener());
    // } else {
    // // 如果没公网，就只发送内网订阅成功.
    // listener.onResponse(new ReceiveResponse(
    // ResponseCode.SUB_INNER_SUCCEED));
    // }
    //
    // }

//    /**
//     * 获取端点的Bytes数据
//     *
//     * @param flagsSzie 端点flags 的大小
//     * @param point     需要封装的端点
//     * @return 该数据端点封装好的byte
//     */
//    @Deprecated
//    public static WriteBuffer getDataPointByte(int flagsSzie, DataPoint point) {
//
//        WriteBuffer buff = new WriteBuffer(flagsSzie + getValueSize(point));
//        // ByteBuf buff = Unpooled.buffer(flagsSzie + point.getValueSize());
//        int i = 1;
//        while (i <= flagsSzie) {
//            if (getBitIndex(point.getIndex()) == i) {
//                buff.writeByte(XTUtils.setByteBit(point.getIndex() % 8, (byte) 0));
//            } else {
//                buff.writeByte((byte) 0);
//            }
//            i++;
//        }
//
//        buff = writeValue(buff, point.getType(), point.getObjectValue());
//        return buff;
//    }

}
