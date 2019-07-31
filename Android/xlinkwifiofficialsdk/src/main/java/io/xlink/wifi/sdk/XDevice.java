package io.xlink.wifi.sdk;

import android.util.Log;

import java.io.Serializable;
import java.net.InetAddress;
import java.net.SocketAddress;

import io.xlink.wifi.sdk.event.XlinkNetDispatcher;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.udp.UdpSendPacket;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;
import io.xlink.wifi.sdk.util.XlinkDTSLUtils;

/**
 * ge SDK可识别的设备
 *
 * @author Liuxy
 * @2015年1月23日上午11:50:40 </br>
 * @explain
 */
public final class XDevice implements Serializable {
    private static final long serialVersionUID = 1L;
    // 超时时间
    private int timeout = XlinkProperty.KEEPALIVE_DEVICE_TIMEOUT;
    private int maxTimeout;
    private long lastActive;
    // 内网通讯的session Id;
    private int sessionId = -1;
    // 内网的ip地址
    private InetAddress address;
    // 设备的版本
    private byte version = 0;
    // 设备 mac地址
    private String mac;
    // // 设备key
    // private String deviceKey;
    // 设备监听的端口
    private int port;
    // 设备在公网注册的id
    private int deviceId;
    // 设备名称
    private String deviceName;
    // // 设备 key
    // private byte keys;
    // 设备产品id 可以确定为设备类型
    private String productId;
    // 设备硬件版本
    private byte mcuHardVersion = 0;
    // 设备软件版本
    private int mcuSoftVersion = 0;
    // 设备端点值列表
    // private SparseArray<DataPoint> points;
    private int states = XlinkCode.DEVICE_STATE_OFFLIEN;

    //内网是否有连接上设备
    private boolean isLanControlDev;
    //外网是否有连接上设备
    private boolean isCloudControlDev;
    //是否正在尝试重连
    private boolean isRetryConnect;

    private boolean isInit = false;
    // 设备授权码
    private String authkey;

    //设备accessKey
    private int accessKey = -1;
    private int subKey = -1;

    //设备类型
    private int productType;

    // 设备收到的最后一次byte
    private byte[] pipebs;
    // 最后一次收到pipe的时间戳
    private long lastPipeTime;
    private SocketAddress remoteSocket;

    protected void setPipebs(byte[] bs) {
        pipebs = bs;
        lastPipeTime = System.currentTimeMillis();
    }


    public boolean isRetryConnect() {
        return isRetryConnect;
    }

    public void setRetryConnect(boolean retryConnect) {
        isRetryConnect = retryConnect;
    }

    public boolean isCloudControlDev() {
        return isCloudControlDev;
    }

    public void setIsCloudControlDev(boolean isCloudControlDev) {
        this.isCloudControlDev = isCloudControlDev;
    }

    public boolean isLanControlDev() {
        return isLanControlDev;
    }

    public void setIsLanControlDev(boolean isLanControlDev) {
        this.isLanControlDev = isLanControlDev;
    }

    /**
     * 判断在5秒内是否是重复的pipe数据
     *
     * @param newBs
     * @return
     */
    protected boolean isRepeatPipe(byte[] newBs) {

        if (pipebs != null && newBs.equals(pipebs)
                && System.currentTimeMillis() - lastPipeTime < 5000) {
            return true;
        }
        return false;

    }

    /**
     * 获取设备授权码
     *
     * @return
     */
    public String getAuthkey() {
        return authkey;
    }

    /**
     * 设置设备授权码
     *
     * @param authkey
     */
    public void setAuthkey(String authkey) {
        this.authkey = authkey;
    }

    /**
     * 判断设备是否有被初始化过;<br>
     * 如果未初始化，则调用
     * {@link XlinkAgent #connectDevice(XDevice, String, io.ge.wifi.sdk.listener.ConnectDeviceListener)}
     * 之前，需要先设置设备初始授权码；<br>
     * 如果已经初始化，则需要获取该设备授权码才能连接并控制设备
     *
     * @return false 未初始化过 true已经初始化过
     */
    public boolean isInit() {
        return isInit;
    }

    /**
     * 判断设备连接类型<br>
     * 1.路由器直连;<br>
     * 2.云连接<br>
     * 3.未连接<br>
     *
     * @return 返回值有：<br>
     * {@link XlinkCode #DEVICE_STATE_OFFLIEN}<br>
     * 设备未连接<br>
     * {@link XlinkCode #DEVICE_STATE_LOCAL_LINK}<br>
     * 设备当前处于内网环境<br>
     * {@link XlinkCode #DEVICE_STATE_OUTER_LINK}<br>
     * 设备当前处于云端环境<br>
     */
    public int getDevcieConnectStates() {
        if (states == XlinkCode.DEVICE_STATE_LOCAL_LINK) {
            if (!isValidSessionId()) {
                states = XlinkCode.DEVICE_STATE_OFFLIEN;
            }
        }
        return states;
    }

    /**
     * 设置设备当前网络状态（该属性自动通过
     * {@link XlinkAgent #connectDevice(XDevice, String, io.ge.wifi.sdk.listener.ConnectDeviceListener)}
     * ） 方法改变.
     *
     * @param states {@link XlinkCode #DEVICE_STATE_OFFLIEN}<br>
     *               设置为 设备未连接<br>
     *               {@link XlinkCode #DEVICE_STATE_LOCAL_LINK}<br>
     *               设置为 设备处于内网环境<br>
     *               {@link XlinkCode #DEVICE_STATE_OUTER_LINK}<br>
     *               设置为 设备当前处于云端环境<br>
     */
    protected void setStates(int states) {
        if(states==XlinkCode.DEVICE_STATE_LOCAL_LINK){
            isLanControlDev=true;
        }
        if(states==XlinkCode.DEVICE_STATE_OUTER_LINK){
            isCloudControlDev=true;
        }
        if(states==XlinkCode.DEVICE_STATE_OFFLIEN){
            isLanControlDev=false;
            isCloudControlDev=false;
        }
        this.states = states;
    }

    /**
     * 判断设备是否通过路由器直连
     *
     * @return true 路由器直连, false 不是路由器直连
     */
    public boolean isLAN() {
        return isLanControlDev;
        //return getDevcieConnectStates()==XlinkCode.DEVICE_STATE_LOCAL_LINK;
    }

    private boolean isValidSessionId(){
        if (System.currentTimeMillis() - lastActive > timeout * 1000) {
            setSessionId(-1);
        }
        return sessionId > 0;
    }
    /**
     * 判断该设备是否激活（也就是device id是否可用）<br>
     * （只有连接成功过设备，该方法才准确。）<br>
     * {@link #getDeviceId()}该属性只有连接设备成功后才有。
     *
     * @return
     */
    public boolean isValidId() {
        return deviceId > 0;
    }

    protected void setInit(boolean isInit) {
        this.isInit = isInit;
    }

    /**
     * 获取设备在局域网内socket address <br>
     * 注意：如果{@link XDevice #getSessionId()}<=0， 则该函数会返回 null或者该socket address不准确
     *
     * @return
     */
    public SocketAddress getLocalAddress() {
        return remoteSocket;
    }

    public void setLocalAddress(SocketAddress remoteSocket) {
        this.remoteSocket = remoteSocket;
    }

    @Override
    public String toString() {
        // TODO Auto-generated method stub
        StringBuilder sb = new StringBuilder();
        sb.append("MacAddress:" + getMacAddress());
        sb.append(" Did:" + getDeviceId());
        sb.append(" IP:" + getAddress());
        sb.append(" Ssid :" + getSessionId());
        return sb.toString();
    }

    protected XDevice(String mac) {
        this.mac = mac;
        timeout = XlinkProperty.KEEPALIVE_DEVICE_TIMEOUT;
        maxTimeout = timeout * 1000;
    }


    public int getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(int accessKey) {
        this.accessKey = accessKey;
    }
    public int getSubKey() {
        return subKey;
    }

    public void setSubKey(int subKey) {
        this.subKey = subKey;
    }

    /**
     * 获取设备mcu的软件版本
     *
     * @return
     */
    public int getMcuSoftVersion() {
        return mcuSoftVersion;
    }

    public void setMcuSoftVersion(int mcuSoftVersion) {
        this.mcuSoftVersion = mcuSoftVersion;
    }

    /**
     * 获取设备mcu的硬件版本
     *
     * @return
     */
    public byte getMcuHardVersion() {
        return mcuHardVersion;
    }

    public void setMcuHardVersion(byte mcuVersion) {
        this.mcuHardVersion = mcuVersion;
    }

    /**
     * 获取设备的产品编号<br>
     * 可用于确定设备类型
     *
     * @return
     */
    public String getProductId() {
        return productId;
    }

    protected void setProductId(String productId) {
        this.productId = productId;
    }

    /**
     * 获取设备当处于直连路由器时，心跳超时时间。<br>
     * 超过该时间，设备未应答，则设备直连路由器掉线
     *
     * @return
     */
    public int getTimeout() {
        return timeout;
    }

    /**
     * 获取设备在局域网的sessionId,每次路由器直连设备都会产生一个session id
     *
     * @return
     */
    public int getSessionId() {
        return sessionId;
    }

    protected void setSessionId(int sessionId) {
        lastActive = System.currentTimeMillis();
        // Log("修改设备：" + this.getMacAddress() + " ssid为" + sessionId);
        if (this.sessionId == sessionId) {
            return;
        }
        this.sessionId = sessionId;
        // 如果设置为0，
        if (sessionId <= 0) {
            if (states == XlinkCode.DEVICE_STATE_LOCAL_LINK) {
                XlinkNetDispatcher.dispatchDeviceState(
                        XlinkCode.DEVICE_CHANGED_OFFLINE, this);
                setStates(XlinkCode.DEVICE_STATE_OFFLIEN);
            }
        } else {// 如果不为0，就启动定时器
            refreshActive();
            // startTimer();
            setStates(XlinkCode.DEVICE_STATE_LOCAL_LINK);
        }
    }

    // 记录发送 心跳包次数
    private int count = 0;
    /**
     * 控制设备超时次数，当某个时间段超时次数过多，就重连设备
     */
    public int timeoutCount;

    public void checkKeepAlive() {
        if (isActiveOffline()) {
            Log.v("UDPService","setOffLine()");
            setOffLine();
            return;
        }
        // 判断是否发送ping包
        //if (isSendPing()) {
            Log.v("UDPService","sendPing()");
            UdpSendPacket.getInstance().sendPing(XDevice.this);
            count++;
        //}

    }

    // protected void startTimer() {
    // Log("device " + mac + " start timer");
    //
    // keepAliveTask = new Runnable() {
    //
    // @Override
    // public void run() {
    // // 判断是否已经掉线
    // if (isActiveOffline()) {
    // setOffLine();
    // stopTimeOut();
    // } else { // if (count == 2) {
    // try { // 等待2秒，看ping是否有返回
    // Thread.sleep(2000);
    // } catch (InterruptedException e) {
    // }
    // if (count != 0) { // 如果还未等于0，则没返回，执行重连设备流程
    //
    // Log("device:" + this + " keepAlive timeout reconnectDevice");
    // count = 0;
    // DeviceAgent.getInstance().reconnectDevice(XDevice.this);
    // }
    // }
    // }
    // }
    // };
    // }

    private void Log(String text) {
        MyLog.e("Device", text);
    }

    protected void setTimeOut(int sec) {
        timeout = sec;
    }

    // 判断是否因为心跳未回包 掉线
    private boolean isActiveOffline() {
        // 这里是连续发了3次心跳都未有会包。
        if (count >= 3) {
            Log("device mac :" + getMacAddress() + "count>3----offline");
            return true;
        }
        if (System.currentTimeMillis() - lastActive > maxTimeout) {
            Log("mac :" + getMacAddress() + "sessionId :" + sessionId
                    + " offline");
            // 掉线了
            return true;
        }
        return false;
    }

    private long timedff = 0;
    private long timerdff2 = 0;

    protected boolean isSendPing() {
        // 如果有1次心跳未回.继续发心跳包
        long dff = System.currentTimeMillis() - lastActive;// 时间差
        if (timedff == 0) {
            timedff = ((timeout / 4) - 1) * 1000; // 4分钟之一
        }
        if (dff >= timedff) {
            lastActive = System.currentTimeMillis();
            return true;
        }
        // if (timerdff2 == 0) {
        // timerdff2 = ((timeout / 2) - 1) * 1000;
        // }
        // // 如果心跳时间满足
        // if (dff >= timerdff2) {
        // return true;
        // }
        return false;
    }

    /**
     * 刷新心跳时间
     */
    protected void refreshActive() {
        count = 0;
        lastActive = System.currentTimeMillis();
    }

    /**
     * 设置为不在线。
     */
    private void setOffLine() {
        lastActive = System.currentTimeMillis();
        setSessionId(0);
        if (XlinkAgent.getUseDTLS()) {
            XlinkDTSLUtils.getInstance().clearPeer(getAddress().toString().replaceAll("/", ""),getPort());
        }
    }

    /**
     * 获取设备的版本号
     *
     * @return
     */
    public byte getVersion() {
        return version;
    }

    public void setVersion(byte version) {
        this.version = version;
    }

    @Override
    public int hashCode() {
        if (getMacAddress() != null) {
            return getMacAddress().hashCode();
        }
        return super.hashCode();
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof XDevice) {
            XDevice dev = (XDevice) o;
            if (dev.getMacAddress() != null && this.getMacAddress() != null) {
                return dev.getMacAddress().equals(this.getMacAddress());
            }
        }
        return super.equals(o);
    }

    /**
     * 获取设备的MAC地址
     *
     * @return
     */
    public String getMacAddress() {
        return mac;
    }

    protected void setMac(byte[] mac) {
        this.mac = XTUtils.mac2String(mac);
    }

    protected void setMac(String mac) {
        this.mac = mac;
    }

    public int getProductType() {
        return productType;
    }

    protected void setProductType(int productType) {
        this.productType = productType;
    }

    /**
     * 获取设备在局域网监听的udp端口号
     *
     * @return
     */
    public int getPort() {
        return port;
    }

    protected void setPort(int port) {
        this.port = port;
    }

    /**
     * 获取设备在xlink服务器唯一id （设备需要激活才有device id，并且需要连接成功设备，才会返回device id）
     *
     * @return
     */
    public int getDeviceId() {
        return deviceId;
    }

    protected void setDeviceId(int deviceId) {
        this.deviceId = deviceId;
    }

    /**
     * 获取设备的名称
     *
     * @return
     */
    public String getDeviceName() {
        return deviceName;
    }

    /**
     * 获取设备名称
     *
     * @return
     */
    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    /**
     * 获取设备在局域网内地址
     *
     * @return
     */
    public InetAddress getAddress() {
        return address;
    }

    protected void setAddress(InetAddress address) {
        this.address = address;
    }

}
