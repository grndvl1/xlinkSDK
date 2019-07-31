package io.xlink.wifi.sdk.event;

import io.xlink.wifi.sdk.encoder.Packet;

/**
 * 数据监听器基类
 * 
 * @author Liuxy
 * @2014-5-29 11:49:59 </br>
 */
public abstract class BaseListener {
    /**
     * 数据回调
     * 
     * @param receive
     */
    public abstract void onResponse(Packet packet);

//    public void postPacket(Packet packet) {
//    }
}
