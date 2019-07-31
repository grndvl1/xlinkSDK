package io.xlink.wifi.sdk;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.List;
import java.util.logging.Logger;

import io.xlink.wifi.sdk.bean.DataPoint;
import io.xlink.wifi.sdk.encoder.ConnectDeviceTask;
import io.xlink.wifi.sdk.encoder.ConnectDeviceTask2;
import io.xlink.wifi.sdk.encoder.EncodeBuffer;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.PacketEncoder;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.event.HandshakeWithDeviceListener;
import io.xlink.wifi.sdk.event.XlinkNetDispatcher;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.listener.ConnectDeviceListener;
import io.xlink.wifi.sdk.listener.GetSubscribeKeyListener;
import io.xlink.wifi.sdk.listener.LogListener;
import io.xlink.wifi.sdk.listener.RenameDeviceListener;
import io.xlink.wifi.sdk.listener.ScanDeviceListener;
import io.xlink.wifi.sdk.listener.SendPipeListener;
import io.xlink.wifi.sdk.listener.SetDataPointListener;
import io.xlink.wifi.sdk.listener.SetDeviceAccessKeyListener;
import io.xlink.wifi.sdk.listener.SubscribeDeviceListener;
import io.xlink.wifi.sdk.listener.XlinkNetListener;
import io.xlink.wifi.sdk.manage.NetworkManage;
import io.xlink.wifi.sdk.manage.XDeviceManage;
import io.xlink.wifi.sdk.tcp.PacketWriter;
import io.xlink.wifi.sdk.tcp.TcpSendPacket;
import io.xlink.wifi.sdk.udp.UdpSendPacket;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.SharedPreferencesUtil;
import io.xlink.wifi.sdk.util.XTUtils;
import io.xlink.wifi.sdk.util.XlinkDTSLUtils;

/**
 * SDK 唯一入口。
 */
public final class XlinkAgent {

    private boolean preInnerService = false;

    private static boolean useDefaultSyncResponse = true;

    private static boolean isUseDTLS = false;

    private XlinkAgent() {

    }

    /**
     * 设置连接模式是否为优先内网连接
     *
     * @param preInnerService
     */
    public void setPreInnerServiceMode(boolean preInnerService) {
        this.preInnerService = preInnerService;
    }

    public static void setUseDefaultSyncResponse(boolean isUse) {
        useDefaultSyncResponse = isUse;
    }

    public static boolean getUseDefaultSyncResponse() {
        return useDefaultSyncResponse;
    }

    public static boolean getUseDTLS() {
        return isUseDTLS;
    }

    public boolean isStop = false;

    private static int tcpJobID = 0;
    private static int udpJobID = 0;

    /**
     * 初始化Xlink SDK。 在自定义的 application的onCreate中调用这方法。<br>
     *
     * @param mContext app context 实例
     */
    public static void init(Context mContext) {
        initJobID();
        // , String apiKey
        XTUtils.mContext = mContext;
        XTUtils.initHandler();
        isInit = true;
        SharedPreferencesUtil.init(mContext);

        initDTLS();
    }

    private static void initJobID() {
        int curTimeMills = (int) (System.currentTimeMillis() / 1000);
        tcpJobID = curTimeMills;
        udpJobID = curTimeMills + 1;
    }

    /**
     * 获取XlinkAgent 的全局唯一实例
     *
     * @return
     */
    public static XlinkAgent getInstance() {
        return SingletonFactory.instance;
    }

    /* 此处使用一个内部类来维护单例 */
    private static class SingletonFactory {
        private static XlinkAgent instance = new XlinkAgent();
    }

    /**
     * 启动内网服务，可和设备直连，不需要xlink服务器。<br>
     * 注意：必须要在AndroidManifest中注册XlinkUdpService
     *
     * @return 返回的Code 参见常量表
     */
    public int start() {
        isStop = false;
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        NetworkManage.getInstance().init();
        if (XlinkUdpService.isConnected()) {
            return XlinkCode.ALREADY_EXIST;
        }
        startInnerService();
        if (getUseDTLS()) {
            XlinkDTSLUtils.getInstance().startup();
        }
        return XlinkCode.SUCCEED;
    }


    /**
     * 登录到xlink 服务器。<brs> 注意：必须要在AndroidManifest中注册XlinkTcpService
     *
     * @param appid   appId
     * @param authKey 登录key
     * @return 返回的Code 参见常量表
     */
    public int login(int appid, String authKey) {
        if (appid == 0 || TextUtils.isEmpty(authKey)) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (XlinkTcpService.isConnected() || XlinkTcpService.connecting) {
            return XlinkCode.ALREADY_EXIST;
        }
        if (appid == 0 || TextUtils.isEmpty(authKey)) {
            return XlinkCode.INVALID_PARAM;
        }
        NetworkManage.getInstance().init();
        startOuterNetService(appid, authKey);
        return XlinkCode.SUCCEED;
    }

    /**
     * 停止sdk,并释放所有sdk资源。<br>
     * 会清理 数据模版<br>
     * 会清理 设备列表<br>
     * 会停止 后台服务<br>
     */
    public synchronized void stop() {
        if (!isInit) {
            return;
        }
        isStop = true;
        SharedPreferencesUtil.keepShared(SdkConstants.APP_ID, 0);
        SharedPreferencesUtil.keepShared(SdkConstants.APP_KEY, "");
        NetworkManage.getInstance().destroy();
        // XlinkNetDispatcher.clear();
        stopInnerService();
        // TODO 这里是主线程延迟0.3毫秒，等待内网向设备发送退出包不知道合不合理
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        Log.v("NDK", "stopInnerSocket");
        if (XlinkUdpService.getInstance() != null) {
            XlinkUdpService.getInstance().shutdown(false, 0);
            XlinkUdpService.getInstance().stopJobService();
            JobScheduler mJobScheduler = (JobScheduler) XTUtils.mContext.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            mJobScheduler.cancel(getUdpJobID());
        }

        Intent service = new Intent(XTUtils.mContext,
                XlinkUdpService.class);
        XTUtils.mContext.stopService(service);
        isStopInner = false;
        XDeviceManage.getInstance().removeAllDevice();


        stopOuterNetService(0);
        PacketWriter.getInstance().shutdown();
        XlinkDTSLUtils.getInstance().clearQueue();
    }

    /**
     * 清空消息队列
     */
    public synchronized void clearPacketQueue() {
        if (!isInit) {
            return;
        }
        PacketWriter.getInstance().clearPacketQueue();
    }

    /**
     * 通过productId来扫描设备
     *
     * @param productId 设备的产品id
     * @param listener  监听器，在{@link ScanDeviceListener#onGotDeviceByScan(XDevice)}<br>
     *                  回调扫描到的设备
     * @return 返回的Code 参见常量表
     */
    public int scanDeviceByProductId(String productId,
                                     ScanDeviceListener listener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!XlinkUdpService.isConnected()) {
            startInnerService();
            return XlinkCode.NO_CONNECT_SERVER;
        }
        if (TextUtils.isEmpty(productId)) {
            return XlinkCode.INVALID_PARAM;
        }
        if (TextUtils.isEmpty(XTUtils.getLocAddress())) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        XlinkNetDispatcher.setScanListener(listener);
        UdpSendPacket.getInstance().sendScanByPid(productId);
        return XlinkCode.SUCCEED;
    }

    public static int scanByMac(XDevice xDevice, BaseListener scanlistener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (!XlinkUdpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }

        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(xDevice.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
//        SendTask oldTask = Packet.getTask(xDevice.getMacAddress() + SdkConstants.TYPE_LOCAL_SCAN);
//        if (oldTask != null) {
//            Log("error: device mac :" + xDevice.getMacAddress() + " scanByMac already exist return!");
//            return XlinkCode.ALREADY_EXIST;//
//        }
        UdpSendPacket.getInstance().sendScanByMac(xDevice, scanlistener);
        return XlinkCode.SUCCEED;
    }

    /**
     * json 序列化成设备
     *
     * @param jsonObject {"protocol":1
     *                   "device":{
     *                   "macAddress":"MAC地址",
     *                   "deviceID":设备ID,
     *                   "version":SDK版本号,
     *                   "mcuHardVersion":硬件版本号,
     *                   "mucSoftVersion":MCU软件版本号,
     *                   "productID":"产品ID",
     *                   "accesskey":accesskey
     *                   }}
     * @return 返回Xlink可识别设备
     */
    public static XDevice JsonToDevice(JSONObject jsonObject) {
        if (jsonObject == null) {
            return null;
        }
        return DeviceAgent.getInstance().jsonToDevice(jsonObject);
    }

    /**
     * 设备序列化成json
     *
     * @param device
     * @return 返回XDevice 的jsonObject对象,如果为空，则此设备有残缺属性，不可用
     * {"protocol":1
     * "device":{
     * "macAddress":"MAC地址",
     * "deviceID":设备ID,
     * "version":SDK版本号,
     * "mcuHardVersion":硬件版本号,
     * "mucSoftVersion":MCU软件版本号,
     * "productID":"产品ID",
     * "accesskey":accesskey
     * }}
     */
    public static JSONObject deviceToJson(XDevice device) {
        if (device == null) {
            return null;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());

        if (sdkDevice == null) {
            sdkDevice = device;
        }
        sdkDevice.setDeviceName(device.getDeviceName());
        JSONObject json = null;
        try {
            json = DeviceAgent.getInstance().deviceToJson(device);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return json;
    }

    /**
     * 废弃，被 {@link #subscribeDevice(XDevice, int, SubscribeDeviceListener)}代替
     * 订阅设备(必须有公网环境) <br>
     * (如果在公网环境下使用
     * {@link XlinkAgent#connectDevice(XDevice, String, ConnectDeviceListener)
     * })
     * 连接设备接口，该方法会自动订阅
     *
     * @param device   设备
     * @param authCode 设备授权码，
     * @param listener 订阅监听器
     * @return 返回的Code 参见常量表。
     */
    @Deprecated
    public int subscribeDevice(XDevice device, String authCode, SubscribeDeviceListener listener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (TextUtils.isEmpty(authCode)) {
            return XlinkCode.INVALID_PARAM;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        if (!XlinkTcpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        TcpSendPacket.getInstance().subscriptionDevice(sdkDevice, authCode,
                listener);
        return XlinkCode.SUCCEED;
    }


    /**
     * 订阅设备(必须有公网环境) <br>
     * (如果在公网环境下使用
     * {@link XlinkAgent#connectDevice(XDevice, String, ConnectDeviceListener)
     * })
     * 连接设备接口，该方法会自动订阅
     *
     * @param device   设备
     * @param subkey   accessKey，
     * @param listener 订阅监听器
     * @return 返回的Code 参见常量表。
     */
    public int subscribeDevice(XDevice device, int subkey, SubscribeDeviceListener listener) {
        if (device.getVersion() >= 2) {
            if (!isInit) {
                return XlinkCode.NO_INIT;
            }
            if ((subkey < 0) || (subkey > 999999999)) {
                return XlinkCode.INVALID_PARAM;

            }
            if (XDeviceManage.getInstance().isErrorDeivce(device)) {
                return XlinkCode.ERROR_DEVICE;
            }
            if (!XlinkTcpService.isConnected()) {
                return XlinkCode.NO_CONNECT_SERVER;
            }
            XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
            if (sdkDevice == null) {
                return XlinkCode.NO_DEVICE;
            }
            TcpSendPacket.getInstance().subscriptionDevice(sdkDevice, subkey, listener);
            return XlinkCode.SUCCEED;
        } else {
            return subscribeDevice(device, subkey + "", listener);
        }
    }

    /**
     * 废弃，被 {@link #unsubscribeDevice(XDevice, int, SubscribeDeviceListener)}代替
     * 解绑设备，如果和设备有过公网连接，并且无内网环境也能正常控制设备时，需要解绑(必须有公网环境)
     *
     * @param device   设备
     * @param authCode 设备授权码，
     * @param listener 订阅监听器
     * @return 返回的Code 参见常量表。
     */
    @Deprecated
    public int unsubscribeDevice(XDevice device, String authCode, SubscribeDeviceListener listener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (TextUtils.isEmpty(authCode)) {
            return XlinkCode.INVALID_PARAM;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        if (!XlinkTcpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        TcpSendPacket.getInstance().unsubscribeDevice(sdkDevice, authCode, listener);
        return XlinkCode.SUCCEED;
    }


    /**
     * 废弃，请使用HTTP接口解除订阅关系
     * 解绑设备，如果和设备有过公网连接，并且无内网环境也能正常控制设备时，需要解绑(必须有公网环境)
     *
     * @param device    设备
     * @param accessKey accessKey，
     * @param listener  订阅监听器
     * @return 返回的Code 参见常量表。
     */
    @Deprecated
    public int unsubscribeDevice(XDevice device, int accessKey, SubscribeDeviceListener listener) {
        if (device.getVersion() >= 2) {
            if (!isInit) {
                return XlinkCode.NO_INIT;
            }
            if ((accessKey < 0) || (accessKey > 999999999)) {
                return XlinkCode.INVALID_PARAM;
            }
            if (XDeviceManage.getInstance().isErrorDeivce(device)) {
                return XlinkCode.ERROR_DEVICE;
            }
            if (!XlinkTcpService.isConnected()) {
                return XlinkCode.NO_CONNECT_SERVER;
            }
            XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                    device.getMacAddress());
            if (sdkDevice == null) {
                return XlinkCode.NO_DEVICE;
            }
            // if (!sdkDevice.isValidId()) {
            // return ResponseCode.INVALID_DEVICE_ID;
            // }
            TcpSendPacket.getInstance().unsubscribeDevice(sdkDevice, accessKey, listener);
            return XlinkCode.SUCCEED;
        } else {
            return unsubscribeDevice(device, accessKey + "", listener);
        }
    }

    /**
     * 废弃，被 {@link #setLocalDeviceAccessKey(XDevice, int, SetDeviceAccessKeyListener)}代替
     * 本地修改设备授权码（非云端，局域网直连设备）
     *
     * @param device       设备
     * @param oldAuthorize 旧的授权码
     * @param newAuthorize 新的授权码
     * @param listener     回调，返回是否设置成功.
     * @return 返回的Code 参见常量表
     */
    @Deprecated
    private int setLocalDeviceAuthorizeCode(XDevice device, String oldAuthorize, String newAuthorize, SetDeviceAccessKeyListener listener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (TextUtils.isEmpty(oldAuthorize) || TextUtils.isEmpty(newAuthorize)
                || listener == null) {
            return XlinkCode.INVALID_PARAM;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        device.setAuthkey(newAuthorize);
        try {
            device.setAccessKey(Integer.parseInt(newAuthorize));
        } catch (Exception e) {

        }
        return UdpSendPacket.getInstance().sendLocalPassWord(sdkDevice,
                oldAuthorize, newAuthorize, listener);
        // return XlinkCode.SUCCEED;
    }

    /**
     * 本地修改ACCESSKEY（非云端，局域网直连设备）
     *
     * @param device    设备
     * @param accessKey accessKey
     * @param listener  回调，返回是否设置成功.
     * @return 返回的Code 参见常量表
     */
    private int setLocalDeviceAccessKey(XDevice device, final int accessKey, final SetDeviceAccessKeyListener listener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if ((accessKey <= 0) || (accessKey > 999999999)) {
            return XlinkCode.INVALID_PARAM;

        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        device.setAccessKey(accessKey);
        device.setAuthkey(accessKey + "");

        return UdpSendPacket.getInstance().sendLocalAccessKey(sdkDevice, accessKey, new SetDeviceAccessKeyListener() {
            @Override
            public void onSetLocalDeviceAccessKey(final XDevice device, final int code, final int messageId) {
                if (code == XlinkCode.SUCCEED) {
                    if (device.getVersion() >= 3) {
                        //自动获取SUBKEY
                        int ret = XlinkAgent.getInstance().getDeviceSubscribeKey(device, device.getAccessKey(), new GetSubscribeKeyListener() {
                            @Override
                            public void onGetSubscribekey(XDevice subkeyDevice, int subkeyCode, int subKey) {
                                device.setSubKey(subKey);
                                listener.onSetLocalDeviceAccessKey(device, code, messageId);
                            }
                        });
                        if (ret < 0) {
                            listener.onSetLocalDeviceAccessKey(device, code, messageId);
                        }
                    } else {
                        device.setSubKey(accessKey);
                        listener.onSetLocalDeviceAccessKey(device, code, messageId);
                    }
                } else {
                    listener.onSetLocalDeviceAccessKey(device, code, messageId);
                }
            }
        });
    }

    /**
     * 本地发送数据透传 （非云端，局域网直连设备）
     *
     * @param device   设备
     * @param data     数据
     * @param listener 监听器
     * @return 返回的Code 参见常量表
     */
    private int sendLocalPipeData(XDevice device, byte flag, byte[] data, int timeOut, SendPipeListener listener) {
        if (data == null || listener == null) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        XDevice sdkDevice = device;
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        if (!sdkDevice.isLAN()) {
            return XlinkCode.NO_HANDSHAKE;
        }

        return UdpSendPacket.getInstance().sendPipe(sdkDevice, flag, data, timeOut, listener);
        // return XlinkCode.SUCCEED;
    }

    /**
     * 清除在sdk 列表中的某的设备
     */
    public int removeDevice(XDevice xDevice) {
        if (xDevice == null || xDevice.getMacAddress() == null) {
            return XlinkCode.INVALID_PARAM;
        }
        removeDevice(xDevice.getMacAddress());
        return XlinkCode.SUCCEED;
    }

    /**
     * 清除在sdk 列表中的某的设备
     */
    public int removeDevice(String macAddress) {
        if (macAddress == null) {
            return XlinkCode.INVALID_PARAM;
        }
        XDeviceManage.getInstance().removeDevice(macAddress);
        return XlinkCode.SUCCEED;
    }

    /**
     * 清除在sdk 列表中的某的设备
     */
    public void removeAllDevice() {
        XDeviceManage.getInstance().removeAllDevice();
    }

    /**
     * 废弃，被 {@link #setDeviceAccessKey(XDevice, int, SetDeviceAccessKeyListener)}代替
     * 设置设备授权码。
     *
     * @param device       设备
     * @param oldAuthorize 如果设备是未初始化 旧的授权码
     * @param newAuthorize 新的授权码不能小于4位
     * @param listener     监听器
     * @return 返回的Code 参见常量表
     */
    @Deprecated
    public int setDeviceAuthorizeCode(XDevice device, final String oldAuthorize, final String newAuthorize, final SetDeviceAccessKeyListener listener) {
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        // 不能小于3位
        if (TextUtils.isEmpty(newAuthorize) || newAuthorize.length() < 3
                || listener == null) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }

        if (XlinkUdpService.isConnected() && sdkDevice.isLAN()) {
            return setLocalDeviceAuthorizeCode(sdkDevice, oldAuthorize,
                    newAuthorize, listener);
        } else {

            // 未连接过服务器
            if (!XlinkUdpService.isConnected()
                    && !XlinkTcpService.isConnected()) {
                return XlinkCode.NO_CONNECT_SERVER;
            }
            // 只有公网连接
            if (!XlinkUdpService.isConnected() && XlinkTcpService.isConnected()) {
                if (!sdkDevice.isValidId()) {
                    return XlinkCode.INVALID_DEVICE_ID;
                }
                return TcpSendPacket.getInstance().sendSetPWD(sdkDevice,
                        oldAuthorize, newAuthorize, listener,
                        XlinkProperty.CLOUD_TIMEOUT);
                // return XlinkCode.SUCCEED;

            }
            // 只有内网连接
            if (XlinkUdpService.isConnected() && !XlinkTcpService.isConnected()) {

            }

            int accessKey = -1;
            try {
                accessKey = Integer.parseInt(newAuthorize);
            } catch (Exception e) {

            }
            device.setAccessKey(accessKey);
            device.setAuthkey(accessKey + "");
            device.setSubKey(accessKey);

            return scanByMac(sdkDevice, new BaseListener() {

                @Override
                public void onResponse(Packet packet) {
                    int ret;

                    switch (packet.code) {
                        case XlinkCode.SUCCEED:
                            ret = setLocalDeviceAuthorizeCode(packet.device,
                                    oldAuthorize, newAuthorize, listener);
                            if (ret < 0) {
                                packet.code = XlinkCode.TIMEOUT;
                                listener.onResponse(packet);
                            }
                            break;
                        case XlinkCode.TIMEOUT:
                            if (!XlinkTcpService.isConnected()) {
                                ret = setLocalDeviceAuthorizeCode(packet.device,
                                        oldAuthorize, newAuthorize, listener);
                                if (ret < 0) {
                                    packet.code = XlinkCode.TIMEOUT;
                                    listener.onResponse(packet);
                                }
                            } else {
                                if (!packet.device.isValidId()) {
                                    // 如果没有id则有内网连接尝试内网设置
                                    if (isConnectedLocal()) {
                                        ret = setLocalDeviceAuthorizeCode(
                                                packet.device, oldAuthorize,
                                                newAuthorize, listener);
                                        if (ret < 0) {
                                            packet.code = XlinkCode.TIMEOUT;
                                            listener.onResponse(packet);
                                        }
                                    } else {
                                        packet.code = XlinkCode.SERVER_CODE_UNAVAILABLE_ID;
                                        listener.onResponse(packet);
                                    }
                                } else {
                                    TcpSendPacket.getInstance().sendSetPWD(
                                            packet.device, oldAuthorize,
                                            newAuthorize, listener,
                                            XlinkProperty.CLOUD_TIMEOUT);
                                }
                            }
                            break;
                        default:
                            break;
                    }

                }
            });

        }

    }

    /**
     * 设置设备AccessKey。
     *
     * @param device    设备
     * @param accessKey 设置设备AccessKey 0-999999999
     * @param listener  监听器
     * @return 返回的Code 参见常量表
     */
    public int setDeviceAccessKey(XDevice device, final int accessKey, final SetDeviceAccessKeyListener listener) {
        if (device.getVersion() >= 2) {
            if (!NetworkManage.getInstance().isAvailable()) {
                return XlinkCode.NETWORD_UNAVAILABLE;
            }
            if ((accessKey <= 0) || (accessKey > 999999999)) {
                return XlinkCode.INVALID_PARAM;
            }
            if (!isInit) {
                return XlinkCode.NO_INIT;
            }
            if (XDeviceManage.getInstance().isErrorDeivce(device)) {
                return XlinkCode.ERROR_DEVICE;
            }
            XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
            if (sdkDevice == null) {
                return XlinkCode.NO_DEVICE;
            }

            if (getUseDTLS()) {
                XlinkDTSLUtils.getInstance().clearPeer(device.getAddress().toString().replaceAll("/", ""), device.getPort());
            }
            return setLocalDeviceAccessKey(sdkDevice, accessKey, listener);
        } else {
            return setDeviceAuthorizeCode(device, accessKey + "", accessKey + "", listener);
        }
    }

    /**
     * 设置设备AccessKey。
     *
     * @param device    设备
     * @param accessKey 设置设备AccessKey 0-999999999
     * @param listener  监听器
     * @return 返回的Code 参见常量表
     */
    public int getDeviceSubscribeKey(XDevice device, final int accessKey, final GetSubscribeKeyListener listener) {
        if (device.getVersion() >= 3) {
            if (!NetworkManage.getInstance().isAvailable()) {
                return XlinkCode.NETWORD_UNAVAILABLE;
            }
            if ((accessKey < 0) || (accessKey > 999999999)) {
                return XlinkCode.INVALID_PARAM;
            }
            if (!isInit) {
                return XlinkCode.NO_INIT;
            }
            if (XDeviceManage.getInstance().isErrorDeivce(device)) {
                return XlinkCode.ERROR_DEVICE;
            }
            XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
            if (sdkDevice == null) {
                return XlinkCode.NO_DEVICE;
            }

            return UdpSendPacket.getInstance().sendGetDeviceSubKey(sdkDevice, accessKey, listener);
        } else {
            return XlinkCode.INVALID_PARAM;
        }
    }

    /**
     * 向设备发送 透传数据。
     *
     * @param device   设备
     * @param data     数据
     * @param listener 监听器
     * @return 返回的Code 参见常量表（大于0表示成功，且是msg id）
     */
    public int sendPipeData(XDevice device, byte[] data, SendPipeListener listener) {
        return sendPipeData(device, data, 7, listener);
    }

    /**
     * 向设备发送 透传数据。
     *
     * @param device   设备
     * @param data     数据
     * @param listener 监听器
     * @return 返回的Code 参见常量表（大于0表示成功，且是msg id）
     */
    public int sendPipeData(XDevice device, byte[] data, int timeOut, SendPipeListener listener) {
        if (data == null || listener == null) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }

        /*if (XlinkUdpService.isConnected() && sdkDevice.getDevcieConnectStates() == XlinkCode.DEVICE_STATE_LOCAL_LINK) {
            return sendLocalPipeData(sdkDevice, (byte) 0x00, data, timeOut, listener);
        } else if (XlinkTcpService.isConnected()) {
            if (!sdkDevice.isValidId()) {
                return XlinkCode.INVALID_DEVICE_ID;
            }
            return TcpSendPacket.getInstance().sendPipe(sdkDevice, (byte) 0x00, data, listener, timeOut);
        } else {
            return XlinkCode.NO_CONNECT_SERVER;
        }*/

        if (XlinkUdpService.isConnected() && sdkDevice.isLanControlDev()) {
            return sendLocalPipeData(sdkDevice, (byte) 0x00, data, timeOut, listener);
        } else if (XlinkTcpService.isConnected()) {
            if (!sdkDevice.isValidId()) {
                return XlinkCode.INVALID_DEVICE_ID;
            }
            return TcpSendPacket.getInstance().sendPipe(sdkDevice, (byte) 0x00, data, listener, timeOut);
        } else {
            return XlinkCode.NO_CONNECT_SERVER;
        }


        // return XlinkCode.SUCCEED;
    }

    /**
     * 本地握手设备（使用本地直连设备，必须先握手成功，才能跟设备通讯）
     *
     * @param device   设备
     * @param auth     设备授权码
     * @param listener 监听器
     * @param timeout  超时时间
     * @return 返回的Code 参见常量表
     */
    protected int handshakeWithDevice(XDevice device, String auth, HandshakeWithDeviceListener listener, int timeout) {
        if (TextUtils.isEmpty(auth) || listener == null) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        if (!XlinkUdpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }

        UdpSendPacket.getInstance().sendHandShake(sdkDevice, auth, listener, timeout);
        return XlinkCode.SUCCEED;
    }

    /**
     * 本地握手设备（使用本地直连设备，必须先握手成功，才能跟设备通讯）
     *
     * @param device    设备
     * @param accessKey accessKey 0-999999999
     * @param listener  监听器
     * @param timeout   超时时间
     * @return 返回的Code 参见常量表
     */
    public int handshakeWithDevice(XDevice device, int accessKey, HandshakeWithDeviceListener listener, int timeout) {
        if ((accessKey < 0) || (accessKey > 999999999)) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        if (!XlinkUdpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }

        UdpSendPacket.getInstance().sendHandShake(sdkDevice, accessKey, listener, timeout);
        return XlinkCode.SUCCEED;
    }

    /**
     * 废弃，被 {@link #connectDevice(XDevice, String, ConnectDeviceListener)}代替
     *
     * @param device          设备
     * @param auth            设备授权码
     * @param connectListener 连接设备 监听器
     * @return 返回的Code 参见常量表
     */
    @Deprecated
    protected int connectDeviceD(XDevice device, final String auth,
                                 final ConnectDeviceListener connectListener) {

        if (TextUtils.isEmpty(auth) || connectListener == null) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }

        final XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        sdkDevice.setAuthkey(auth);
        // 订阅监听器，当有公网环境，无设备ID会调用该方法.
        final SubscribeDeviceListener subListener = new SubscribeDeviceListener() {

            @Override
            public void onSubscribeDevice(XDevice device, int code) {
                Packet packet = new Packet(code);

                switch (code) {

                    case XlinkCode.SUCCEED:
                        if (device.getDeviceId() == 0) {
                            packet.code = XlinkCode.CONNECT_DEVICE_SERVER_ERROR;
                            packet.device = device;

                        } else {
                            // 这里注意，必须要有ID，不然会导致递归
                            Log("subscribe device succeed ");
                            connectDevice(device, auth, connectListener);
                        }
                        break;
                    case XlinkCode.SERVER_CODE_INVALID_KEY:
                        // 密码错误
                        packet.code = XlinkCode.CONNECT_DEVICE_INVALID_KEY;
                        packet.device = device;
                        connectListener.onResponse(packet);
                        break;
                    default:
                        Log("subscribe fail code:" + code);
                        packet.code = XlinkCode.CONNECT_DEVICE_OFFLINE;
                        packet.device = device;
                        connectListener.onResponse(packet);
                        break;
                }
            }
        };

        // 这里是公网探测包的监听器，有公网环境，并且有设备ID会调用
        final BaseListener probeListener = new BaseListener() {
            @Override
            public void onResponse(final Packet packet) {

                switch (packet.code) {
                    case XlinkCode.SUCCEED:

                        Log("cloud probe succeed  device state online ");
                        // 公网探测成功 标识为 公网环境
                        packet.code = XlinkCode.DEVICE_STATE_OUTER_LINK;
                        connectListener.onResponse(packet);
                        packet.device.setStates(XlinkCode.DEVICE_STATE_OUTER_LINK);
                        XDeviceManage.getInstance().updataDevice(packet.device);

                        break;
                    case XlinkCode.SERVER_CODE_UNAUTHORIZED:
                        Log("cloud probe device not subscribe "
                                + packet.device.getDeviceId());
                        // 这里无订阅关系，主动去订阅一下，订阅成功再探测
                        int ret = subscribeDevice(packet.device, auth, subListener);
                        if (ret < 0) {
                            packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                            connectListener.onResponse(packet);
                        }
                        break;
                    case XlinkCode.TIMEOUT:
                        Log("cloud probe packet timeout");
                        // 发送探测数据超时
                        packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                        connectListener.onResponse(packet);
                        break;
                    case XlinkCode.SERVER_CODE_INVALID_KEY:
                        // 密码错误
                        packet.code = XlinkCode.CONNECT_DEVICE_INVALID_KEY;
                        connectListener.onResponse(packet);
                        break;
                    case XlinkCode.SERVER_CODE_UNAVAILABLE_ID:
                        // 设备id错误
                        packet.code = XlinkCode.CONNECT_DEVICE_NO_ACTIVATE;
                        connectListener.onResponse(packet);
                        break;
                    default:
                        // 其他探测包错误码，认为设备不在线
                        Log("cloud probe error code:" + packet.code);
                        packet.code = XlinkCode.CONNECT_DEVICE_OFFLINE;
                        connectListener.onResponse(packet);
                        break;
                }

            }
        };
        final HandshakeWithDeviceListener handshakeWithDeviceListener = new HandshakeWithDeviceListener() {
            // 内网handshake监听器。
            @Override
            public void onHandshakeWithDevice(XDevice device, int code) {
                Packet packet = new Packet(XlinkCode.DEVICE_STATE_LOCAL_LINK);
                switch (code) {
                    case XlinkCode.SUCCEED:
                        // 内网握手成功
                        packet.device = device;
                        packet.device.setStates(XlinkCode.DEVICE_STATE_LOCAL_LINK);
                        // 更新设备state
                        XDeviceManage.getInstance().updataDevice(packet.device);
                        connectListener.onResponse(packet);
                        break;
                    case XlinkCode.SERVER_CODE_INVALID_KEY:
                        // 设备密码错误
                        packet.code = XlinkCode.CONNECT_DEVICE_INVALID_KEY;
                        packet.device = device;
                        connectListener.onResponse(packet);
                        break;
                    case XlinkCode.TIMEOUT:
                        // 内网握手超时
                        if (!XlinkTcpService.isConnected()) { // 判断公网环境
                            packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                            packet.device = device;
                            connectListener.onResponse(packet);
                        } else { // 有公网网络，发送探测包
                            if (device.isValidId()) {
                                int ret = sendProbe(device, probeListener);
                                if (ret < 0) {
                                    Log(" subscribeDevice fail ret=="
                                            + ret);
                                    packet.device = device;
                                    packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                                    connectListener.onResponse(packet);
                                }
                                // TODO 如果没有device id ，这里调用订阅吗？

                                // packet.code =
                                // XlinkCode.CONNECT_DEVICE_NO_ACTIVATE;
                                // packet.device = device;
                                // connectListener.onResponse(packet);
                            } else {
                                packet.device = device;
                                packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                                connectListener.onResponse(packet);
                            }
                        }
                        break;
                    default:
                        packet.code = code;
                        packet.device = device;
                        connectListener.onResponse(packet);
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
        // 有内网环境
        if (XlinkUdpService.isConnected()) {

            return scanByMac(sdkDevice, new BaseListener() {

                @Override
                public void onResponse(Packet packet) {
                    // TODO Auto-generated method stub
                    int handret = 1;
                    switch (packet.code) {
                        case XlinkCode.SUCCEED:
                            Log("scan by mac succeed :" + packet.device.getAddress());
                            handret = handshakeWithDevice(packet.device, auth, handshakeWithDeviceListener, 3);
                            break;
                        case XlinkCode.TIMEOUT:
                            handret = handshakeWithDevice(sdkDevice, auth, handshakeWithDeviceListener, 3);
                            break;
                        default:
                            break;
                    }
                    if (handret < 0) {
                        Log("call handshakeWithDevice fail code:" + handret);
                        packet.device = sdkDevice;
                        packet.code = XlinkCode.CONNECT_DEVICE_TIMEOUT;
                        connectListener.onResponse(packet);
                    }
                }
            });

        } else // 有公网环境
            if (XlinkTcpService.isConnected()) {
                if (sdkDevice.getDeviceId() == 0) {
                    // 无设备id 订阅获取设备ID
                    return subscribeDevice(sdkDevice, auth, subListener);
                } else {
                    // 有设备ID 发送探测包。这里不代表订阅成功
                    TcpSendPacket.getInstance().sendProbe(sdkDevice, 0,
                            probeListener, 7);

                }
                return XlinkCode.SUCCEED;
            } else {
                // 无网络环境
                return XlinkCode.NO_CONNECT_SERVER;
            }
    }

    /**
     * 废弃，被 {@link #connectDevice(XDevice, int, ConnectDeviceListener)}代替
     * 连接设备，在内网模式下，必须先调用该方法才能和设备进行通讯<br>
     * 未在内网模式下,可调用此方法判断设备是否在线并自动把当前登录服务器的appid订阅绑定该设备
     *
     * @param device          设备
     * @param auth            设备授权码
     * @param connectListener 连接设备 监听器
     * @return 返回的Code 参见常量表
     */
    @Deprecated
    public int connectDevice(XDevice device, final String auth, final ConnectDeviceListener connectListener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        ConnectDeviceTask connectDeviceTask = new ConnectDeviceTask(device, auth, connectListener);
        connectDeviceTask.setLinkMode(preInnerService);
        return connectDeviceTask.run();
    }

    /**
     * 连接设备，在内网模式下，必须先调用该方法才能和设备进行通讯<br>
     * 未在内网模式下,可调用此方法判断设备是否在线并自动把当前登录服务器的appid订阅绑定该设备
     *
     * @param device          设备
     * @param accessKey       设备授权码
     * @param connectListener 连接设备 监听器
     * @return 返回的Code 参见常量表
     */
    @Deprecated
    public int connectDevice(XDevice device, final int accessKey, final ConnectDeviceListener connectListener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (device.getVersion() >= 2) {
            ConnectDeviceTask2 connectDeviceTask = new ConnectDeviceTask2(device, accessKey, connectListener);
            connectDeviceTask.setLinkMode(preInnerService);
            return connectDeviceTask.run();
        } else {
            ConnectDeviceTask connectDeviceTask = new ConnectDeviceTask(device, accessKey + "", connectListener);
            connectDeviceTask.setLinkMode(preInnerService);
            return connectDeviceTask.run();
        }
    }

    /**
     * 连接设备，在内网模式下，必须先调用该方法才能和设备进行通讯<br>
     * 未在内网模式下,可调用此方法判断设备是否在线并自动把当前登录服务器的appid订阅绑定该设备
     * accessKey 用于内网连接安全验证，如果错误则内网连接不成功，subKey用于订阅认证， 如果错误则不能自动订阅，subKey适用于设备SDK大于V3版本
     * 硬件SDK版本V1，v2 不使用subKey。
     *
     * @param device          设备
     * @param accessKey       设备授权码 用于内网连接安全验证
     * @param subKey          订阅认证码 用于订阅
     * @param connectListener 连接设备 监听器
     * @return 返回的Code 参见常量表
     */
    public int connectDevice(XDevice device, final int accessKey, final int subKey, boolean isHankShakeDtls, final ConnectDeviceListener connectListener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        Log.e("NDK", "-------------connectDevice---------------------");
        if (getUseDTLS() && isHankShakeDtls) {
            XlinkDTSLUtils.getInstance().clearPeer(device.getAddress().toString().replaceAll("/", ""), device.getPort());
        }

        if (device.getVersion() >= 3) {
            ConnectDeviceTask2 connectDeviceTask = new ConnectDeviceTask2(device, accessKey, subKey, connectListener);
            connectDeviceTask.setLinkMode(preInnerService);
            return connectDeviceTask.run();
        } else if (device.getVersion() >= 2) {
            ConnectDeviceTask2 connectDeviceTask = new ConnectDeviceTask2(device, accessKey, connectListener);
            connectDeviceTask.setLinkMode(preInnerService);
            return connectDeviceTask.run();
        } else {
            ConnectDeviceTask connectDeviceTask = new ConnectDeviceTask(device, accessKey + "", connectListener);
            connectDeviceTask.setLinkMode(preInnerService);
            return connectDeviceTask.run();
        }
    }

    public int connectDevice(XDevice device, final ConnectDeviceListener connectListener) {
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }

        if (device.getVersion() >= 2) {
            ConnectDeviceTask2 connectDeviceTask = new ConnectDeviceTask2(device, device.getAccessKey(), device.getSubKey(), connectListener);
            connectDeviceTask.setLinkMode(preInnerService);
            return connectDeviceTask.run();
        } else {
            ConnectDeviceTask connectDeviceTask = new ConnectDeviceTask(device, device.getAccessKey() + "", connectListener);
            connectDeviceTask.setLinkMode(preInnerService);
            return connectDeviceTask.run();
        }
    }

    /**
     * 发送探测包，探测设备属性，数据节点，名称等。 如果探测成功，
     * {@link XlinkNetListener #onDataPointUpdate(XDevice, int, Object, int, int)}
     * 返回设备数据节点。
     *
     * @param device 需要探测的设备
     * @return
     */
    public int sendProbe(XDevice device) {
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!XlinkTcpService.isConnected() && !XlinkUdpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        // 如果有握手成功,内网发送数据
        if (sdkDevice.isLAN() && XlinkUdpService.isConnected()) {
            PacketEncoder.getInstance().sendLocalProbe(sdkDevice, null);
            return XlinkCode.SUCCEED;
        }

        if (!sdkDevice.isValidId()) {
            return XlinkCode.INVALID_DEVICE_ID;
        }
        if (XlinkTcpService.isConnected()) {
            // 有设备ID 发送探测包。这里不代表订阅成功
            TcpSendPacket.getInstance().sendProbe(device, 0, null, 7);
            return XlinkCode.SUCCEED;
        }

        return XlinkCode.NO_CONNECT_SERVER;
    }

    /**
     * 发送探测包，探测设备是否在线, 返回10(XlinkCode.SERVER_DEVICE_OFFLIEN)或者超时表示设备离线
     */
//    public int probeDevice(XDevice device, BaseListener listener) {
//        return sendProbe(device, listener);
//    }

    /**
     * 发送探测包，探测设备属性，数据节点，名称等。 如果探测成功，
     * {@link XlinkNetListener #onDataPointUpdate(XDevice, int, Object, int, int)}
     * 返回设备数据节点。
     *
     * @param device 需要探测的设备
     * @return
     */
    protected int sendProbe(XDevice device, BaseListener listener) {
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!XlinkTcpService.isConnected() && !XlinkUdpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(
                device.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        // 如果有握手成功,内网发送数据
        if (sdkDevice.isLAN() && XlinkUdpService.isConnected()) {
            PacketEncoder.getInstance().sendLocalProbe(sdkDevice, listener);
            return XlinkCode.SUCCEED;
        }

        if (!sdkDevice.isValidId()) {
            return XlinkCode.INVALID_DEVICE_ID;
        }
        if (XlinkTcpService.isConnected()) {
            // 有设备ID 发送探测包。这里不代表订阅成功
            TcpSendPacket.getInstance().sendProbe(device, 0, listener, 7);
            return XlinkCode.SUCCEED;
        }

        return XlinkCode.NO_CONNECT_SERVER;
    }

    /**
     * 初始化设备，必须先向sdk 初始化设备，才能对设备进行操作
     *
     * @param device
     * @return 返回的Code 参见常量表
     */
    public int initDevice(XDevice device) {
        if (XDeviceManage.getInstance().isErrorDeivce(device)) {
            return XlinkCode.ERROR_DEVICE;
        }
        device.setStates(XlinkCode.DEVICE_STATE_OFFLIEN);
        device.setSessionId(-1);
        XDeviceManage.getInstance().addDevice(device);
        return XlinkCode.SUCCEED;
    }

    protected static boolean isInit = false;

    /**
     * 设置设备的数据端点
     *
     * @param xdevice    设备
     * @param dataPoints DataPoint
     * @param listener   监听器
     * @return {@link XlinkCode #INVALID_POINT} 非法的数据端点值
     */
    public int setDataPoint(XDevice xdevice, List<DataPoint> dataPoints, SetDataPointListener listener) {

        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!XlinkTcpService.isConnected() && !XlinkUdpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(xdevice.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        if (dataPoints == null) {
            return XlinkCode.INVALID_POINT;
        }
        // 如果有握手成功,内网发送数据
        if (sdkDevice.isLAN() && XlinkUdpService.isConnected()) {
            return UdpSendPacket.getInstance().sendSetDataPoint(sdkDevice, dataPoints, listener);
            // return XlinkCode.SUCCEED;
        }

        if (!sdkDevice.isValidId()) {
            return XlinkCode.INVALID_DEVICE_ID;
        }
        if (XlinkTcpService.isConnected()) {
            return TcpSendPacket.getInstance().sendSetDataPoint(sdkDevice, dataPoints, listener);
            // return XlinkCode.SUCCEED;
        }
        return XlinkCode.NO_CONNECT_SERVER;
    }

    /**
     * 添加 ge 全局监听器
     *
     * @param listener
     */
    public void addXlinkListener(XlinkNetListener listener) {
        XlinkNetDispatcher.addListener(listener.getClass().getName(), listener);

    }

    /**
     * 移除 xlink全局监听器
     *
     * @param listener
     */
    public void removeListener(XlinkNetListener listener) {
        XlinkNetDispatcher.removeListener(listener.getClass().getName());
    }

    /**
     * 启动内网服务
     */
    private void startInnerService() {
        /**主动开启内网服务*/
        XlinkUdpService.isStopServer = false;

        JobScheduler mJobScheduler = (JobScheduler) XTUtils.mContext.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        mJobScheduler.cancel(getUdpJobID());

        JobInfo.Builder builder = new JobInfo.Builder(getUdpJobID(),
                new ComponentName(XTUtils.mContext,
                        XlinkUdpService.class));
        builder.setMinimumLatency(0);
        builder.setPersisted(false);
        mJobScheduler.schedule(builder.build());
    }

    boolean isStopInner = false;

    /**
     * 关闭内网服务
     */
    private void stopInnerService() {
        if (isStopInner) {
            return;
        }
        isStopInner = true;
        //主动停止服务标识
        XlinkUdpService.isStopServer = true;
        XTUtils.postToWorkerThread(new Runnable() {

            @Override
            public void run() {
                for (XDevice device : XDeviceManage.getInstance().getDevices()) {
                    logout(device);
                }
            }
        });
    }

    private void logout(XDevice device) {
        EncodeBuffer buffer = PacketEncoder.getInstance().byebyeBuffer(device);
        if (buffer != null) {
            SendTask task = new SendTask(buffer);
            if (XlinkAgent.getInstance().getUseDTLS() && !task.getEncodeBuff().isProduct_scan
                    && !task.getEncodeBuff().isMac_scan) {
                XlinkDTSLUtils.getInstance().mainThreadSendPacket(task);
            } else {
                PacketWriter.getInstance().sendUdpData(task);
            }
        }
    }

    /* TODO-------------------------------公网模块-------------------------- */

    /**
     * 启动公网服务。
     *
     * @param id   在公网注册的id（不是uid）
     * @param keys 在公网注册后得到的Keys(不是password)
     */
    @SuppressLint("MissingPermission")
    @TargetApi(Build.VERSION_CODES.LOLLIPOP)
    private void startOuterNetService(int id, String keys) {
        Log("start out net service.");
        SharedPreferencesUtil.keepShared(SdkConstants.APP_ID, id);
        SharedPreferencesUtil.keepShared(SdkConstants.APP_KEY, keys);
        /**主动开启外网服务*/

        if (XlinkTcpService.getInstance() == null) {
            //为空时启动tcp service
            XlinkTcpService.isStopServer = false;

            JobScheduler mJobScheduler = (JobScheduler) XTUtils.mContext.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            mJobScheduler.cancel(getTcpJobID());

            JobInfo.Builder builder = new JobInfo.Builder(getTcpJobID(),
                    new ComponentName(XTUtils.mContext,
                            XlinkTcpService.class));
            builder.setMinimumLatency(0);
            builder.setPersisted(false);
            mJobScheduler.schedule(builder.build());
        } else {
            //service 已存在 直接发起连接
            XlinkTcpService.getInstance().startConnect();
        }
    }

    /**
     * 停止公网服务
     *
     * @param code 断开原因 0-255;（预留）
     */
    private void stopOuterNetService(int code) {
        if (XlinkTcpService.isConnected()) {
            TcpSendPacket.getInstance().sendDisconnect(code);
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        //主动停止服务标识
        XlinkTcpService.isStopServer = true;

        if (XlinkTcpService.getInstance() != null) {
            XlinkTcpService.getInstance().shutdown(false, 0, false);
            XlinkTcpService.getInstance().stopJobService();
            JobScheduler mJobScheduler = (JobScheduler) XTUtils.mContext.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            mJobScheduler.cancel(getTcpJobID());
        }
        Intent service = new Intent(XTUtils.mContext, XlinkTcpService.class);
        XTUtils.mContext.stopService(service);
        Log("stop cloud Service");
    }


    /**
     * 判断本地网络是否连接
     *
     * @return true 表示已经开启，false表示未开启
     */
    public boolean isConnectedLocal() {
        return XlinkUdpService.isConnected();
    }

    /**
     * 判断 是否连接xlink服务器
     *
     * @return true 表示已经开启，false表示未开启
     */
    public boolean isConnectedOuterNet() {
        return XlinkTcpService.isConnected();
    }

    private static void Log(String text) {
        MyLog.e("XlinkAgent", text);
    }

    /**
     * 设置Log是否显示 (默认为显示)
     *
     * @param debug
     */
    public static void debug(boolean debug) {
        MyLog.MYLOG_SWITCH = debug;
    }

    public int sendPipe(int id, byte[] data, SendPipeListener listener) {
        if (data == null || listener == null) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (XlinkTcpService.isConnected()) {
            return TcpSendPacket.getInstance().sendPipe(id, (byte) 0, data, listener, XlinkProperty.CLOUD_TIMEOUT);

        }
        return XlinkCode.NO_CONNECT_SERVER;
    }

    /**
     * sync pipe 回包
     * 调用前先调用setUseDefaultSyncResponse(false);
     *
     * @param deviceId
     * @param messageId
     * @param code
     * @return
     */
    public int sendPipeResponse(int deviceId, short messageId, byte code) {
        if (useDefaultSyncResponse) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }

//        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(deviceId);
//        if (sdkDevice == null) {
//            return XlinkCode.NO_DEVICE;
//        }
        if (XlinkTcpService.isConnected() && !XlinkAgent.getUseDefaultSyncResponse()) {
            return TcpSendPacket.getInstance().syncPipeResponse(deviceId, messageId, (byte) code, XlinkProperty.CLOUD_TIMEOUT);
        }
        return XlinkCode.NO_CONNECT_SERVER;
    }


    /**
     * 设备重命名
     *
     * @param xdevice
     * @param deviceName
     * @param baseListener
     * @return
     */
    public int renameDevice(XDevice xdevice, String deviceName, RenameDeviceListener baseListener) {


        if (xdevice == null || TextUtils.isEmpty(deviceName)) {
            return XlinkCode.INVALID_PARAM;
        }
        byte[] bytes = XTUtils.string2buf(deviceName);

        if (bytes.length > 16) {
            return XlinkCode.INVALID_PARAM;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            return XlinkCode.NETWORD_UNAVAILABLE;
        }
        if (!isInit) {
            return XlinkCode.NO_INIT;
        }
        if (!XlinkTcpService.isConnected() && !XlinkUdpService.isConnected()) {
            return XlinkCode.NO_CONNECT_SERVER;
        }
        XDevice sdkDevice = XDeviceManage.getInstance().getDevice(xdevice.getMacAddress());
        if (sdkDevice == null) {
            return XlinkCode.NO_DEVICE;
        }
        // 如果有握手成功,内网发送数据
        if (sdkDevice.isLAN() && XlinkUdpService.isConnected()) {
            return UdpSendPacket.getInstance().sendSetDeviceName(xdevice, bytes, baseListener);
        }

        if (!sdkDevice.isValidId()) {
            return XlinkCode.INVALID_DEVICE_ID;
        }
        if (XlinkTcpService.isConnected()) {
            return TcpSendPacket.getInstance().sendSetDeviceName(xdevice, bytes, baseListener);
        }
        return XlinkCode.NO_CONNECT_SERVER;

    }

    /**
     * 设置服务器地址
     *
     * @param address 服务器地址
     * @param port    服务器端口
     */
    public static void setCMServer(String address, int port) {
        XlinkProperty.ADDRESS = address;
        XlinkProperty.TCP_PORT = port;
    }

    /**
     * 设置TCP连接方式
     * TCP_TYPE_SSL = 4;TCP_TYPE_SSL = 4;
     * TCP_TYPE_HTTP = 3;设置tcp连接类型为 http端口连接
     * TCP_TYPE_NORMAL = 2;设置tcp连接类型为 默认连接
     * TCP_TYPE_AUTO = 1;设置tcp连接类型为 auto
     *
     * @param type
     */
    public static void setTcpType(int type) {
        XlinkProperty.TCP_TYPE = type;
    }

    public void setSSL(String KeystorepathTrust, String password) {
        XlinkTcpService.setKeystorepathTrust(KeystorepathTrust);
        XlinkTcpService.setKEYSTOREPASSWORD(password);
    }

    /**
     * 是否开启dtls加密
     */
    public void setUseDTLS(boolean isUse) {
        isUseDTLS = isUse;
    }

    /**
     * 初始化dtls   初始化后C层将维护一个socket
     */
    public static void initDTLS() {
        XlinkDTSLUtils.getInstance().initDTSL(null, null, null);
    }

    /**
     * 设置TCP连接超时时间
     *
     * @param timeout
     */
    public void setTcpConnectTimeOut(int timeout) {
        XlinkProperty.TCP_CONNECT_TIMEOUT = timeout;
    }


    public void setLogListener(LogListener logListener) {
        MyLog.setListener(logListener);
    }

    public static int getTcpJobID() {
        Log.i("XlinkAgent", tcpJobID + "");
        return tcpJobID;
    }

    public static void setTcpJobID(int tcpJobID) {
        XlinkAgent.tcpJobID = tcpJobID;
    }

    public static int getUdpJobID() {
        Log.i("XlinkAgent", udpJobID + "");
        return udpJobID;
    }

    public static void setUdpJobID(int udpJobID) {
        XlinkAgent.udpJobID = udpJobID;
    }
}
