package io.xlink.wifi.sdk;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.InetAddress;

import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.event.HandshakeWithDeviceListener;
import io.xlink.wifi.sdk.event.XlinkNetDispatcher;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.listener.ConnectDeviceListener;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 设备代理 因为设备许多属性不想让SDK外部改动(protected 权限);<br>
 * 所以使用设备代理SDK内部改动,该类需要混淆；
 *
 * @author Liuxy
 * @2015年1月23日下午2:12:43 </br>
 * @explain
 */
public class DeviceAgent {

    public static DeviceAgent instance;

    public static DeviceAgent getInstance() {
        if (instance == null) {
            instance = new DeviceAgent();
        }
        return instance;
    }

    public void reconnectDevice(XDevice xDevice) {
        MyLog.e("ConnectDeviceTask2", "reconnectDevice xDevice:" + xDevice);
        XlinkNetDispatcher.dispatchDeviceState(
                XlinkCode.DEVICE_CHANGED_CONNECTING, xDevice);

        if (xDevice.isRetryConnect()) {
            MyLog.e("ConnectDeviceTask2", "reconnectDevice now....  return");
            return;
        }

        xDevice.setRetryConnect(true);
        XlinkAgent.getInstance().connectDevice(xDevice, xDevice.getAccessKey(), xDevice.getSubKey(), true,
                new ConnectDeviceListener() {
                    @Override
                    public void onConnectDevice(XDevice xDevice, int result) {
                        MyLog.e("ConnectDeviceTask2", "auth reconnectDevice:" + xDevice
                                + " code:" + result);
                        xDevice.setRetryConnect(false);
                        if (result == XlinkCode.DEVICE_STATE_LOCAL_LINK
                                || result == XlinkCode.DEVICE_STATE_OUTER_LINK) {
                            XlinkNetDispatcher.dispatchDeviceState(
                                    XlinkCode.DEVICE_CHANGED_CONNECT_SUCCEED,
                                    xDevice);
                        } else {
                            xDevice.setSessionId(0);
                            XlinkNetDispatcher.dispatchDeviceState(
                                    XlinkCode.DEVICE_CHANGED_OFFLINE, xDevice);
                        }
                    }
                });
        /*XlinkAgent.getInstance().connectDevice(xDevice, xDevice.getAccessKey(),
                new ConnectDeviceListener() {
                    @Override
                    public void onConnectDevice(XDevice xDevice, int result) {
                        MyLog.e("Reconnect", "auth reconnectDevice:" + xDevice
                                + " code:" + result);
                        if (result == XlinkCode.DEVICE_STATE_LOCAL_LINK
                                || result == XlinkCode.DEVICE_STATE_OUTER_LINK) {
                            XlinkNetDispatcher.dispatchDeviceState(
                                    XlinkCode.DEVICE_CHANGED_CONNECT_SUCCEED,
                                    xDevice);
                        } else {
                            xDevice.setSessionId(0);
                            XlinkNetDispatcher.dispatchDeviceState(
                                    XlinkCode.DEVICE_CHANGED_OFFLINE, xDevice);
                        }
                    }
                });*/
    }

    public void refreshActiveTime(XDevice device) {
        device.refreshActive();
    }

    public void setMac(XDevice device, String mac) {
        device.setMac(mac);
    }

    public XDevice setInit(boolean init, XDevice device) {
        if (device != null) {
            device.setInit(init);
        }
        return device;
    }
//    public XDevice setSubKey(int subKey, XDevice device) {
//        device.setSubKey(subKey);
//        return device;
//    }

    public XDevice setSsid(XDevice device, int sid) {
        device.setSessionId(sid);
        return device;
    }

    public XDevice setProperty(XDevice device, InetAddress address, byte[] mac,
                               String productId, int port) {
        if (address != null) {
            device.setAddress(address);
        }
        if (mac != null) {
            device.setMac(mac);
        }
        if (productId != null) {
            device.setProductId(productId);
        }
        if (port > 0) {
            device.setPort(port);
        }
        // if (points != null) {
        // device.setPoints(points);
        // }
        return device;
    }

    public XDevice setProperty(XDevice device, InetAddress address, String mac,
                               String productId, int port) {
        if (address != null) {
            device.setAddress(address);
        }
        if (mac != null) {
            device.setMac(mac);
        }
        if (productId != null) {
            device.setProductId(productId);
        }
        if (port > 0) {
            device.setPort(port);
        }
        // if (points != null) {
        // device.setPoints(points);
        // }
        return device;
    }

    // public XDevice setUnSubList(XDevice device, int id) {
    // device.setUnSubList(id);
    // return device;
    // }
    //
    // public XDevice setSubscriptionList(XDevice device, int id) {
    // device.setSubscriptionList(id);
    // return device;
    // }

    public XDevice getNewDevice(String mac) {
        return new XDevice(mac);
    }

    // public XDevice updataPoint(XDevice device, DataPoint point) {
    // device.updataPoint(point);
    // return device;
    // }
    //
    // public XDevice updataPoint(XDevice device, int index, Object value) {
    // device.updataPoint(index, value);
    // return device;
    // }

    public XDevice setDeviceId(XDevice device, int deviceId) {
        device.setDeviceId(deviceId);
        return device;
    }

//    public XDevice setDeviceAccessKey(XDevice device, int accessKey) {
//        device.setAccessKey(accessKey);
//        return device;
//    }

    public XDevice setProductType(XDevice device, int productType) {
        device.setProductType(productType);
        return device;
    }

    public XDevice setDeviceStatus(int status, XDevice device) {
        device.setStates(status);
        return device;
    }

    // /**
    // * 设置所有的设备 内网掉线。
    // */
    // public void setAllDeviceInnerDisconnected() {
    // for (XDevice device : DeviceManage.getInstance().getDevices()) {
    // device.setSessionId(0);
    // }
    // }

    private final String PRODUCTID = "pid";
    private final String MAC = "mac";
    private final String DEVICE_NAME = "dname";
    private final String ADDRESS = "ip";
    private final String DEVICE_ID = "did";
    private final String PORT = "port";
    private final String VERSION = "version";
    // private final String KEYS = "ks";
    private final String MCU_HARD_VERSION = "mhv";
    private final String MCU_Soft_VERSION = "msv";
    private final String ACCESSKEY = "accesskey";
    private final String SUBKEY = "subkey";
    // private final String SUB_LIST = "sl";
    // private final String UNSUB_LIST = "usl";
    private final String ISINIT = "init";

    // ssid = jo.isNull("ssid") ? -1 : jo.getInt("ssid");

    /**
     * json 数据转化成 device
     *
     * @param json
     * @return
     */
    public XDevice jsonToDevice(JSONObject json) {
        try {
            XDevice device = new XDevice(json.getString(MAC));
            String productId = json.getString(PRODUCTID);
            device.setProductId(productId);
            if (!json.isNull(DEVICE_NAME)) {
                device.setDeviceName(json.getString(DEVICE_NAME));
            } else {
                device.setDeviceName("");
            }
            if (json.isNull(ADDRESS)) {
                device.setAddress(XTUtils.newBroadcastInetAddress());
            } else {
                device.setAddress(XTUtils.Ip2InetAddress(json
                        .getString(ADDRESS)));
            }
            device.setDeviceId(json.getInt(DEVICE_ID));
            if (json.isNull(PORT)) {
                device.setPort(XlinkProperty.DEVICE_PORT);
            } else {
                device.setPort(json.getInt(PORT));
            }
            device.setVersion((byte) json.getInt(VERSION));
            if (json.isNull(ISINIT)) {
                device.setInit(true);
            } else {
                device.setInit(json.getBoolean(ISINIT));
            }
            if (json.isNull(ACCESSKEY)) {
                device.setAccessKey(-1);
            } else {
                device.setAccessKey(json.getInt(ACCESSKEY));
            }
            if (json.isNull(SUBKEY)) {
                device.setSubKey(-1);
            } else {
                device.setSubKey(json.getInt(SUBKEY));
            }
            device.setMcuHardVersion((byte) json.getInt(MCU_HARD_VERSION));
            device.setMcuSoftVersion((byte) json.getInt(MCU_Soft_VERSION));
            return device;
        } catch (JSONException e) {
            try {
                int protocol = json.getInt(PROTOCOL);
                if (protocol == 1) {
                    JSONObject deviceObj = new JSONObject(json.getString(NEW_device));
                    XDevice xDevice = new XDevice(deviceObj.getString(NEW_macAddress));
                    xDevice.setVersion((byte) deviceObj.getInt(NEW_version));
                    xDevice.setDeviceId(deviceObj.getInt(NEW_deviceID));
                    xDevice.setProductId(deviceObj.getString(NEW_productID));
                    xDevice.setMcuHardVersion((byte) deviceObj.getInt(NEW_mcuHardVersion));
                    if (deviceObj.isNull(NEW_deviceName)) {
                        xDevice.setDeviceName("");
                    } else {
                        xDevice.setDeviceName(deviceObj.getString(NEW_deviceName));
                    }
                    if (deviceObj.isNull(NEW_deviceIP)) {
                        xDevice.setAddress(XTUtils.newBroadcastInetAddress());
                    } else {
                        String deviceIp = deviceObj.getString(NEW_deviceIP);
                        xDevice.setAddress(XTUtils.Ip2InetAddress(deviceIp));
                    }
                    if (deviceObj.isNull(NEW_devicePort)) {
                        xDevice.setPort(XlinkProperty.DEVICE_PORT);
                    } else {
                        xDevice.setPort(deviceObj.getInt(NEW_devicePort));
                    }
                    if (deviceObj.isNull(ACCESSKEY)) {
                        xDevice.setAccessKey(-1);
                    } else {
                        xDevice.setAccessKey(deviceObj.getInt(ACCESSKEY));
                    }
                    if (deviceObj.isNull(SUBKEY)) {
                        xDevice.setSubKey(-1);
                    } else {
                        xDevice.setSubKey(deviceObj.getInt(SUBKEY));
                    }
                    try {
                        if (deviceObj.isNull("init")) {
                            xDevice.setInit(deviceObj.getBoolean(NEW_init));
                        } else {
                            xDevice.setInit(deviceObj.getBoolean("init"));
                        }
                    } catch (Exception e2) {
                        xDevice.setInit(true);
                    }

                    if (deviceObj.isNull(NEW_mucSoftVersion)) {
                        xDevice.setMcuSoftVersion((byte) deviceObj.getInt(NEW_mcuSoftVersion));
                    } else {
                        xDevice.setMcuSoftVersion((byte) deviceObj.getInt(NEW_mucSoftVersion));
                    }

                    return xDevice;
                }
            } catch (JSONException e1) {
                e1.printStackTrace();
            }

            return null;
        }

    }

    private final String PROTOCOL = "protocol";
    private final String NEW_device = "device";
    private final String NEW_macAddress = "macAddress";
    private final String NEW_version = "version";
    private final String NEW_deviceID = "deviceID";
    private final String NEW_deviceName = "deviceName";
    private final String NEW_deviceIP = "deviceIP";
    private final String NEW_devicePort = "devicePort";
    private final String NEW_init = "deviceInit";
    private final String NEW_mcuHardVersion = "mcuHardVersion";
    private final String NEW_mucSoftVersion = "mucSoftVersion";
    private final String NEW_mcuSoftVersion = "mcuSoftVersion";
    private final String NEW_productID = "productID";
    private final String NEW_ACCESSKEY = "accesskey";
    private final String NEW_SUBKEY = "subkey";

    /*
     * "port":5987,"dname":"xlink_dev","init":true,"did":100009899,"pid":
     * "5249b7cd4b694726a7d953bd60ef3fc8"
     * ,"mac":"AA41312111AA","password":"8888",
     * "msv":1,"mhv":1,"version":1,"ip":"192.168.6.57"
     */
    public JSONObject deviceToJson(XDevice device) throws JSONException {
        JSONObject json = new JSONObject();
        json.put(PROTOCOL, 1);
        JSONObject deviceJson = new JSONObject();
        deviceJson.put(NEW_deviceName, device.getDeviceName() + "");
        deviceJson.put(NEW_macAddress, device.getMacAddress());
        deviceJson.put(NEW_deviceIP, device.getAddress().getHostAddress());
        deviceJson.put(NEW_deviceID, device.getDeviceId());
        deviceJson.put(NEW_productID, device.getProductId());
        deviceJson.put(NEW_devicePort, device.getPort());
        deviceJson.put(NEW_version, (int) device.getVersion());
        deviceJson.put(NEW_mcuHardVersion, (int) device.getMcuHardVersion());
        deviceJson.put(NEW_mcuSoftVersion, device.getMcuSoftVersion());
        deviceJson.put(NEW_init, device.isInit());
        deviceJson.put(NEW_ACCESSKEY, device.getAccessKey());
        deviceJson.put(NEW_SUBKEY, device.getSubKey());
        json.put("device", deviceJson);
        // json.put(DEVICE_NAME, device.getDeviceName() + "");
        // json.put(MAC, device.getMacAddress());
        // json.put(ADDRESS, device.getAddress().getHostAddress());
        // json.put(DEVICE_ID, device.getDeviceId());
        // json.put(PRODUCTID, device.getProductId());
        // json.put(PORT, device.getPort());
        // json.put(VERSION, (int) device.getVersion());
        // json.put(MCU_HARD_VERSION, (int) device.getMcuHardVersion());
        // json.put(MCU_Soft_VERSION, device.getMcuSoftVersion());
        // json.put(ISINIT, device.isInit());

        return json;
    }

    public int callhandshakeWithDevice(XDevice device, String auth, HandshakeWithDeviceListener listener, int timeout) {
        return XlinkAgent.getInstance().handshakeWithDevice(device, auth, listener, timeout);
    }

    public int callhandshakeWithDevice(XDevice device, int accessKey, HandshakeWithDeviceListener listener, int timeout) {
        return XlinkAgent.getInstance().handshakeWithDevice(device, accessKey, listener, timeout);
    }

    public int callSendProbe(XDevice device, BaseListener listener) {
        return XlinkAgent.getInstance().sendProbe(device, listener);
    }
}
