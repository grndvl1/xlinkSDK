package io.xlink.wifi.sdk.event;

import android.os.Handler;
import android.os.Message;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.bean.DataPoint;
import io.xlink.wifi.sdk.bean.EventNotify;
import io.xlink.wifi.sdk.bean.HandlerMessage;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.listener.ScanDeviceListener;
import io.xlink.wifi.sdk.listener.XlinkNetListener;
import io.xlink.wifi.sdk.util.MyLog;

/**
 */
public class XlinkNetDispatcher {

    private static final String LOG_TAG = "XlinkNetDispatcher";

    /**
     *
     */
    private static HashMap<String, XlinkNetListener> listeners = new HashMap<String, XlinkNetListener>();

    private XlinkNetDispatcher() {
        // Not instantiable.

    }

    /**
     * 使用handler，回到主线程回调监听器
     */
    private static final Handler handler = new Handler() {
        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            HandlerMessage hm = null;
            XlinkNetListener[] dispatchs;
            if (msg.obj instanceof HandlerMessage) {
                hm = (HandlerMessage) msg.obj;
            }
            switch (msg.what) {
                case XlinkNetDispatcher.SCAN_HANDLER:
                    if (scanlistener != null && msg.obj != null
                            && msg.obj instanceof XDevice) {
                        scanlistener.onGotDeviceByScan((XDevice) msg.obj);
                    }
                    break;
                case SYNC_HANDLER:
//                    for (XlinkNetListener listener : getArraylist()) {
//                        listener.onDataPointUpdate(hm.device, hm.key, hm.value,
//                                hm.channel, hm.type);
//                    }
                    //V2
                    dispatchs=getArraylist().toArray(new XlinkNetListener[getArraylist().size()]);
                    for (XlinkNetListener listener : dispatchs) {
                        listener.onDataPointUpdate(hm.device, (List<DataPoint>) hm.value, hm.channel);
                    }
                    break;
                case PIPE_HANDLER:
                    dispatchs=getArraylist().toArray(new XlinkNetListener[getArraylist().size()]);
                    for (XlinkNetListener listener : dispatchs) {
                        if (hm.isSyncPipe) {
                            listener.onRecvPipeSyncData(hm.messageId,hm.device, hm.data);
                        } else {
                            listener.onRecvPipeData(hm.messageId,hm.device,hm.data);
                        }
                    }

                    break;
                case DEVICE_STATE_HANDLER:
                    XDevice device = (XDevice) msg.obj;
                    dispatchs=getArraylist().toArray(new XlinkNetListener[getArraylist().size()]);
                    for (XlinkNetListener listener : dispatchs) {
                        listener.onDeviceStateChanged(device, msg.arg1);
                    }
                    break;
                case NET_EVENT_EVENT_NOTIFY:
                    EventNotify eventNotify = (EventNotify) msg.obj;
                    dispatchs=getArraylist().toArray(new XlinkNetListener[getArraylist().size()]);
                    for (XlinkNetListener listener : dispatchs) {
                        listener.onEventNotify(eventNotify);
                    }
                    break;
                case NET_EVENT_HANDLER:
                    if (listeners.size() == 0) {
                        MyLog.e(LOG_TAG, "XlinkNetListener not found");
                        return;
                    }
                    int type = msg.arg1;
                    int code = msg.arg2;
                    // TODO Auto-generated method stub
                    dispatchs=getArraylist().toArray(new XlinkNetListener[getArraylist().size()]);
                    for (XlinkNetListener listener : dispatchs) {
                        // try {
                        switch (type) {
                            // 1 绑定内网UDP成功
                            case SdkConstants.UDP_BIND_SUCCEED:
                                listener.onStart(code);
                                break;
                            // 2 内网UDP绑定失败
                            case SdkConstants.UDP_BIND_FAIL:
                                // listener.onBindInnerNetFail(code);
                                break;

                            // 4 内网UDP断开
                            case SdkConstants.UDP_DISCONNECT:
                                listener.onLocalDisconnect(code);
                                break;
                            // 5 连接外网成功
                            case SdkConstants.TCP_CONNECT_SUCCEED:
                                listener.onLogin(XlinkCode.SUCCEED);
                                break;
                            // 6 外部网络断开
                            case SdkConstants.TCP_DISCONNECT:
                                listener.onDisconnect(code);
                                break;
                            // 7 连接外部网络失败
                            case SdkConstants.TCP_CONNECT_FAIL:
                                listener.onLogin(code);
                                break;
                        }
                    }
                    break;
                default:
                    break;
            }

        }
    };

    public static void clear() {
        listeners.clear();
        array_listener.clear();
    }

    /**
     * Registers a listener to receive events.
     *
     * @param listener the listener.
     */
    public static void addListener(String classname, XlinkNetListener listener) {
        if (listeners.get(classname) != null) {
            array_listener.remove(listeners.get(classname));
            listeners.put(classname, listener);
            array_listener.add(listener);
        } else {
            listeners.put(classname, listener);
            array_listener.add(listener);
        }
    }

    private static ScanDeviceListener scanlistener;

    public static void setScanListener(ScanDeviceListener listener) {
        scanlistener = listener;
    }

    public static final int SCAN_HANDLER = 1;
    public static final int SYNC_HANDLER = 2;
    public static final int PIPE_HANDLER = 3;
    public static final int DEVICE_STATE_HANDLER = 4;
    public static final int NET_EVENT_HANDLER = 5;
    public static final int NET_EVENT_EVENT_NOTIFY = 6;

    /**
     * @param device
     */
    public static void dispatchScan(XDevice device) {

        if (scanlistener != null) {
            Message msg = new Message();
            msg.what = SCAN_HANDLER;
            msg.obj = device;
            handler.sendMessage(msg);
            // XTUtils.postToMainThread(new Runnable() {
            //
            // @Override
            // public void run() {
            // scanlistener.onGotDeviceByScan(device);
            // }
            // });
        }
    }

    /**
     * Unregisters a listener to receive events.
     *
     * @param classname the listener.
     */
    public static void removeListener(String classname) {
        if (listeners.get(classname) == null) {
            return;
        }
        array_listener.remove(listeners.get(classname));
        listeners.remove(classname);
    }

    private static ArrayList<XlinkNetListener> array_listener = new ArrayList<XlinkNetListener>();

    /**
     * 线程保护方式 获取监听列表
     *
     * @return
     */
    private synchronized static ArrayList<XlinkNetListener> getArraylist() {
        synchronized (array_listener) {
            return array_listener;
        }
    }

    @Deprecated
    public static void dispathSync(XDevice device, int key, Object value, int channel, int type) {
        Message msg = new Message();
        msg.what = SYNC_HANDLER;
        HandlerMessage hm = new HandlerMessage();
        hm.device = device;
        hm.key = key;
        hm.value = value;
        hm.channel = channel;
        hm.type = type;
        msg.obj = hm;
        handler.sendMessage(msg);
    }

    public static void dispathSync(XDevice device, List<DataPoint> dataPoints,int channel) {
        Message msg = new Message();
        msg.what = SYNC_HANDLER;
        HandlerMessage hm = new HandlerMessage();
        hm.device = device;
        hm.value = dataPoints;
        hm.channel = channel;
        msg.obj = hm;
        handler.sendMessage(msg);
    }

    public static void dispatchPipe(boolean isSyncPipe,short messageId, XDevice device, byte flag, byte[] data) {
        Message msg = new Message();
        msg.what = PIPE_HANDLER;
        HandlerMessage hm = new HandlerMessage();
        hm.isSyncPipe = isSyncPipe;
        hm.device = device;
        hm.data = data;
        hm.flag = flag;
        hm.messageId=messageId;
        msg.obj = hm;
        handler.sendMessage(msg);
        // XTUtils.postToMainThread(new Runnable() {
        //
        // @Override
        // public void run() {
        // for (XlinkNetListener listener : getArraylist()) {
        // if (isPipe1) {
        // listener.onRecvPipeData(device, data);
        // } else {
        // listener.onRecvPipeSyncData(device, data);
        // }
        // }
        // }
        // });
    }

    public static void dispatchDeviceState(int state, XDevice device) {
        MyLog.e(LOG_TAG, "device :" + device.getMacAddress() + " status:" + state);
        Message msg = new Message();
        msg.what = DEVICE_STATE_HANDLER;
        msg.arg1 = state;
        msg.obj = device;
        handler.sendMessage(msg);
        // XTUtils.postToMainThread(new Runnable() {
        //
        // @Override
        // public void run() {}
        // });
    }

    public static void dispathEventNotify(EventNotify eventNotify) {
        MyLog.e(LOG_TAG, "eventNotify :" + eventNotify.toString());
        Message msg = new Message();
        msg.what = NET_EVENT_EVENT_NOTIFY;
        msg.obj = eventNotify;
        handler.sendMessage(msg);
    }

    /**
     * 回调 监听端口，开启UDP 事件.
     *
     * @param type
     * @param code
     */
    public static void dispatchNetEvent(int type, int code) {
        Message msg = new Message();
        msg.what = NET_EVENT_HANDLER;
        msg.arg1 = type;
        msg.arg2 = code;
        handler.sendMessage(msg);
        //
        // XTUtils.postToMainThread(new Runnable() {
        //
        // @Override
        // public void run() {
        // if (listeners.size() == 0) {
        // MyLog.e("dispather", "XlinkNetListener not found");
        // }
        // // TODO Auto-generated method stub
        // for (XlinkNetListener listener : getArraylist()) {
        // // try {
        // switch (type) {
        // // 1 绑定内网UDP成功
        // case SdkConstants.UDP_BIND_SUCCEED:
        //
        // listener.onStart(code);
        // break;
        // // 2 内网UDP绑定失败
        // case SdkConstants.UDP_BIND_FAIL:
        // // listener.onBindInnerNetFail(code);
        // break;
        //
        // // 4 内网UDP断开
        // case SdkConstants.UDP_DISCONNECT:
        // listener.onLocalDisconnect(code);
        // break;
        // // 5 连接外网成功
        // case SdkConstants.TCP_CONNECT_SUCCEED:
        // listener.onLogin(XlinkCode.SUCCEED);
        // break;
        // // 6 外部网络断开
        // case SdkConstants.TCP_DISCONNECT:
        // listener.onDisconnect(code);
        // break;
        // // 7 连接外部网络失败
        // case SdkConstants.TCP_CONNECT_FAIL:
        // listener.onLogin(code);
        // break;
        //
        // }
        //
        // }
        // }
        // });

    }
}
