package io.xlink.wifi.sdk.encoder;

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
public class ConnectDeviceTask2 extends BaseTask {

    private HashMap<String, ConnectDeviceTask2> outerTask = new HashMap<String, ConnectDeviceTask2>();
    private HashMap<String, ConnectDeviceTask2> localTask = new HashMap<String, ConnectDeviceTask2>();
    private long lastTime;

    private XDevice device;
    private int accessKey;
    private int subKey;
    private ConnectDeviceListener connectListener;
    protected int syncStatus;
    protected int outerStatus;
    protected Packet packet;

    //优先内网连接
    private boolean preInnerService;

    // private final int CLOUDCONNECT=1;
    //private Handler mHandler;

    public ConnectDeviceTask2(XDevice xdevice, int accessKey,
                              ConnectDeviceListener connectListener) {
        this.accessKey = accessKey;
        this.subKey = accessKey;
        this.connectListener = connectListener;
        this.device = xdevice;
        lastTime = System.currentTimeMillis();
        syncStatus = initStatus();
        outerStatus = syncStatus;
        //initHandler();
    }

    public ConnectDeviceTask2(XDevice device, int accessKey, int subKey,
                              ConnectDeviceListener connectListener) {
        this.accessKey = accessKey;
        this.subKey = subKey;
        this.connectListener = connectListener;
        this.device = device;
        lastTime = System.currentTimeMillis();
        syncStatus = initStatus();
        outerStatus = syncStatus;
        //initHandler();
    }

    /*private void initHandler(){
        mHandler=new Handler(XTUtils.mContext.getMainLooper()){
            @Override
            public void handleMessage(Message msg) {
                super.handleMessage(msg);
                if(msg.what==CLOUDCONNECT){
                    if (device.isValidId()) {
                        // 有deviceID 直接发送探测包
                        if (device.isValidId()) {
                            Log("try to cloud connect");
                            outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);
                            putOuterTask();
                        }
                    }
                }
            }
        };
    }*/

    /**
     * 设置连接模式
     *
     * @param linkMode
     */
    public void setLinkMode(boolean linkMode) {
        this.preInnerService = linkMode;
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
//                    syncStatus = XlinkAgent.getInstance().subscribeDevice(this.device, accessKey, subDeviceListener);
//                    putTask();
//                    return syncStatus;
//                } else {
//                    // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
//                    syncStatus = DeviceAgent.getInstance().callSendProbe(this.device, probeListener);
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

                //内网连接
                //如果内网连接上则先进行内网连接,否则直接进行外网连接
                if ((XlinkUdpService.isConnected() && XTUtils.isWifiActive())) {
                    syncStatus = XlinkAgent.scanByMac(this.device, scenListener);
                    putlocalTask();

                    //如果模式是同时连接,则进行外网订阅或者发probe包,否则等
                    if (!preInnerService) {
                      /*  mHandler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                if (device.isValidId()) {
                                    // 有deviceID 直接发送探测包
                                    outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);
                                    putOuterTask();
                                }
                            }
                        },2000);*/

                        if (device.isValidId() && !device.isCloudControlDev()) {
                            // 有deviceID 直接发送探测包
                            outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);
                            putOuterTask();
                        }

                        // mHandler.sendEmptyMessageDelayed(CLOUDCONNECT,5000);
                    }
                } else {
                    //外网连接
                    if (this.device.isValidId()) {
                        // 有deviceID 直接发送探测包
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
            Log("shakeHand callback code-->" + code);
            switch (code) {
                case XlinkCode.SUCCEED:
                    if (canCallBack()) {
                        Log("lan control device");
                        // 内网握手成功
                        packet.device = device;
                        packet.device = DeviceAgent.getInstance().setDeviceStatus(XlinkCode.DEVICE_STATE_LOCAL_LINK, packet.device);
                        // 更新设备state
                        XDeviceManage.getInstance().updataDevice(packet.device);
                        //callBack(packet);

                        if (localTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress())) {
                            //移除内外任务
                            localTask.remove(ConnectDeviceTask2.this.device.getMacAddress());
                        }

                        //loackErrorCallBack(packet);
                        connectListener.onResponse(packet);

                        if (preInnerService) {
                            if (device.isValidId() && !device.isCloudControlDev()) {
                                // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
                                outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);
                            }
                        /*    if (!device.isValidId()) {
                                // 无设备id 订阅获取设备ID,进行外网连接
                                if (device.getVersion() >= 3) {
                                    outerStatus = XlinkAgent.getInstance().subscribeDevice(device, subKey, subDeviceListener);
                                } else {
                                    outerStatus = XlinkAgent.getInstance().subscribeDevice(device, accessKey, subDeviceListener);
                                }

                            } else {
                                // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
                                outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);

                            }*/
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
                    packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                    packet.device = device;
                    loackErrorCallBack(packet);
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
                            Log("cloud control device");
                            packet.code = XlinkCode.DEVICE_STATE_OUTER_LINK;
                            packet.device = DeviceAgent.getInstance().setDeviceStatus(XlinkCode.DEVICE_STATE_OUTER_LINK, packet.device);
                            XDeviceManage.getInstance().updataDevice(packet.device);
                            XlinkAgent.getInstance().sendProbe(packet.device);
                        }
                        //callBack(packet);
                        outerErrorCallBack(packet);
                        connectListener.onResponse(packet);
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
                    if (canCallBack()) {
                        Log("cloud control device");
                        // 公网探测成功 标识为 公网环境
                        packet.code = XlinkCode.DEVICE_STATE_OUTER_LINK;
                        // packet.device.setStates(XlinkCode.DEVICE_STATE_OUTER_LINK);
                        packet.device = DeviceAgent.getInstance().setDeviceStatus(XlinkCode.DEVICE_STATE_OUTER_LINK, packet.device);
                        XDeviceManage.getInstance().updataDevice(packet.device);
                        //callBack(packet);
                        outerErrorCallBack(packet);
                        connectListener.onResponse(packet);
                    }
                    break;
                case XlinkCode.SERVER_CODE_UNAUTHORIZED:
                    Log("cloud probe device not subscribe " + packet.device.getDeviceId());
                    // 这里无订阅关系，主动去订阅一下，订阅成功再探测
                    int ret = 0;
                    /*if (device.getVersion() >= 3) {
                        ret = XlinkAgent.getInstance().subscribeDevice(packet.device, subKey, subDeviceListener);
                    } else {
                        ret = XlinkAgent.getInstance().subscribeDevice(packet.device, accessKey, subDeviceListener);
                    }*/

                    //if (ret < 0) {
                    packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                    // connectListener.onResponse(packet);
                    outerErrorCallBack(packet);
                    //}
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

    int handret = -1;
    private BaseListener scenListener = new BaseListener() {

        @Override
        public void onResponse(final Packet packet) {
            // TODO Auto-generated method stub
            if (packet.code == XlinkCode.SUCCEED) {
                Log("scan by mac succeed :" + packet.device.getAddress());
                handret = DeviceAgent.getInstance().callhandshakeWithDevice(packet.device, accessKey, handshakeWithDeviceListener, 6);
            } else if (packet.code == XlinkCode.TIMEOUT) {
                handret = DeviceAgent.getInstance().callhandshakeWithDevice(ConnectDeviceTask2.this.device, accessKey, handshakeWithDeviceListener, 6);
            }

            if (handret < 0) {
                Log("call handshakeWithDevice fail code:" + handret);
                packet.device = ConnectDeviceTask2.this.device;
                packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                loackErrorCallBack(packet);
            }
            // }

         /*   switch (packet.code) {
                case XlinkCode.SUCCEED:


                    break;
                case XlinkCode.TIMEOUT:
                    Log("scan timeout");
//                    if(preInnerService){
//                        //如果是内网优先,则超时直接连接外网
//                        if (!device.isValidId()) {
//                            // 无设备id 订阅获取设备ID,进行外网连接
//                            if (device.getVersion() >= 3) {
//                                outerStatus = XlinkAgent.getInstance().subscribeDevice(device, subKey, subDeviceListener);
//                            } else {
//                                outerStatus = XlinkAgent.getInstance().subscribeDevice(device, accessKey, subDeviceListener);
//                            }
//                            putOuterTask();
//                        } else {
//                            // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
//                            outerStatus = DeviceAgent.getInstance().callSendProbe(device, probeListener);
//                            putOuterTask();
//                        }
//
//                    }else {
                        handret = DeviceAgent.getInstance().callhandshakeWithDevice(ConnectDeviceTask2.this.device, accessKey, handshakeWithDeviceListener, 2);
//                    }
                    break;
                default:
                    break;
            }
            if (handret < 0) {
                Log("call handshakeWithDevice fail code:" + handret);
                packet.device = ConnectDeviceTask2.this.device;
                packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                loackErrorCallBack(packet);
            }*/
        }
    };

    @Override
    public void callBack(Packet packet) {
        if (outerTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress())) {
            outerTask.remove(ConnectDeviceTask2.this.device.getMacAddress());
            localTask.remove(ConnectDeviceTask2.this.device.getMacAddress());
           /* if(mHandler!=null) {
                Log("remove cloud connect task");
                mHandler.removeMessages(CLOUDCONNECT);
            }*/
            connectListener.onResponse(packet);
        }
    }

    private boolean canCallBack() {
        return (outerTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress()));
    }

    public void loackErrorCallBack(Packet packet) {
        //如果内网或外网还有任务就抛错误回调，否则不处理
        if (outerTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress())) {
            //移除内外任务
            localTask.remove(ConnectDeviceTask2.this.device.getMacAddress());
            connectListener.onResponse(packet);
         /*   if (!outerTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress())) {

                if (preInnerService) {
                    if (device.isValidId() && !device.isCloudControlDev()) {
                        // 有设备ID 发送探测包。这里不代表订阅成功，都是未知
                        outerStatus = DeviceAgent.getInstance().callSendProbe(this.device, probeListener);
                        putOuterTask();
                    }
                } else {
                    if (this.packet != null) {
                        //返回外网错误回调
                        connectListener.onResponse(this.packet);
                    } else {
                        connectListener.onResponse(packet);
                    }
                }
            }*/
        }
    }

    public void outerErrorCallBack(Packet packet) {
        //如果内网或外网还有任务就抛错误回调，否则不处理
        if (outerTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress()) || localTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress())) {
            outerTask.remove(ConnectDeviceTask2.this.device.getMacAddress());
            if (!localTask.containsKey(ConnectDeviceTask2.this.device.getMacAddress())) {
                connectListener.onResponse(packet);
            } else {
                //保存外网的错误回调
                this.packet = packet;
            }
        }
    }


    @Override
    public int initStatus() {
        if ((accessKey < 0) || (accessKey > 999999999)) {
            return syncStatus = XlinkCode.INVALID_PARAM;
        }
        if (connectListener == null) {
            return syncStatus = XlinkCode.INVALID_PARAM;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return syncStatus = XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return syncStatus = XlinkCode.ERROR_DEVICE;
        }
//        ConnectDeviceTask2 task = connectTask.get(device.getMacAddress());
//        if (task != null) {
//            if (System.currentTimeMillis() - task.lastTime > 5000) {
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
        return XlinkCode.SUCCEED;
    }

}
