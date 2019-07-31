package io.xlink.wifi.sdk.decoder;

import android.text.TextUtils;
import android.util.Log;

import java.net.InetAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;

import io.xlink.wifi.sdk.DeviceAgent;
import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.XlinkTcpService;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.bean.DataPoint;
import io.xlink.wifi.sdk.bean.EventNotify;
import io.xlink.wifi.sdk.buffer.ReadBuffer;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.event.XlinkNetDispatcher;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.listener.ConnectDeviceListener;
import io.xlink.wifi.sdk.listener.GetSubscribeKeyListener;
import io.xlink.wifi.sdk.manage.XDeviceManage;
import io.xlink.wifi.sdk.tcp.TcpSendPacket;
import io.xlink.wifi.sdk.udp.UdpSendPacket;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 解析二进制数据
 *
 * @author Liuxy
 * @2014年12月20日下午2:54:11 </br>
 */
public class PacketDecoder {

    private static String TAG_LOG = "Packet Decoder";

    public static PacketDecoder getInstance() {
        return SingletonFactory.instance;
    }

    /* 此处使用一个内部类来维护单例 */
    private static class SingletonFactory {
        private static PacketDecoder instance = new PacketDecoder();
    }

    private PacketDecoder() {

    }

    private void Log(String msg) {
        //MyLog.e(TAG_LOG, msg);
    }

    /**
     * 分发从TCP收到的数据
     *
     * @param buff
     */
    public void dispatchOuterBuff(DecoderBuffer buff) {
        try {
            // Log("dispatchOuter  tcp  " + buff.toString());
            // 判断是否为响应包
            if (buff.getHeader().isResponse()) {
                switch (buff.getType()) {
                    // 登录回包
                    case SdkConstants.TYPE_OUTER_LOGIN:
                        parseLogin(buff);
                        break;
                    // 设置回包
                    case SdkConstants.TYPE_OUTER_SET:
                        parseOuterSet(buff);
                        break;
                    // 透传回包
                    case SdkConstants.TYPE_OUTER_PIPE:
                        parseResponsePipe(buff);
                        break;
                    // 订阅回包
                    case SdkConstants.TYPE_OUTER_SUBSCRIPTION:
                        parseSubscription(buff);
                        break;
                    case SdkConstants.TYPE_OUTER_PROBE:
                        parseOuterProbe(buff);
                        break;
                    case SdkConstants.TYPE_OUTER_PIPE_SYNC:
                        // parseResponsePipe(buff);
                        // parseReceivePipe2(buff);
                        break;
                    case SdkConstants.TYPE_OUTER_SETPWD:
                        parseOuterSetPWD(buff);
                        break;
                    case SdkConstants.TYPE_OUTER_EVENT:
                        parseEventNotify(buff);
                        break;
                    default:
                        Log("Receive TCP error type of package:" + buff);
                        break;
                }
            } else {
                switch (buff.getType()) {
                    // // sync 推包
                    case SdkConstants.TYPE_OUTER_SYNC:
                        parseOuterSync(buff);
                        break;
                    // 透传推送包
                    case SdkConstants.TYPE_OUTER_PIPE:
                        parseReceivePipe(buff);
                        break;
                    // 透传2推送包
                    case SdkConstants.TYPE_OUTER_PIPE_SYNC:
                        parseReceivePipe2(buff);
                        break;
                    case SdkConstants.TYPE_OUTER_DISCONNECT:
                        parseReceiveDisconnect(buff);
                        break;
                    case SdkConstants.TYPE_OUTER_EVENT:
                        parseEventNotify(buff);
                        break;
                    default:
                        Log("Received is not the response TCP error type of package:"
                                + buff);
                        break;
                }
            }
        } catch (IndexOutOfBoundsException e) {
            // TODO: handle exception
            Log("read Exception tcp packet:" + buff.toString()
                    + " IndexOutOfBoundsException error");
        }

    }

    private void parseOuterProbe(DecoderBuffer buff) {
        ReadBuffer readBuf = buff.getDataBuffer();

        int deviceId = readBuf.readInt();//
        int msgId = readBuf.readShort();
        XDevice device = XDeviceManage.getInstance().getDevice(deviceId);
        SendTask task = Packet.getTask(msgId);
        int code = readBuf.readByte();
        if (task == null) {
            Log("received probe packets  no task ");
            // return;
        } else {
            task.stopTime();
            Packet packet = new Packet(code);
            packet.device = task.getDevice();
            task.getListener().onResponse(packet);
        }

        if (code == 0 && device != null) {

            byte flags = readBuf.readByte();
            if (XTUtils.readFlagsBit(flags, 0)) {
                int nameLen = readBuf.readShort();
                String name = XTUtils.buf2String(readBuf.readBytes(nameLen));
                device.setDeviceName(name);
            }
            // 如果里面有端点值 V1 弃用
//            if (XTUtils.readFlagsBit(flags, 1)) {
//                SparseArray<DataPoint> points = parseDataPoint(device, readBuf);
//                int psize = points.size();
//                // 这里已经读完sync包
//                for (int i = 0; i < psize; i++) {
//                    DataPoint point = points.valueAt(i);
//                    XlinkNetDispatcher.dispathSync(device, point.getIndex(),
//                            point.getObjectValue(),
//                            XlinkCode.CHANGED_UPDATAPOINT_CLOUD,
//                            point.getType());
//                }
//
//            }

//            if(buff.getHeader().getVersion()!=0)
//                 device.setVersion((byte) buff.getHeader().getVersion());
            //V2数据端点
            if (XTUtils.readFlagsBit(flags, 1)&&XTUtils.readFlagsBit(flags, 2)) {
                byte[] dataPointBuff = readBuf.readEndByte();
                List<DataPoint> points = parseDataPoint(dataPointBuff);
                XlinkNetDispatcher.dispathSync(device, points, XlinkCode.CHANGED_UPDATAPOINT_LOCAL);
            }

//            if (XTUtils.readFlagsBit(flags, 3)) {
//                int version = readBuf.readInt();
//                device.setVersion((byte) version);
//                XDeviceManage.getInstance().updataDevice(device);
//            }
        }
        // else {
        // Log("cProbe fail code:" + code + " device:" + device);
        //
        // }

    }

    private void parseOuterSetPWD(DecoderBuffer buff) {
        ReadBuffer buffer = buff.getDataBuffer();
        buffer.readInt();// int deviceId =
        int msgId = buffer.readShort();
        int code = buffer.readByte();
        SendTask task = Packet.getTask(msgId);
        if (task != null) {
            task.stopTime();
            Packet packet = new Packet(code);
            packet.device = task.getDevice();
            packet.messageId = msgId;
            task.getListener().onResponse(packet);
        }

    }

    // private void parseOuterProbe(DecoderBuffer buff) {
    //
    // ReadBuffer dataBuf = buff.getDataBuffer();
    // int deviceId = dataBuf.readInt();// 读 toId
    // int msgId = dataBuf.readShort();
    // SendTask task = tasks.get(msgId);
    // if (task != null) {
    // task.stopTime();
    // }
    // XDevice device = DeviceManage.getInstance().getDevice(deviceId);
    // if (device == null) {
    // Log("解析公网探测包失败 device not found");
    // return;
    // }
    // byte code = dataBuf.readByte();
    // if (task != null) {
    // task.getListener().onResponse(new ReceiveResponse(code));
    // }
    // if (code != 0) {
    // Log("公网探测包错误  code: " + code);
    // // 既然向公网发包，那么就能知道该设备在内网是不在线的，所以这里直接指定为掉线
    // DeviceAgent.getInstance().setState(device,
    // ResponseCode.DEVICE_STATE_OFFLINE);
    // return;
    // }
    // DeviceAgent.getInstance().setState(device,
    // ResponseCode.DEVICE_STATE_OUTER);
    //
    // byte flags = dataBuf.readByte();
    // Log("公网探测设备成功 device :" + device.getMacAddress());
    // }

    /**
     * 解析订阅包
     *
     * @param buff
     */
    private void parseSubscription(DecoderBuffer buff) {

        ReadBuffer dataBuf = buff.getDataBuffer();
        int deviceid = dataBuf.readInt();
        int msgId = dataBuf.readShort();
        byte code = dataBuf.readByte();

        Log("parse subscription deviceid:" + deviceid + "  code：" + code);
        SendTask task = Packet.getTask(msgId + "");
        if (task != null) {
            task.stopTime();
            Packet p = Packet.Instance(code);
            p.device = task.getEncodeBuff().getDevice();
            if (deviceid > 0 && code == 0) { // 不等于0 就把device id替换一下
                p.device = DeviceAgent.getInstance().setDeviceId(p.device,
                        deviceid);
            }
            task.getListener().onResponse(p);
        } else {
            Log("error:subscription task is null");
        }
    }

    /**
     * 公网模式下 接收到sync数据包
     *
     * @param buff
     */
    private void parseOuterSync(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        int deviceId = dataBuf.readInt();
        XDevice device = XDeviceManage.getInstance().getDevice(deviceId);
        if (device == null) {
            Log("cloud sync fail deviceID =" + deviceId + " device not found");
            return;
        }
        dataBuf.readShort(); // 读msgid 不用处理..
        byte flags = dataBuf.readByte();
        if (XTUtils.readFlagsBit(flags, 0)) {
            int nameLen = dataBuf.readShort();
            String name = XTUtils.buf2String(dataBuf.readBytes(nameLen));
            device.setDeviceName(name);
        }
        // 如果里面有端点值 V1弃用
//        if (XTUtils.readFlagsBit(flags, 1)) {
//            SparseArray<DataPoint> points = parseDataPoint(device, dataBuf);
//            // 这里已经读完sync包
//            for (int i = 0; i < points.size(); i++) {
//                DataPoint point = points.valueAt(i);
//                XlinkNetDispatcher.dispathSync(device, point.getIndex(),
//                        point.getObjectValue(),
//                        XlinkCode.CHANGED_UPDATAPOINT_CLOUD, point.getType());
//            }
//
//        }


        //V2数据端点
        if (XTUtils.readFlagsBit(flags, 2)) {
            byte[] dataPointBuff = dataBuf.readEndByte();
            List<DataPoint> points = parseDataPoint(dataPointBuff);
            XlinkNetDispatcher.dispathSync(device, points, XlinkCode.CHANGED_UPDATAPOINT_CLOUD);
        }
        Log("cloud sync   device :" + device.getMacAddress());

    }

    /**
     * 公网发送设置包
     *
     * @param buff
     */
    private void parseOuterSet(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        dataBuf.readInt(); // int toid =
        int msgId = dataBuf.readShort();
        byte code = dataBuf.readByte();
        SendTask task = Packet.getTask(msgId);
        if (task != null) {
            task.stopTime();
            Packet p = Packet.Instance(code);
            p.device = task.getEncodeBuff().getDevice();
            p.messageId = msgId;
            task.getListener().onResponse(p);
        }
        Log("outer set  code :" + code+";messageId:"+msgId);
    }

    /**
     * 解析登录应答包
     *
     * @param buff
     */
    private void parseLogin(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        byte code = dataBuf.readByte();
        dataBuf.readByte(); // byte Resverd =

        SendTask task = Packet.getTask(SdkConstants.TYPE_OUTER_LOGIN + "");
        if (task != null) {
            task.stopTime();
            task.getListener().onResponse(Packet.Instance(code));
        }
        Log("parse Login response  code :" + code);

    }

    /**
     * 收到 pipe的响应包
     *
     * @param buff
     */
    private void parseResponsePipe(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        @SuppressWarnings("unused")
        int toId = dataBuf.readInt();
        int msgId = dataBuf.readShort();
        byte code = dataBuf.readByte();
        SendTask task = Packet.getTask(msgId + "");
        if (task != null) {
            // TODO
            task.stopTime();
            Packet p = Packet.Instance(code);
            p.device = task.getEncodeBuff().getDevice();
            p.messageId = msgId;
            task.getListener().onResponse(p);
        }
        Log("receive send Pipe response code :" + code);
    }

    // /**
    // * 收到 pipe2的响应包
    // *
    // * @param buff
    // */
    // private void parseResponsePipe2(DecoderBuffer buff) {
    // ReadBuffer dataBuf = buff.getDataBuffer();
    // int msgId = dataBuf.readShort();
    // byte code = dataBuf.readByte();
    // SendTask task = tasks.get(msgId);
    // if (task != null) {
    // task.stopTime();
    // task.getListener().onResponse(Packet.Instance(code));
    // }
    // Log("收到 发送Pipe2响应应答 code :" + code);
    // }

    /**
     * 收到云端主动pipe推包
     *
     * @param buff
     */
    private void parseReceivePipe(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        int deviceId = dataBuf.readInt();
        short msgId = dataBuf.readShort();
        byte flag = dataBuf.readByte();
        byte[] payload = dataBuf.readEndByte();
        XDevice device = XDeviceManage.getInstance().getDevice(deviceId);
        if (device == null) {
            // Log("receive pipe device not found,deviceId:" + deviceId);
            // return;
            device = DeviceAgent.getInstance().getNewDevice("");
            device = DeviceAgent.getInstance().setDeviceId(device, deviceId);

        }

        XlinkNetDispatcher.dispatchPipe(false, msgId,device, flag, payload);
        //进行sync pipe 数据回包
        if (XlinkTcpService.isConnected()&&XlinkAgent.getUseDefaultSyncResponse()) {
             TcpSendPacket.getInstance().syncPipeResponse(deviceId,msgId, (byte) 0, XlinkProperty.CLOUD_TIMEOUT);
        }
        Log("receive push pipe1 packet  deviceId :" + deviceId + " dataLength :" + payload.length);
    }

    /**
     * 收到云端主动pipe2推包
     *
     * @param buff
     */
    private void parseReceivePipe2(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        int deviceId = dataBuf.readInt();
        short msgId = dataBuf.readShort();
        byte flag = dataBuf.readByte();
        byte[] payload = dataBuf.readEndByte();
        // int index = dataBuf.readerIndex();
        // int length = dataBuf.writerIndex() - index;
        // byte[] payload = dataBuf.readBytes(length).array();
        // 把透传包，派遣出去。
        XDevice device = XDeviceManage.getInstance().getDevice(deviceId);
        if (device == null) {
            return;
        }

        XlinkNetDispatcher.dispatchPipe(true, msgId,device, flag, payload);
        //进行sync pipe 数据回包
        if (XlinkTcpService.isConnected()&&XlinkAgent.getUseDefaultSyncResponse()) {
            TcpSendPacket.getInstance().syncPipeResponse(deviceId, msgId,(byte) 0, XlinkProperty.CLOUD_TIMEOUT);
        }
        Log("receive push sync pipe2 packet  deviceId :" + deviceId + " dataLength :" + payload.length);
    }

    /**
     * 收到云端通知事件
     *
     * @param buff
     */
    private void parseEventNotify(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        //int len = dataBuf.readInt();
        int srvEventType = dataBuf.readByte();
        //10  通用通知事件
        if (srvEventType == 10) {
            EventNotify eventNotify = new EventNotify();
            eventNotify.notyfyFlags = dataBuf.readByte();
            eventNotify.formId = dataBuf.readInt();
            eventNotify.messageId = dataBuf.readShort();
            eventNotify.messageType = dataBuf.readShort();
            eventNotify.notifyData = dataBuf.readEndByte();
            XlinkNetDispatcher.dispathEventNotify(eventNotify);
            Log("cloud event notify: " + eventNotify.toString());
        }
    }

    private void parseReceiveDisconnect(DecoderBuffer buff) {
        ReadBuffer dataBuf = buff.getDataBuffer();
        byte code = dataBuf.readByte();
        switch (code) {
            case 0X03:
                XlinkTcpService.getInstance().shutdown(true,
                        XlinkCode.CLOUD_USER_EXTRUSION, false);
                break;

            default:
                break;
        }
    }

    /**
     * 内网数据解析
     *
     * @param address
     * @param dataBuf
     */
    public void dispatchInnerBuff(InetAddress address, ReadBuffer dataBuf, int port, SocketAddress remoteSocket) {
        if (dataBuf.array().length <= 5) {
            Log("error data length:" + dataBuf.array().length + " buf:"
                    + XTUtils.getHexBinString(dataBuf.array()));
            return;
        }
        MessageHeader header = new MessageHeader(dataBuf.array());
        // 看头部是否有效的
        if (header.isValid()
                && header.getDataLength() <= (dataBuf.array().length - SdkConstants.LENGTH_HEADER)
                && header.getDataLength() != 0) {

            ReadBuffer bodyBuf = new ReadBuffer(dataBuf.array(),
                    SdkConstants.LENGTH_HEADER);
            // 解析内容
            DecoderBuffer buff = new DecoderBuffer(bodyBuf, header);

            buff.setAddress(address);
            buff.port = port;
            buff.setRemoteSocket(remoteSocket);
            try {
                dispatchPacketParse(buff);
            } catch (IndexOutOfBoundsException exception) {
                Log("udp dispatchPacket error  :" + exception.toString()
                        + "   dataBuff：" + buff.toString());
            }
        } else {
            Log("parse data error header length：" + header.getDataLength()
                    + " read data length：" + dataBuf.array().length + " type:"
                    + header.getType());
        }

        // boolean b = true;
        // ReadBuffer headerBuf;
        // MessageHeader header;
        // MessageBuffer buff;
        // ReadBuffer buf = dataBuf;
        // int indexOffset = 0;
        // while (b) {
        // try {
        // // 读头部
        // headerBuf = new ReadBuffer(buf.array(), indexOffset);
        // // 解析头部
        // header = new MessageHeader(headerBuf.array());
        // // 看头部是否有效的
        // if (header.isValid()
        // && header.getDataLength() <= (buf.array().length -
        // Constants.header_len)
        // && header.getDataLength() != 0) {
        // // 读取内容 从协议头后面开始 到 协议头指定的长度
        // ReadBuffer bodyBuf = new ReadBuffer(XTUtils.subBytes(
        // buf.array(), Constants.header_len,
        // header.getDataLength()), 0);
        // // 偏移量
        // indexOffset = indexOffset + Constants.header_len
        // + header.getDataLength();
        //
        // // 解析内容
        // buff = new MessageBuffer(bodyBuf, header);
        // buff.setAddress(address);
        // dispatchPacketParse(buff);
        //
        // // 还有剩余的数据.
        // if (indexOffset < dataBuf.array().length) {
        //
        // } else {
        // Log("Udp data 解析结束...");
        // b = false;
        //
        // }
        // } else {
        // Log("解析失败：header.type" + header.getType()
        // + " header.getDataLength() 为"
        // + header.getDataLength() + "总数据长度："
        // + buf.array().length);
        // b = false;
        // }
        // } catch (IndexOutOfBoundsException e) {
        // e.printStackTrace();
        // Log("长度溢出");
        // b = false;
        // }
        //
        // }

    }

    /**
     * 内网数据分派
     *
     * @param msg
     */
    private void dispatchPacketParse(DecoderBuffer msg) {
        //Log("UDP read packet : " + msg.toString());
        // if (msg.getHeader().isResponse()) {
        if (msg.getType() != SdkConstants.TYPE_LOCAL_SCAN
                || msg.getType() != SdkConstants.TYPE_LOCAL_HANDSHAKE
                || msg.getType() != SdkConstants.TYPE_LOCAL_SPW) {
            // 如果包类型不是扫描，不是握手的话，发现未启动心跳机制，则启动下。（防止异常原因导致未启动心跳机制）
            if (!XlinkUdpService.getInstance().isStartKeepAlive()) {
                XlinkUdpService.getInstance().startKeepAlive();
            }

        }
        switch (msg.getType()) {
            // 类型为扫描的包
            case SdkConstants.TYPE_LOCAL_SCAN:
                parseScan(msg);
                break;
            case SdkConstants.TYPE_LOCAL_HANDSHAKE:
                parseHandShake(msg);
                break;
            case SdkConstants.TYPE_LOCAL_PING:
                parseLocalPing(msg);
                break;
            case SdkConstants.TYPE_LOCAL_PROBE:
                parseLocalProbe(msg);
                break;
            case SdkConstants.TYPE_LOCAL_SET:
                parseLocalSetPacket(msg);
                break;
            // 先不区分是否响应包
            case SdkConstants.TYPE_LOCAL_SYNC:
                parseLocalSync(msg);
                break;
            // case SdkConstants.TYPE_TICKEY:
            // // parseTicKey(msg);
            // break;
            case SdkConstants.TYPE_LOCAL_PIPE:
                if (msg.getHeader().isResponse()) {
                    parseLocalPipe(msg);
                } else {
                    parseLocalReceivePipe(msg);
                }
                break;
            case SdkConstants.TYPE_LOCAL_SPW:
                parseLocalSetPw(msg);
                break;
            case SdkConstants.TYPE_LOCAL_SETACK:
                parseLocalSetAccessKey(msg);
                break;
            case SdkConstants.TYPE_LOCAL_GETSUBKEY:
                parseLocalGetSubKey(msg);
                break;
            default:
                Log("Receive udp error type of package:" + msg);
                break;
        }
        // } else {
        //
        // }
    }

    private void parseLocalSetAccessKey(DecoderBuffer msg) {
        ReadBuffer dataBuf = msg.getDataBuffer();
        int msgId = dataBuf.readShort();
        int code = dataBuf.readByte();
        SendTask task = Packet.getTask(msgId);
        if (task == null) {
            Log("receive setAccessKey  task not found ,code:" + code);
            return;
        }
        task.stopTime();

        Packet packet = Packet.Instance(code);
        packet.device = task.getEncodeBuff().getDevice();
        if (packet.device != null) {
            XDevice device = XDeviceManage.getInstance().getDevice(packet.device.getMacAddress());
            if (device != null) {// sdk内部找到了 用sdk内部的，不然使用task的devie
                device = DeviceAgent.getInstance().setInit(true, device);
                packet.device = device;
            } else {
                packet.device = DeviceAgent.getInstance().setInit(true, packet.device);
            }
            packet.device.setLocalAddress(msg.getRemoteSocket());
            packet.messageId = msgId;
            task.getListener().onResponse(packet);

        } else {
            Log("error:set device accesskey fail device not found  。");
        }
    }

    private void parseLocalGetSubKey(DecoderBuffer msg) {
        ReadBuffer dataBuf = msg.getDataBuffer();
        int msgId = dataBuf.readShort();
        int code = dataBuf.readByte();
        int subKey = 0;
        if (code == 0) {
            subKey = dataBuf.readInt();
        }
        SendTask task = Packet.getTask(msgId);
        if (task == null) {
            Log("receive getSubKey  task not found ,code:" + code);
            return;
        }
        task.stopTime();

        Packet packet = Packet.Instance(code);
        packet.device = task.getEncodeBuff().getDevice();
        if (packet.device != null) {
            XDevice device = XDeviceManage.getInstance().getDevice(packet.device.getMacAddress());
            if (device != null) {// sdk内部找到了 用sdk内部的，不然使用task的devie
                device = DeviceAgent.getInstance().setInit(true, device);
                device.setSubKey(subKey);
                packet.device = device;
            } else {
                device = DeviceAgent.getInstance().setInit(true, packet.device);
                device.setSubKey(subKey);
            }
            packet.messageId = msgId;
            task.getListener().onResponse(packet);
        } else {
            Log("error:set device getSubKey fail device not found  。");
        }
    }

    private void parseLocalSetPw(DecoderBuffer msg) {
        ReadBuffer dataBuf = msg.getDataBuffer();
        int msgId = dataBuf.readShort();
        int code = dataBuf.readByte();
        SendTask task = Packet.getTask(msgId);
        if (task == null) {
            Log("receive setPw  task not found ,code:" + code);
            return;
        }
        task.stopTime();

        Packet packet = Packet.Instance(code);
        packet.device = task.getEncodeBuff().getDevice();
        if (packet.device != null) {
            XDevice device = XDeviceManage.getInstance().getDevice(packet.device.getMacAddress());
            if (device != null) {// sdk内部找到了 用sdk内部的，不然使用task的devie
                device = DeviceAgent.getInstance().setInit(true, device);
                packet.device = device;
            } else {
                packet.device = DeviceAgent.getInstance().setInit(true, packet.device);
            }
            packet.device.setLocalAddress(msg.getRemoteSocket());
            packet.messageId = msgId;
            task.getListener().onResponse(packet);
        } else {
            Log("error:set device pw fail device not found  。");
        }
    }

    /**
     * 收到内网主动的pipe
     */
    private void parseLocalReceivePipe(DecoderBuffer msg) {
        Log.v("ConnectDeviceTask2","收到内网主动的pipe");
        ReadBuffer dataBuf = msg.getDataBuffer();

        int len = 6;
        if (msg.getHeader().getVersion() >= 3) {
            len = dataBuf.readShort();
        }
        byte[] byteMac = dataBuf.readBytes(len);

        String mac = XTUtils.mac2String(byteMac);
        XDevice device = XDeviceManage.getInstance().getDevice(mac);
        if (device == null) {
            Log("error udp push Pipe device not found mac:" + mac);
            return;
        }
        short msgid = dataBuf.readShort();
        byte flag = dataBuf.readByte();
        byte[] data = dataBuf.readEndByte();

        if(!device.isLanControlDev()){
            MyLog.e("ConnectDeviceTask2", "收到内网主动的pipe->尝试内网连接");
            //如果设备内网没有连接则进行连接操作
            XlinkAgent.getInstance().connectDevice(device, device.getAccessKey(),device.getSubKey(),true,
                    new ConnectDeviceListener() {
                        @Override
                        public void onConnectDevice(XDevice xDevice, int result) {
                            MyLog.e("ConnectDeviceTask2", "收到内网主动的pipe->内网连接结果:"+result);
                        }
                    });
        }else{
            device = DeviceAgent.getInstance().setDeviceStatus(XlinkCode.DEVICE_STATE_LOCAL_LINK, device);
            device.setLocalAddress(msg.getRemoteSocket());
        }

        XlinkNetDispatcher.dispatchPipe(false, msgid,device, flag, data);
        if (XlinkUdpService.isConnected()) {
            UdpSendPacket.getInstance().localPipeResponse(msgid,(byte) 0, device.getAddress());
        }
        // EncodeBuffer encode = PacketEncoder.getInstance().responseLocalPipe(
        // msgid, 0, msg.getAddress());
        // SendTask task = new SendTask(encode);
        // XlinkUdpService.getInstance().sendPacket(task);
    }

    /**
     * 解析应答pipe
     *
     * @param msg
     */
    private void parseLocalPipe(DecoderBuffer msg) {
        ReadBuffer dataBuf = msg.getDataBuffer();
        int msgid = dataBuf.readShort();
        byte code = dataBuf.readByte();
        SendTask task = Packet.getTask(msgid);
        if (task != null) {
            if (code == XlinkCode.SERVER_CODE_INVALID_PARAM) {// ssid错误，重新连接
                Log("parseLocalPipe::code==1；ssid ==" + task.getDevice().getSessionId() + "error! reconnectDevice");
                DeviceAgent.getInstance().reconnectDevice(task.getDevice());
            }
            Packet packet = Packet.Instance(code);
            XDeviceManage.getInstance().setPipeCountZero(task.getDevice().getMacAddress());
            packet.device = task.getDevice();
            packet.device.setLocalAddress(msg.getRemoteSocket());
            packet.messageId = msgid;
            task.stopTime();
            task.getListener().onResponse(packet);
        }
    }

    private void parseLocalProbe(DecoderBuffer msg) {
        ReadBuffer dataBuf = msg.getDataBuffer();
        int code = dataBuf.readByte();
        Log("local probe fail errorCode:" + code);
    }

    /**
     * 解析sync包
     *
     * @param msg
     */
    private void parseLocalSync(DecoderBuffer msg) {
        XDevice dev;
        ReadBuffer dataBuf = msg.getDataBuffer();
        int len = 6;
        if (msg.getHeader().getVersion() >= 3) {
            len = dataBuf.readShort();
        }
        byte[] byteMac = dataBuf.readBytes(len);
        String mac = XTUtils.mac2String(byteMac);
        dev = XDeviceManage.getInstance().getDevice(mac);
        if (dev == null) {
            Log("local sync device not found,MAC :" + mac);
            return;
        }
        dev.setLocalAddress(msg.getRemoteSocket());
        Log("receive local sync deviceMac " + mac);
        byte flags = dataBuf.readByte();
        if (XTUtils.readFlagsBit(flags, 0)) {
            int nameLen = dataBuf.readShort();
            String name = XTUtils.buf2String(dataBuf.readBytes(nameLen));
            dev.setDeviceName(name);

            // XlinkDeviceDispatcher.dispatchDeviceName(mac, name);
        }
        // 如果里面有端点值 v1数据端点弃用
//        if (XTUtils.readFlagsBit(flags, 1)) {
//            SparseArray<DataPoint> points = parseDataPoint(dev, dataBuf);
//            // 这里已经读完sync包
//            for (int i = 0; i < points.size(); i++) {
//                DataPoint point = points.valueAt(i);
//                XlinkNetDispatcher.dispathSync(dev, points,
//                        XlinkCode.CHANGED_UPDATAPOINT_LOCAL, point.getType());
//            }
//
//        }
        //V2数据端点
        if (XTUtils.readFlagsBit(flags, 2)) {
            byte[] dataPointBuff = dataBuf.readEndByte();
            List<DataPoint> points = parseDataPoint(dataPointBuff);
            XlinkNetDispatcher.dispathSync(dev, points, XlinkCode.CHANGED_UPDATAPOINT_LOCAL);
        }

    }

    /**
     * 解析设置包
     *
     * @param msg
     */
    private void parseLocalSetPacket(DecoderBuffer msg) {
        ReadBuffer dataBuf = msg.getDataBuffer();
        int messageId = dataBuf.readShort();
        byte code = dataBuf.readByte();

        SendTask task = Packet.getTask(messageId);
        if (task != null) {
            task.stopTime();
            Packet p = Packet.Instance(code);

            p.device = task.getEncodeBuff().getDevice();
            p.device.setLocalAddress(msg.getRemoteSocket());
            p.messageId = messageId;
            task.getListener().onResponse(p);
        } else {
            Log("recerve local set datapoint task not found :");
        }

    }

    /**
     * 解析ping包
     *
     * @param msg
     */
    private void parseLocalPing(DecoderBuffer msg) {
        XDevice dev;
        ReadBuffer dataBuf = msg.getDataBuffer();
        int len = 6;
        if (msg.getHeader().getVersion() >= 3) {
            //V3不定长MAC最少6位， 这里通过长度来判断是V3版本还是旧版本协议
            len = dataBuf.readShort();
        }
        byte[] byteMac = dataBuf.readBytes(len);
        String mac = XTUtils.mac2String(byteMac);
        dev = XDeviceManage.getInstance().getDevice(mac);
        if (dev == null) {
            Log("local ping device not found MAC: " + mac);
            return;
        }
        dev.setLocalAddress(msg.getRemoteSocket());
        Log("receive device Mac " + mac + " ping ");
        DeviceAgent.getInstance().refreshActiveTime(dev);
    }

    // private void parseTicKey(DecoderBuffer msg) {
    // ReadBuffer dataBuf = msg.getDataBuffer();
    // int msgId = dataBuf.readShort();
    // SendTask task = tasks.get(msgId);
    // // if (task != null) {
    // // task.stopTime();
    // // String mac = (String) task.getDataBuff().getObject();
    // // XDevice device = DeviceManage.getInstance().getDevice(mac);
    // // if (device == null) {
    // // Log("解析tickey 错误 device未找到。");
    // // return;
    // // }
    // // byte code = dataBuf.readByte();
    // // if (code == 0) {
    // // Log("解析tickey 成功 ");
    // // int keyLen = dataBuf.readShort();
    // // String key = XTUtils.buf2String(dataBuf.readBytes(keyLen));
    // // Log("解析tickey  read device sub key :" + key);
    // // ReceiveResponse receiveBind = new ReceiveResponse(code);
    // // receiveBind.msg = key;
    // // task.getListener().onResponse(receiveBind);
    // //
    // // // TcpSendPacket.getInstance().sendSubscription(
    // // // device.getDeviceId(), key, true, task.getListener());
    // // } else {
    // // Log("解析tickey 失败  code: " + code);
    // // task.getListener().onResponse(
    // // new ReceiveResponse(
    // // SdkConstants.SERVER_CODE_SERVER_ERROR));
    // // }
    // //
    // // } else {
    // // Log("解析tickey err 任务未找到。");
    // // }
    //
    // }

    /**
     * 解析握手包
     *
     * @param msg
     */
    private void parseHandShake(DecoderBuffer msg) {

        // ByteBuf dataBuf = msg.getDataBuffer();
        ReadBuffer dataBuf = new ReadBuffer(msg.getDataBuffer().array(), 5);
        byte code = dataBuf.readByte();
        byte verion = dataBuf.readByte();

        String messageid = "";
        byte[] byteMac;
        String mac = "";
        //V3开始支持变成MAC
        if (verion >= 3) {
            messageid = dataBuf.readShort() + "";
            int macLen = dataBuf.readShort();
            byteMac = dataBuf.readBytes(macLen);
            mac = XTUtils.mac2String(byteMac).trim();
        } else {
            byteMac = dataBuf.readBytes(6);
            mac = XTUtils.mac2String(byteMac).trim();
            messageid = mac;
        }

        SendTask task = Packet.getTask(messageid);
        if (task == null) {
            Log("receive handshake device not found mac:" + mac);
            return;
        }
        task.stopTime();
        Packet packet = Packet.Instance(code);
        // 如果该设备还是未找到，就不解析了。
        XDevice dev = XDeviceManage.getInstance().getDevice(mac);

        if (dev == null) {
            return;
        }
        dev.setLocalAddress(msg.getRemoteSocket());
        dev.setVersion(verion);
        if (code != 0) {
            packet.device = dev;
            DeviceAgent.getInstance().setMac(dev, mac);
            task.getListener().onResponse(packet);
            return;
        }

        int deviceId = dataBuf.readInt();
        DeviceAgent.getInstance().setDeviceId(dev, deviceId);
        dev.setMcuSoftVersion(dataBuf.readShort());
        int sessionId = XTUtils.UnsignedShort(dataBuf.readShort());
        dev = DeviceAgent.getInstance().setProperty(dev, msg.getAddress(), byteMac, dev.getProductId(), dev.getPort());
        dev = DeviceAgent.getInstance().setSsid(dev, sessionId);
        dataBuf.readByte();// 预留
        XDeviceManage.getInstance().updataDevice(dev);
        packet.device = dev;
        task.getListener().onResponse(packet);
        XlinkUdpService.getInstance().startKeepAlive();
        // DeviceAgent.getInstance()
        // .setState(dev, ResponseCode.DEVICE_STATE_INNER);

        Log("receive device MAC: " + mac + " HandShake  sessionId :"
                + dev.getSessionId() + " deviceId:" + dev.getDeviceId());
        // if (deviceId != 0 && !dev.isSubscription() && !dev.isErrAccredit()) {
        // DeviceManage.getInstance().updataDevice(dev);
        // }
        // XlinkDeviceDispatcher.dispatchHandshake(dev);
    }

//    /**
//     * 解析端口值
//     * V1版本数据端点弃用， 使用V2 List<DataPoint> parseDataPoint(ReadBuffer dataBuf) 数据端点代替
//     *
//     * @param dev
//     * @param dataBuf
//     * @return
//     */
//    @Deprecated
//    private SparseArray<DataPoint> parseDataPoint(XDevice dev,
//                                                  ReadBuffer dataBuf) {
//        // 1. 判断这个数据模版13 2
//
//        int flagsLen = ProductManage.getInstance().getFlagsPointSize(
//                dev.getProductId());
//        // 数据模版
//        SparseArray<DataPoint> devicePoints = ProductManage.getInstance()
//                .getPoint(dev.getProductId());
//
//        // 更新的数据端点
//        SparseArray<DataPoint> points = new SparseArray<DataPoint>();
//        if (flagsLen == 0) {
//            return points;
//        }
//        if (devicePoints == null) {
//            Log("parse datapoint error product not found pid:"
//                    + dev.getProductId() + " deviceId:" + dev.getDeviceId());
//            return points;
//        }
//        // 存储索引值
//        ArrayList<Integer> indexs = new ArrayList<Integer>();
//
//        // 索引 flags
//        byte[] pointFlags = dataBuf.readBytes(flagsLen);
//        // 取flags里面的 index
//        for (int b = 0; b < pointFlags.length; b++) {// 先循环flags
//
//            for (int i = 0; i <= 7; i++) {
//                // bit
//                // 如果这个点有值
//                if (XTUtils.readFlagsBit(pointFlags[b], i)) {
//                    indexs.add(b * 8 + i); // 取到索引值
//                }
//            }
//        }
//        // 取出端点然后赋值
//        for (int i = 0; i < indexs.size(); i++) {
//            DataPoint point = devicePoints.get(indexs.get(i));
//            if (point == null) {
//                continue;
//            }
//            Object ob = PacketEncoder.parseValue(dataBuf, point.getType());
//            if (ob != null) {
//                point.setValue(ob);
//                points.put(point.getIndex(), point);
//            }
//        }
//        return points;
//    }

    /**
     * 解析数据端点
     *
     * @param dataBuf
     * @return
     */
    private List<DataPoint> parseDataPoint(byte[] dataBuf) {
        // 1. 判断这个数据模版13 2
        // 更新的数据端点
        ReadBuffer readBuffer = new ReadBuffer(dataBuf, 0);

        List<DataPoint> points = new ArrayList<DataPoint>();

        while (readBuffer.array().length - readBuffer.getOffset() >= 3) {
            // 索引 key
            try {
                int pointKey = readBuffer.readByte();
                //2字节表示类型和长度， 前4位是类型， 后面12位是长度
                short flag = readBuffer.readShort();
                int pointType = (flag >> 12) & 0x0F;
                int pointLen = flag & 0x0FFF;
                byte[] pointData = readBuffer.readBytes(pointLen);
//
                int type = 0;
                //硬件数据端点类型转换到平台类型
                switch (pointType) {
                    case 0:
                        type = XlinkCode.DP_TYPE_BYTE;
                        break;
                    case 1:
                    case 2:
                        type = XlinkCode.DP_TYPE_SHORT;
                        break;
                    case 3:
                    case 4:
                    case 5:
                    case 6:
                        type = XlinkCode.DP_TYPE_INT;
                        break;
                    case 7:
                    case 8:
                        type = XlinkCode.DP_TYPE_FLOAT;
                        break;
                    case 9:
                        type = XlinkCode.DP_TYPE_STRING;
                        break;
                    case 0x0A:
                        type=XlinkCode.DP_TYPE_BYTEARRAY;
                        break;

                }
                DataPoint dataPoint = DataPoint.parseDataPoint(pointKey, type, pointData);
                if (dataPoint != null) {
                    points.add(dataPoint);
                }
            } catch (Exception e) {
                Log("parse datapoint error!");
                break;
            }
        }

        return points;
    }

    /**
     * 解析设备
     *
     * @param msg
     */
    private void parseScan(DecoderBuffer msg) {
        try {

            Log("reciver message--->"+msg.toString());
            ReadBuffer dataBuf = msg.getDataBuffer();
            byte verion = dataBuf.readByte();
            Log("version--->"+verion);
            byte[] byteMac;
            //V3开始支持变成MAC
            if (verion >= 3) {
                int macLen = dataBuf.readShort();
                if(macLen<=0){
                    Log("scanDevice error,v3 mac length invalid");
                    return;
                }
                byteMac = dataBuf.readBytes(macLen);
            } else {
                byteMac = dataBuf.readBytes(6);
            }
            String mac = XTUtils.mac2String(byteMac);

            XDevice device = DeviceAgent.getInstance().getNewDevice(mac);
            String productId = null;
            device.setVersion(verion);
            int productIdLen = dataBuf.readShort();
            // 读取产品ID
            productId = XTUtils.buf2String(dataBuf.readBytes(productIdLen));
            // mcu设备的硬件版本
            device.setMcuHardVersion(dataBuf.readByte());
            // 软件版本
            device.setMcuSoftVersion(dataBuf.readShort());
            int port = XTUtils.UnsignedShort(dataBuf.readShort());
            if (verion >= 2) {
                int productType = XTUtils.UnsignedShort(dataBuf.readShort());
                device = DeviceAgent.getInstance().setProductType(device, productType);
            }
            //版本3的scan返回，加上了scan by mac或是scan by pid的类型
            /**
             * Bit 0：通过mac地址扫描（Scan by mac）
             Bit 1：表示通过pid扫描(Scan by pid)
             Bit 2～3:预留
             Bit 4 ~ 7：用户自定义数据

             */
            byte scanFlags = 0;
            byte dataFlags = 0;
            if (verion >= 3) {
                scanFlags = dataBuf.readByte();
                dataFlags = dataBuf.readByte();
            } else {
                dataFlags = dataBuf.readByte();
                scanFlags = dataFlags;
            }
            Log("scanFlag---->"+scanFlags);
            Log("dataFlag--->"+dataFlags);



            // 当一个device的flags里面定了deviceid的bit为1
            if (XTUtils.readFlagsBit(dataFlags, 0)) {
                // 读取这个字符串
                // 先读取字符串长度
                int len = dataBuf.readShort();
                String deviceName = XTUtils.buf2String(dataBuf.readBytes(len));
                device.setDeviceName(deviceName);
            }
            // SparseArray<DataPoint> points = null;
            if (XTUtils.readFlagsBit(dataFlags, 1)) {
                // byte[] buffPoint = dataBuf.readEndByte();
                // ReadBuffer readPoint = new ReadBuffer(buffPoint, 0);
                // points = parseDataPoint(device, readPoint);
                // device.setPoints(parseDataPoint(device, readPoint));

            }

            //YYPE SCAN MAC 1. SCAN PID 0;
            int type = 0;
            if (verion >= 3) {
                if (XTUtils.readFlagsBit(scanFlags, 0)) {
                    type = 1;
                } else if (XTUtils.readFlagsBit(scanFlags, 1)) {
                    type = 0;
                }
            } else {
                if (XTUtils.readFlagsBit(dataFlags, 4)) {
                    type = 1;
                } else {
                    type = 0;
                }
            }


            //scan by mac 不要更新accesske和init
            if (type == 0) {
                if (verion >= 2) {
                    //表示ACK已经设置
                    if (XTUtils.readFlagsBit(dataFlags, 2)) {
                        device = DeviceAgent.getInstance().setInit(true, device);
                        int accessKey = dataBuf.readInt();
                        device.setAccessKey(accessKey);
                    } else {
                        device.setAccessKey(-1);
                        device = DeviceAgent.getInstance().setInit(false, device);
                    }
                } else {
                    // 是否设置过密码
                    if (XTUtils.readFlagsBit(dataFlags, 2)) {
                        device = DeviceAgent.getInstance().setInit(true, device);
                    }
                }
            }
            // 赋值属性
            device = DeviceAgent.getInstance().setProperty(device, msg.getAddress(), byteMac, productId, port);

            XDevice newDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
            if (newDevice != null) {
                //scan by mac 不要更新accesske和init
                if (type == 0) {
                    newDevice = DeviceAgent.getInstance().setInit(device.isInit(), newDevice);
                    newDevice.setAccessKey(device.getAccessKey());
                }
                newDevice = DeviceAgent.getInstance().setProperty(newDevice, msg.getAddress(), byteMac, productId, port);
                newDevice = DeviceAgent.getInstance().setProductType(newDevice, device.getProductType());
                newDevice.setVersion(verion);
                if(!TextUtils.isEmpty(device.getDeviceName())){
                    newDevice.setDeviceName(device.getDeviceName());
                }
            } else {
                newDevice = device;
            }
            newDevice.setLocalAddress(msg.getRemoteSocket());
            // 加到内存
            XDeviceManage.getInstance().updataDevice(newDevice);
            StringBuilder tips = new StringBuilder();


            // 类型判断
            if (type == 1) {
                tips.append("read device: " + mac);
                SendTask task = Packet.getTask(mac + SdkConstants.TYPE_LOCAL_SCAN);
                if (task != null) {
                    Packet packet = new Packet(XlinkCode.SUCCEED);
                    packet.device = newDevice;
                    task.stopTime();
                    task.getListener().onResponse(packet);
                    tips.append(" Scaning by mac ");
                } else {
                    tips.append(" Scaning by mac task is null");
                }
                tips.append(" port " + newDevice.getPort());
                tips.append(" deviceId:" + newDevice.getDeviceId());
                tips.append(" productId:" + newDevice.getProductId());
            } else {
                tips.append("read device: " + mac);
                tips.append(" Scaning by productId ");
                tips.append("port " + newDevice.getPort());
                tips.append("deviceId:" + newDevice.getDeviceId());
                tips.append(" productId:" + newDevice.getProductId());

                if (newDevice.getVersion() >= 3) {
                    if ((newDevice.getSubKey() <= 0) && (newDevice.getAccessKey() > 0)) {
                        //获取SUBKEY
                        int ret = XlinkAgent.getInstance().getDeviceSubscribeKey(newDevice, newDevice.getAccessKey(), getSubscribeKeyListener);
                        if (ret < 0) {
                            // 扔出去
                            XlinkNetDispatcher.dispatchScan(newDevice);
                        }
                    } else {
                        XDeviceManage.getInstance().updataDevice(newDevice);
                        XlinkNetDispatcher.dispatchScan(newDevice);
                    }
                } else {
                    // 扔出去 v1 v2 默认accesskey=subkey
                    newDevice.setSubKey(newDevice.getAccessKey());
                    XDeviceManage.getInstance().updataDevice(newDevice);
                    XlinkNetDispatcher.dispatchScan(newDevice);
                }
            }

            Log(tips.toString());
            tips = null;
            // XlinkDeviceDispatcher.dispatchScan(device);
        } catch (IndexOutOfBoundsException e) {
            e.printStackTrace();
        }
    }

    private GetSubscribeKeyListener getSubscribeKeyListener = new GetSubscribeKeyListener() {
        @Override
        public void onGetSubscribekey(XDevice device, int code, int subKey) {
            // 扔出去 到扫描PID回调
            device.setSubKey(subKey);
            XDeviceManage.getInstance().updataDevice(device);
            XlinkNetDispatcher.dispatchScan(device);
        }
    };
}
