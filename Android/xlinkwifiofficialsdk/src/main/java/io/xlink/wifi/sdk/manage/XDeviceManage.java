package io.xlink.wifi.sdk.manage;

import android.util.Log;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

import io.xlink.wifi.sdk.DeviceAgent;
import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XlinkDTSLUtils;

public class XDeviceManage {

    private static XDeviceManage instance;
    /*
     * 通过MAC地址来存的设备表
     */
    public static final ConcurrentHashMap<String, XDevice> deviceMap = new ConcurrentHashMap<String, XDevice>();
    private boolean isUpdateDevice = false;// 判断是否需要更新arraylist 的设备列表

    public static XDeviceManage getInstance() {
        if (instance == null) {
            instance = new XDeviceManage();
        }
        return instance;
    }

    private XDeviceManage() {
        // load();
    }

    public void removeAllDevice() {
        isUpdateDevice = true;
        deviceMap.clear();
    }

    // private boolean b = false;
    // private synchronized void load() {
    // }

    public long time;

    public void setPipeCountAdd(String mac) {
        isUpdateDevice = true;
        XDevice device = deviceMap.get(mac);
        if (device != null) {
            device.timeoutCount++;
        }
    }

    public void setPipeCountZero(String mac) {
        isUpdateDevice = true;
        XDevice device = deviceMap.get(mac);
        if (device != null) {
            device.timeoutCount = 0;
        }
    }

    /**
     * 判断是否是错误设备
     *
     * @param device
     * @return true 错误的设备， false正确的设备
     */
    public boolean isErrorDeivce(XDevice device) {
        if (device == null || device.getAddress() == null
                || device.getMacAddress() == null
                || device.getMacAddress().equals("")) {

            return true;
        }
        return false;
    }

    public void Log(String msg) {
        MyLog.e("DeviceManage", msg);
    }

    public void addDevice(XDevice dev) {
        isUpdateDevice = true;
        deviceMap.put(dev.getMacAddress(), dev);
    }

    public XDevice getDevice(String mac) {

        return deviceMap.get(mac);
    }

    public XDevice getDevice(int id) {
        for (XDevice device : getDevices()) {
            if (device.getDeviceId() == id) {
                return device;
            }
        }
        return null;
    }

    public XDevice inSessIdgetDevice(int id) {
        for (XDevice device : getDevices()) {
            if (device.getSessionId() == id) {
                return device;
            }
        }
        return null;
    }

    public static final ArrayList<XDevice> listDev = new ArrayList<XDevice>();

    public synchronized ArrayList<XDevice> getDevices() {
        if (isUpdateDevice) {
            listDev.clear();
            synchronized (deviceMap) {
                Iterator<Entry<String, XDevice>> iter = deviceMap.entrySet()
                        .iterator();
                while (iter.hasNext()) {
                    Entry<String, XDevice> entry = iter.next();
                    listDev.add(entry.getValue());
                }
            }
            isUpdateDevice = false;
        }
        return listDev;
    }

    public void updataDevice(XDevice dev) {
        isUpdateDevice = true;
        deviceMap.remove(dev.getMacAddress());
        deviceMap.put(dev.getMacAddress(), dev);
    }

    public void removeDevice(String mac) {
        isUpdateDevice = true;
        XDevice xDevice = deviceMap.get(mac);
        if (xDevice != null) {
            if (XlinkAgent.getUseDTLS()) {
                XlinkDTSLUtils.getInstance().clearPeer(xDevice.getAddress().toString().replaceAll("/", ""), xDevice.getPort());
            }
            deviceMap.remove(mac);
        }
    }

    // 检查是否需要发心跳
    public void checkKeepAlive() {
       // Log.v("UDPService","checkKeepAlive()");
        if (deviceMap.size() == 0) {
            XlinkUdpService.getInstance().stopKeepAlive();
            return;
        }
        boolean isAvailable = false;// 判断是否有需要发心跳的设备
        for (XDevice device : getDevices()) {
            if (device.isLAN()) {
                isAvailable = true;
                device.checkKeepAlive();
            }
        }
        if (!isAvailable) {// 停止
            XlinkUdpService.getInstance().stopKeepAlive();
        }
    }

    /**
     * 设置所有设备ssid都为0
     */
    public void setAllDeviceSsid() {
        ArrayList<XDevice> devs = getDevices();
        for (XDevice device : devs) {
            if (device.isLAN()) {
                device = DeviceAgent.getInstance().setSsid(device, -1);
                updataDevice(device);
                DeviceAgent.getInstance().reconnectDevice(device);
            }
        }

    }
}
