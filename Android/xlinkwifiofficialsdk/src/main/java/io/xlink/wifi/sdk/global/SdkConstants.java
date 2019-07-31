package io.xlink.wifi.sdk.global;

/**
 * sdk内部常量
 *
 * @author Liuxy
 * @2015年5月22日上午9:14:11 </br>
 * @explain
 */
public final class SdkConstants {
    private SdkConstants() {
    }

    /* TODO---------------------------公网通讯Code码---------------------- */
    public static final int SERVER_CODE_SUCCEED = 0;
    public static final int SERVER_CODE_INVALID_PARAM = 1;
    public static final int SERVER_CODE_INVALID_KEY = 2;
    public static final int SERVER_CODE_UNAVAILABLE_ID = 3;
    public static final int SERVER_CODE_SERVER_ERROR = 4;

    /*
     *
     * TODO----------------------------包类型(内网)
     */

    public static final int PACKET_TYPE_UDP = 1;
    public static final int PACKET_TYPE_TCP = 2;
    public static final int TYPE_LOCAL_SCAN = 1;
    public static final int TYPE_LOCAL_HANDSHAKE = 2;
    public static final int TYPE_LOCAL_PROBE = 3;
    public static final int TYPE_LOCAL_SET = 4;
    public static final int TYPE_LOCAL_SYNC = 5;
    public static final int TYPE_LOCAL_GETSUBKEY = 7;
    public static final int TYPE_LOCAL_PIPE = 8;
    public static final int TYPE_LOCAL_SPW = 9;
    public static final int TYPE_LOCAL_PING = 13;
    public static final int TYPE_LOCAL_SETACK = 11;
    public static final int TYPE_LOCAL_BYEBYE = 14;

    /*
     * TODO----------------------------公网类型定义
     */
    public static final int TYPE_OUTER_LOGIN = 1;
    public static final int TYPE_OUTER_SET = 3;
    public static final int TYPE_OUTER_SYNC = 4;
    public static final int TYPE_OUTER_SETPWD = 5;
    public static final int TYPE_OUTER_PIPE = 7;
    public static final int TYPE_OUTER_PIPE_SYNC = 8;
    public static final int TYPE_OUTER_SUBSCRIPTION = 9;
    public static final int TYPE_OUTER_PROBE = 10;
    public static final int TYPE_OUTER_EVENT = 12;
    public static final int TYPE_OUTER_PING = 13;
    public static final int TYPE_OUTER_DISCONNECT = 14;

    /* TODO---------------内网发送长度定义码----------------- */
    public static final int LENGTH_HEADER = 5;// 协议头固定长度
    public static final int LENGTH_LOCAL_SCAN = 4;// 扫描固定长度
    public static final int LENGTH_LOCAL_HANDSHAKE = 22;// 扫描固定长度
    public static final int LENGTH_LOCAL_BYEBYE = 2;// 扫描固定长度
    public static final int LENGTH_LOCAL_PING = 2;
    public static final int LENGTH_LOCAL_PIPE = 5;
    public static final int LENGTH_LOCAL_PIPE_RESPONSE = 7;
    public static final int LENGTH_LOCAL_SETPWD = 37;
    public static final int LENGTH_LOCAL_SETACK = 9;
    public static final int LENGTH_LOCAL_GETSUBKEY = 20;
    public static final int LENGTH_LOCAL_response_PIPE = 3;
    public static final int LENGTH_LOCAL_PROBE = 3;
    public static final int LENGTH_LOCAL_SET = 5;


    /* TODO---------------公网发送长度定义码----------------- */
    /**
     * 公网登录，未包含key长度
     */
    public static final int LENGTH_OUTER_LOGIN = 10;
    public static final int LENGTH_OUTER_PIPE = 7;
    public static final int LENGTH_OUTER_PIPE_SYNC = 7;
    public static final int LENGTH_OUTER_PIPE_RESPONSE = 7;//SYNC 数据回包
    public static final int LENGTH_OUTER_SET = 7;
    public static final int LENGTH_OUTER_DISCONNECT = 1;
    public static final int LENGTH_OUTER_SUBSCRIPTION = 53;
    public static final int LENGTH_OUTER_SETPWD = 39;
    public static final int LENGTH_OUTER_PROBE = 7;

    /* TODO-------------------SCAN------------------- */
    public static final int SCNA_MAC = 1;
    public static final int SCNA_PRODUCT = 2;

    /* TODO----------XlinkNetDispatcher----------------- */
    public static final int UDP_BIND_SUCCEED = 1;
    public static final int UDP_BIND_FAIL = 2;
    public static final int UDP_DISCONNECT = 3;
    public static final int TCP_CONNECT_SUCCEED = 4;
    public static final int TCP_CONNECT_FAIL = 5;
    public static final int TCP_DISCONNECT = 6;
    public static final int HTTP_TASK_MSGID = 999;

    public static final String APP_ID = "APP_ID";
    public static final String APP_KEY = "APP_KEY";
}
