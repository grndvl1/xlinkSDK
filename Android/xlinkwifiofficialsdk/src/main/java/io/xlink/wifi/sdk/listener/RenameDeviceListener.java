package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.manage.XDeviceManage;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * Created by tdh-pc on 16/11/15.
 * 设备重命名回调
 */

public abstract class RenameDeviceListener extends BaseListener {

    @Override
    public final void onResponse(final Packet packet) {
        XDeviceManage.getInstance().updataDevice(packet.device);
        XTUtils.postToMainThread(new Runnable() {

            @Override
            public void run() {
                onRenameResponse(packet.device, packet.code);
            }
        });
    }

    /**
     * 订阅设备回调
     *
     * @param device
     *            当前订阅的设备
     * @param code
     *            订阅返回值
     */
    public abstract void onRenameResponse(XDevice device, int code);
}
