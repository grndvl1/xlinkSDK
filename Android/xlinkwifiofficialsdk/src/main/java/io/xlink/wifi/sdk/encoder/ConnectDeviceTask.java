package io.xlink.wifi.sdk.encoder;

import android.text.TextUtils;

import java.util.HashMap;

import io.xlink.wifi.sdk.DeviceAgent;
import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.XlinkTcpService;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.event.HandshakeWithDeviceListener;
import io.xlink.wifi.sdk.listener.ConnectDeviceListener;
import io.xlink.wifi.sdk.listener.SubscribeDeviceListener;
import io.xlink.wifi.sdk.manage.NetworkManage;
import io.xlink.wifi.sdk.manage.XDeviceManage;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * @author LiuXinYi
 * @version 1.0.0
 * @Date 2015年8月27日 下午3:34:29
 * @Description []
 */
public class ConnectDeviceTask extends BaseTask {

    //保存正在连接的Task队列
    private static final HashMap<String, ConnectDeviceTask> outerTask = new HashMap<String, ConnectDeviceTask>();
    private static final HashMap<String, ConnectDeviceTask> localTask = new HashMap<String, ConnectDeviceTask>();
    private long lastTime;

    private XDevice device;
    private String auth;
    private ConnectDeviceListener connectListener;
    protected int syncStatus;
    protected int outerStatus;
    protected Packet packet;

    //优先内网连接
    private boolean preInnerService;

    public ConnectDeviceTask(XDevice device, String auth,
                             ConnectDeviceListener connectListener) {
        this.auth = auth;
        this.connectListener = connectListener;
        this.device = device;
        lastTime = System.currentTimeMillis();
        syncStatus = initStatus();

    }

    /**
     * 设置连接模式
     * @param linkMode
     */
    public void setLinkMode(boolean linkMode){
        this.preInnerService=linkMode;
    }

    //    @Override
//    public int run() {
//        if (syncStatus == XlinkCode.SUCCEED) {
//            // 有内网环境
//            if (XlinkUdpService.isConnected() && XTUtils.isWifiActive()) {
//                syncStatus = XlinkAgent.scanByMac(this.device, scenListener);
//                putTask();
//                return syncStatus;
//            } else if (XlinkTcpService.isConnected()) {// 有公网环境
//                if (!this.device.isValidId()) {
//                    // 无设备id 订阅获取设备ID
//                    syncStatus = XlinkAgent.getInstance().subscribeDevice(
//                            this.device, auth, subDeviceListener);
//                    putTask();
//                    return syncStatus;
//                } else {
//                    // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
//                    syncStatus = DeviceAgent.getInstance().callSendProbe(
//                            this.device, probeListener);
//                    putTask();
//                    return syncStatus;
//                }
//            } else {
//                // 无网络环境
//                syncStatus = XlinkCode.NO_CONNECT_SERVER;
//            }
//
//        }
//        return syncStatus;
//    }
    @Override
    public int run() {
        if (syncStatus == XlinkCode.SUCCEED) {
            // 有网络环境， 内外网同时连接
            if ((XlinkUdpService.isConnected() && XTUtils.isWifiActive()) || XlinkTcpService.isConnected()) {
//                if (XlinkUdpService.isConnected() || XlinkTcpService.isConnected()) {

                if((XlinkUdpService.isConnected() && XTUtils.isWifiActive())) {
//                    if(XlinkUdpService.isConnected()) {
                    syncStatus = XlinkAgent.scanByMac(this.device, scenListener);
                    putlocalTask();

                    //如果模式是同时连接,则进行外网订阅或者发probe包
                    if (!preInnerService) {
                        if (!this.device.isValidId()) {
                            // 无设备id 订阅获取设备ID
                            outerStatus = XlinkAgent.getInstance().subscribeDevice(this.device, auth, subDeviceListener);
                            putOuterTask();
                        } else {
                            // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
                            outerStatus = DeviceAgent.getInstance().callSendProbe(this.device, probeListener);
                            putOuterTask();
                        }
                    }
                }else{
                    if (!this.device.isValidId()) {
                        // 无设备id 订阅获取设备ID
                        outerStatus = XlinkAgent.getInstance().subscribeDevice(this.device, auth, subDeviceListener);
                        putOuterTask();
                    } else {
                        // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
                        outerStatus = DeviceAgent.getInstance().callSendProbe(this.device, probeListener);
                        putOuterTask();
                    }
                }
            } else {
                // 无网络环境
                syncStatus = XlinkCode.NO_CONNECT_SERVER;
                outerStatus = XlinkCode.NO_CONNECT_SERVER;
            }
        }
        return ((syncStatus == XlinkCode.SUCCEED) || (outerStatus == XlinkCode.SUCCEED)) ? XlinkCode.SUCCEED : outerStatus;
    }


    private void putlocalTask() {
        if (syncStatus == XlinkCode.SUCCEED) {
            localTask.put(this.device.getMacAddress(), this);
        }
    }

    private void putOuterTask() {
        if (outerStatus == XlinkCode.SUCCEED) {
            outerTask.put(this.device.getMacAddress(), this);
        }
    }

    private HandshakeWithDeviceListener handshakeWithDeviceListener = new HandshakeWithDeviceListener() {

        @Override
        public void onHandshakeWithDevice(XDevice device, int code) {
            Packet packet = new Packet(XlinkCode.DEVICE_STATE_LOCAL_LINK);
            Log("shakehand callback code "+code);
            switch (code) {
                case XlinkCode.SUCCEED:
                    // 内网握手成功
                    if (canCallBack()) {
                        packet.device = device;
                        packet.device = DeviceAgent.getInstance().setDeviceStatus(XlinkCode.DEVICE_STATE_LOCAL_LINK, packet.device);
                        // 更新设备state
                        XDeviceManage.getInstance().updataDevice(packet.device);
                        callBack(packet);
                    }

                    if(preInnerService) {
                        if (!device.isValidId()) {
                            // 无设备id 订阅获取设备ID,进行外网连接
                            outerStatus = XlinkAgent.getInstance().subscribeDevice(device, auth, subDeviceListener);
                            putOuterTask();
                        } else {
                            // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
                            outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);
                            putOuterTask();
                        }
                    }
                    break;
                case XlinkCode.SERVER_CODE_INVALID_KEY:
                    // 设备密码错误
                    packet.code = XlinkCode.CONNECT_DEVICE_INVALID_KEY;
                    packet.device = device;
                    loackErrorCallBack(packet);
                    break;
                case XlinkCode.TIMEOUT:
                    // 内网握手超时
//                    if (!XlinkTcpService.isConnected()) { // 判断公网环境
                    packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                    packet.device = device;
                    loackErrorCallBack(packet);
//                    } else { // 有公网网络，发送探测包
//                        if (device.isValidId()) { // 有设备ID
//                            int ret = DeviceAgent.getInstance().callSendProbe(
//                                    device, probeListener);
//                            if (ret < 0) {
//                                Log("connectdevice subscribeDevice fail ret=="
//                                        + ret);
//                                packet.device = device;
//                                packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
//                                callBack(packet);
//                            }
//                        } else {// 无设备ID
//                            packet.device = device;
//                            packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
//                            callBack(packet);
//                        }
//                    }
                    break;
                default:
                    packet.code = code;
                    packet.device = device;
                    loackErrorCallBack(packet);
                    // connectListener.onResponse(packet);
                    // 内网 handshake 其他错误码。
                    Log("handshake error code:" + code);
                    break;
            }

            // if (code == XlinkCode.SUCCEED) {
            // } else if (code == XlinkCode.SERVER_CODE_INVALID_KEY) {
            // } else if (code == XlinkCode.TIMEOUT) {
            // } else {
            // // 待定 内网握手还有其他错误码吗？
            // }
        }
    };
    private SubscribeDeviceListener subDeviceListener = new SubscribeDeviceListener() {

        @Override
        public void onSubscribeDevice(XDevice device, int code) {
            Packet packet = new Packet(code);
            packet.device = device;
            switch (code) {
                case XlinkCode.SUCCEED:
                    if (canCallBack()) {
                        if (device.getDeviceId() == 0) {
                            packet.code = XlinkCode.CONNECT_DEVICE_SERVER_ERROR;
                        } else {
                            packet.code = XlinkCode.DEVICE_STATE_OUTER_LINK;
                            packet.device = DeviceAgent.getInstance().setDeviceStatus(
                                    XlinkCode.DEVICE_STATE_OUTER_LINK, packet.device);
                            XDeviceManage.getInstance().updataDevice(packet.device);
                            XlinkAgent.getInstance().sendProbe(packet.device);
                        }
                        callBack(packet);
                    }
                    break;
                case XlinkCode.SERVER_CODE_INVALID_KEY:
                    // 密码错误
                    packet.code = XlinkCode.CONNECT_DEVICE_INVALID_KEY;
                    packet.device = device;
                    outerErrorCallBack(packet);
                    // connectListener.onResponse(packet);
                    break;
                case XlinkCode.SERVER_CODE_UNAVAILABLE_ID:
                    // 设备ID错误，非法的设备ID
                    packet.code = XlinkCode.SERVER_CODE_UNAUTHORIZED;
                    packet.device = device;
                    outerErrorCallBack(packet);
                    // connectListener.onResponse(packet);
                    break;
                default:
                    Log("subscribe fail code:" + code);
                    packet.code = code;
                    packet.device = device;
                    outerErrorCallBack(packet);
                    break;
            }
        }
    };
    private BaseListener probeListener = new BaseListener() {

        @Override
        public void onResponse(Packet packet) {

            switch (packet.code) {
                case XlinkCode.SUCCEED:
                    Log("cloud probe succeed  device state online ");
                    // 公网探测成功 标识为 公网环境
                    if (canCallBack()) {
                        packet.code = XlinkCode.DEVICE_STATE_OUTER_LINK;
                        // packet.device.setStates(XlinkCode.DEVICE_STATE_OUTER_LINK);
                        packet.device = DeviceAgent.getInstance().setDeviceStatus(
                                XlinkCode.DEVICE_STATE_OUTER_LINK, packet.device);
                        XDeviceManage.getInstance().updataDevice(packet.device);
                        callBack(packet);
                    }
                    break;
                case XlinkCode.SERVER_CODE_UNAUTHORIZED:
                    Log("cloud probe device not subscribe "
                            + packet.device.getDeviceId());
                    // 这里无订阅关系，主动去订阅一下，订阅成功再探测
                    int ret = XlinkAgent.getInstance().subscribeDevice(
                            packet.device, auth, subDeviceListener);
                    if (ret < 0) {
                        packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                        // connectListener.onResponse(packet);
                        outerErrorCallBack(packet);
                    }
                    break;
                case XlinkCode.TIMEOUT:
                    Log("cloud probe packet timeout");
                    // 发送探测数据超时
                    packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                    // connectListener.onResponse(packet);
                    outerErrorCallBack(packet);
                    break;
                case XlinkCode.SERVER_CODE_INVALID_KEY:
                    // 密码错误
                    packet.code = XlinkCode.CONNECT_DEVICE_INVALID_KEY;
                    // connectListener.onResponse(packet);
                    outerErrorCallBack(packet);
                    break;
                case XlinkCode.SERVER_CODE_UNAVAILABLE_ID:
                    // 设备id错误
                    packet.code = XlinkCode.CONNECT_DEVICE_NO_ACTIVATE;
                    // connectListener.onResponse(packet);
                    outerErrorCallBack(packet);
                    break;
                default:
                    // 其他探测包错误码，认为设备不在线
                    Log("cloud probe error code:" + packet.code);
                    packet.code = XlinkCode.CONNECT_DEVICE_OFFLINE;
                    // connectListener.onResponse(packet);
                    outerErrorCallBack(packet);
                    break;
            }

        }
    };
    private BaseListener scenListener = new BaseListener() {

        @Override
        public void onResponse(Packet packet) {
            // TODO Auto-generated method stub
            int handret = -1;
            switch (packet.code) {
                case XlinkCode.SUCCEED:
                    Log("scan by mac succeed :" + packet.device.getAddress());
                    handret = DeviceAgent.getInstance().callhandshakeWithDevice(
                            packet.device, auth, handshakeWithDeviceListener, 2);

                    break;
                case XlinkCode.TIMEOUT:
                    Log("scan time out");
//                    if(preInnerService){
//                        //如果是内网优先,则超时直接连接外网
//                        if (!device.isValidId()) {
//                            // 无设备id 订阅获取设备ID,进行外网连接
//                            outerStatus = XlinkAgent.getInstance().subscribeDevice(device, auth, subDeviceListener);
//                            putOuterTask();
//                        } else {
//                            // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
//                            outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);
//                            putOuterTask();
//                        }
//
//                    }else {
                        handret = DeviceAgent.getInstance().callhandshakeWithDevice(
                                ConnectDeviceTask.this.device, auth,
                                handshakeWithDeviceListener, 2);
//                    }
                    break;
                default:
                    break;
            }
            if (handret < 0) {
                Log("call handshakeWithDevice fail code:" + handret);
                packet.device = ConnectDeviceTask.this.device;
                packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                loackErrorCallBack(packet);

            }
        }
    };

    @Override
    public void callBack(Packet packet) {
        if (outerTask.containsKey(ConnectDeviceTask.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask.this.device.getMacAddress())) {
            outerTask.remove(ConnectDeviceTask.this.device.getMacAddress());
            localTask.remove(ConnectDeviceTask.this.device.getMacAddress());
            connectListener.onResponse(packet);
        }
    }

    private boolean canCallBack() {
        return (outerTask.containsKey(ConnectDeviceTask.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask.this.device.getMacAddress()));
    }


    public void loackErrorCallBack(Packet packet) {
        //如果内网或外网还有任务就抛错误回调，否则不处理
        if (outerTask.containsKey(ConnectDeviceTask.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask.this.device.getMacAddress())) {
            //移除内外任务
            localTask.remove(ConnectDeviceTask.this.device.getMacAddress());
            if (!outerTask.containsKey(ConnectDeviceTask.this.device.getMacAddress())) {

                if(preInnerService) {
                    if (!this.device.isValidId()) {
                        // 无设备id 订阅获取设备ID
                        outerStatus = XlinkAgent.getInstance().subscribeDevice(this.device, auth, subDeviceListener);
                        putOuterTask();
                    } else {
                        // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
                        outerStatus = DeviceAgent.getInstance().callSendProbe(this.device, probeListener);
                        putOuterTask();
                    }
                }else {
                    if (this.packet != null) {
                        //返回外网错误回调
                        connectListener.onResponse(this.packet);
                    } else {
                        connectListener.onResponse(packet);
                    }
                }
            }
        }
    }

    public void outerErrorCallBack(Packet packet) {
        //如果内网或外网还有任务就抛错误回调，否则不处理
        if (outerTask.containsKey(ConnectDeviceTask.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask.this.device.getMacAddress())) {
            outerTask.remove(ConnectDeviceTask.this.device.getMacAddress());
            if (!localTask.containsKey(ConnectDeviceTask.this.device.getMacAddress())) {
                connectListener.onResponse(packet);
            } else {
                //保存外网的错误回调
                this.packet = packet;
            }
        }
    }


    @Override
    public int initStatus() {
        if (TextUtils.isEmpty(auth) || connectListener == null) {
            return syncStatus = XlinkCode.INVALID_PARAM;

        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return syncStatus = XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return syncStatus = XlinkCode.ERROR_DEVICE;
        }
//        ConnectDeviceTask task = connectTask.get(device.getMacAddress());
//        if (task != null) {
//            if (System.currentTimeMillis() - task.lastTime > 14000) {
//                connectTask.remove(device.getMacAddress());
//            } else {
//                return syncStatus = XlinkCode.ALREADY_EXIST;
//            }
//        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return syncStatus = XlinkCode.NO_DEVICE;
        }
        this.device = sdkDevice;
        this.device.setAuthkey(auth);
        return XlinkCode.SUCCEED;
    }

}
