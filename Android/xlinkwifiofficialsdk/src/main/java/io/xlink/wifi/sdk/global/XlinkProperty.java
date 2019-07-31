package io.xlink.wifi.sdk.global;

/**
 * key value 说明 <br>
 * cm.server.addr — cm.ge.cn —连接服务器的ip地址<br>
 * cm.server.type — auto/nor mal/http /ssl —auto:⾃⾏选择登录模式，⼏个端⼝轮番尝试连接； normal:
 * 23778标准端⼝；http：80端⼝http通道；ssl： ssl数据加密端⼝<br>
 * cm.server.auto.reconnect — true/false SDK是否⾃⾏重连服务器<br>
 * cm.server.auto.reconnect.interval.min cm.server.auto.re connect.interval.max
 * 10(s) 180(s) SDK⾃⾏重新连接服务器的最⼩间隔； SDK⾃⾏重新连接服务器的最⼤间隔； SDK⾃动重连的间隔算法；<br>
 * interval = min(cm.server.auto.reconnect.interval.min * count,
 * cm.server.auto.reconnect.interval.max); wait = rand(interval - 5(s), interval
 * + 5(s)) count为重连次数，从0 开始<br>
 * cm.server.keepalive 180(s) 与服务器保持⼼跳连接间隔时间，过了这个时间没有⼼跳 或服务器没有回包即为掉线<br>
 * device.local.keepalive 180(s) 与本地设备保持⼼跳连接的时间间隔，过了这个时间没有 ⼼跳应答，设备即为离线状态<br>
 * message.local.overtime 5(s) 本地消息在传输时多⻓时间没有接收到应答即为超时<br>
 * message.cloud.overtime 15(s) 云端消息在传输时多⻓时间没有接收到应答即为超时
 */

public class XlinkProperty {
    /**
     * 设置tcp连接类型为 auto
     */
    public final static int TCP_TYPE_AUTO = 1;
    /**
     * 设置tcp连接类型为 默认连接
     */
    public final static int TCP_TYPE_NORMAL = 2;
    /**
     * 设置tcp连接类型为 http端口连接
     */
    public final static int TCP_TYPE_HTTP = 3;
    /**
     * 设置tcp连接类型为 SSL加密连接
     */
    public final static int TCP_TYPE_SSL = 4;
    // 当前SDK版本号
    public final static int VERSION = 3;
    /**
     * CM 服务器地址
     */
    public static String ADDRESS = "cm.ge.cn";
    // public static String ADDRESS="121.41.119.225";
    /**
     * TCP 连接默认端口
     */
    public static int TCP_PORT = 23778;
    /**
     * TCP SSL加密连接端口
     */
    public static int TCP_SSL_PORT = 23779;
    /**
     * TCP 80端口（有些电脑或者路由器防火墙限制只能使用 80端口）
     */
    public static int TCP_HTTP_PORT = 80;
    /**
     * TCP 和cm服务器 超时时间
     */
    public static int KEEPALIVE_SERVER_TIMEOUT = 180;
    /**
     * udp 设备监听端口
     */
    public static int DEVICE_PORT = 5987;
//    public static int DEVICE_PORT = 5988;
    /**
     * TCP socket 连接超时时间  10秒
     */
    public static int TCP_CONNECT_TIMEOUT=10000;
    /**
     * UDP app数据监听的端口 "零"是随机绑定
     */
    public static int APP_PORT = 0;
    /**
     * 和设备的超时时间
     */
    public static int KEEPALIVE_DEVICE_TIMEOUT = 100;
    /**
     * TCP连接类型
     */
    public static int TCP_TYPE = TCP_TYPE_NORMAL; // 默认是普通端口连接
    /**
     * 是否断线重连
     */
    public static boolean RECONNECT = false;
    /**
     * 和本地设备通讯，超时时间
     */
    public static int LOCA_TIMEOUT = 5;
    /**
     * 和云端服务器通讯，超时时间
     */
    public static int CLOUD_TIMEOUT = 7;


    public static int DTLS_CONNECTED=478;
    /**
     * HTTP打洞包
     * 
     * @return
     */
    public static final String getHttpHead() {
	return "CONNECT " + ADDRESS + ":80 HTTP/1.1\r\nHost: " + ADDRESS
		+ ":80\r\n\r\n";
    }
}
