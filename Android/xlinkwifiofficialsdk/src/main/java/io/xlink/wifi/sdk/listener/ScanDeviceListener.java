package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;

/**
 * 扫描设备的回调<br>
 * 使用方式:<br>
 * {@link XlinkAgent #scanDeviceByProductId(String, ScanDeviceListener)}
 * 
 * @author Liuxy
 * @explain
 */
public abstract class ScanDeviceListener {
    /**
     * 扫描到的设备
     * 
     * @param device
     */
    public abstract void onGotDeviceByScan(XDevice device);
}
