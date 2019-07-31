package io.xlink.wifi.sdk;

import io.xlink.wifi.sdk.listener.ConnectDeviceListener;
import io.xlink.wifi.sdk.listener.XlinkNetListener;

/**
 * 常量定义类
 *
 * @author Liuxy
 * @2015年1月23日上午11:32:07 </br>
 * @explain
 */
public class XlinkCode {
    /*--------------调用方法返回int型常量--------------------*/
    /**
     * 成功
     */
    public final static int SUCCEED = 0;// 成功
    /**
     * 未初始化SDK
     */
    public final static int NO_INIT = -1;// sdk未初始化
    /**
     * 设备无内网环境时，调用本地方法的错误
     */
    public final static int NO_HANDSHAKE = -2;// 未握手成功
    /**
     * 设备属性残缺（设备为空，设备 address为空，设备mac地址为空）
     */
    public final static int ERROR_DEVICE = -3;// 错误的设备
    /**
     * 未连接网络，或服务器
     */
    public final static int NO_CONNECT_SERVER = -4;// 未连接网络，或服务器
    /**
     * 未先调用{@link XlinkAgent #initDevice(XDevice)}方法初始化设备，直接操作设备产生的错误
     */
    public final static int NO_DEVICE = -6;// 未找到设备
    /**
     * 重复调用非异步方法，而产生的错误<br>
     * 如，重复调用
     * {@link XlinkAgent #connectDevice(XDevice, String, ConnectDeviceListener)}
     */
    public final static int ALREADY_EXIST = -7;// 该任务已经存在。
    /**
     * 无效的参数传递
     */
    public final static int INVALID_PARAM = -8;// 无效参数
    /**
     * 无效的设备ID
     */
    public final static int INVALID_DEVICE_ID = -9;// 无效的设备ID
    /**
     * 当前网络环境非wifi环境
     */
    public final static int NETWORD_UNAVAILABLE = -10;// 当前网络不是wifi

    /**
     * 非法的数据端点值
     */
    public final static int INVALID_POINT = -11;

    /**
     * 监听数据超时
     */
    public final static int TIMEOUT = -100;
    /**
     * 发送数据时，服务器中断了连接
     */
    public final static int SERVER_DISCONNECT = -101;
    /**
     * 连接设备 异步回调
     * {@link ConnectDeviceListener #onConnectDevice(XDevice xDeivce, int result)}
     * 设备密码错误
     */
    public final static int CONNECT_DEVICE_INVALID_KEY = 102;
    // /**
    // * 连接设备 异步回调
    // * {@link ConnectDeviceListener #onConnectDevice(XDevice xDeivce, int
    // result)}
    // * 连接设备失败，设备未在局域网内，并且app未登录到xlink服务器；
    // */
    // // public final static int CONNECT_DEVICE_NO_LOGIN = 114;
    // /**
    // * 连接设备 异步回调
    // * {@link ConnectDeviceListener #onConnectDevice(XDevice xDeivce, int
    // result)}
    // * 当前APP ID 未订阅该连接设备
    // */
    // public final static int CONNECT_DEVICE_NO_SUBSCRIBE = 105;
    /**
     * 连接设备，设备在xlink服务器未激活，未找到设备id.
     */
    public final static int CONNECT_DEVICE_NO_ACTIVATE = 109;
    /**
     * 连接设备 异步回调
     * {@link ConnectDeviceListener #onConnectDevice(XDevice xDeivce, int result)}
     * 连接设备失败，设备不在线
     */
    public final static int CONNECT_DEVICE_OFFLINE = 110;

    /**
     * {@link ConnectDeviceListener #onConnectDevice(XDevice xDeivce, int result)}
     * 连接设备失败，设备在局域网未找到，并且本身网络只有局域网环境，无法在公网判断设备在不在线
     */
    public final static int CONNECT_DEVICE_OFFLINE_NO_LOGIN = 111;
    /**
     * 连接设备 异步回调
     * {@link ConnectDeviceListener #onConnectDevice(XDevice xDeivce, int result)}
     * 连接设备失败，发送数据超时.
     */
    public final static int CONNECT_DEVICE_TIMEOUT = 200;
    /**
     * 连接设备失败，服务器内部错误
     * {@link ConnectDeviceListener #onConnectDevice(XDevice xDeivce, int result)}
     */
    public final static int CONNECT_DEVICE_SERVER_ERROR = 104;
    /* TODO--------------------监听器返回的类型-------- */
    /**
     * 设备或者服务器返回无效参数（SDK内部错误）
     */
    public static final int SERVER_CODE_INVALID_PARAM = 1;
    /**
     * 非法访问无效的密码(密码不正确,)
     */
    public static final int SERVER_CODE_INVALID_KEY = 2;
    /**
     * 设备ID错误，非法的设备ID
     */
    public static final int SERVER_CODE_UNAVAILABLE_ID = 3;
    /**
     * 服务器内部错误
     */
    public static final int SERVER_CODE_SERVER_ERROR = 4;
    /**
     * 设备未授权，由于订阅关系不正确引起 ，该app id未订阅成功该设备
     */
    public static final int SERVER_CODE_UNAUTHORIZED = 5;
    /**
     * 服务器返回状态码，设备不在线
     */
    public static final int SERVER_DEVICE_OFFLIEN = 10;
    // sdk 自己定义code

    /* TODO-----------------CLOUD DISCONNECT type-------------------- */
    /**
     * 公网断开，socket关闭了连接
     */
    public final static int CLOUD_STATE_DISCONNECT = -1;

    /**
     * 公网断开，网络问题导致心跳超时，
     */
    public final static int CLOUD_KEEPALIVE_ERROR = -2;

    /**
     * {@link XlinkCLOUDService }
     * Service被异常停止而导致云端网络断开，且不会重启；如果还想使用云端网络（需要成功调用login接口）
     */
    public final static int CLOUD_SERVICE_KILL = -3;
    /**
     * 该帐号在其他地方登录.
     */
    public final static int CLOUD_USER_EXTRUSION = 3;

    /* TODO-----------------CLOUD CONNECT type-------------------- */
    /**
     * 连接公网服务器失败/解析域名失败
     */
    public final static int CLOUD_CONNECT_ERROR = -1;
    /**
     * 连接公网服务器/无网络连接
     */
    public final static int CLOUD_CONNECT_NO_NETWORK = -2;

    /* TODO-------------------本地网络 DISCONNECT type-------- */
    /**
     * 本地网络异常
     */
    public final static int LOCAL_THREAD_ERROR = -1;
    /**
     * {@link XlinkLOCALService }
     * Service被异常停止而导致本地网络断开，且不会重启；如果还想使用本地网络（需要成功调用start接口）
     */
    public final static int LOCAL_SERVICE_KILL = -2;

    /* TODO-----------------LOCAL CONNECT type-------------------- */
    /**
     * 本地端口绑定失败（）
     */
    public final static int LOCAL_CONNECT_ERROR = -1;

    /* TODO---------------------LOCAL DISCONNECT TYPE------------- */

    /**
     * {@link XDevice #getDevcieConnectStates() } 设备不在线
     */
    public final static int DEVICE_STATE_OFFLIEN = -1;
    /**
     * {@link XDevice #getDevcieConnectStates() } 设备局域网在线
     */
    public final static int DEVICE_STATE_LOCAL_LINK = 0;
    /**
     * {@link XDevice #getDevcieConnectStates() } 设备云端在线
     */
    public final static int DEVICE_STATE_OUTER_LINK = 1;
    /**
     * 内网通道的更新数据端点包
     * {@link XlinkNetListener #onDataPointUpdate(XDevice,List<DataPoint> datapoints, int channel)}
     */
    public final static int CHANGED_UPDATAPOINT_LOCAL = 0;
    /**
     * 云端网络通道的更新数据端点包
     * {@link XlinkNetListener #onDataPointUpdate(XDevice,List<DataPoint> datapoints, int channel)}
     */
    public final static int CHANGED_UPDATAPOINT_CLOUD = 1;

    /**
     * 0 	Byte或者BOOL
     * 1 	Int16
     * 2 	Unsigned Int16
     * 3 	Int32
     * 4 	Unsigned Int32
     * 5 	Int64
     * 6 	Unsigned Int64
     * 7 	Float(IEEE754标准)
     * 8 	Double(IEEE754标准)
     * 9 	String
     */
    /**
     *    1 	布尔类型
     2 	单字节
     3 	16位短整型
     4 	32位整型
     5 	浮点
     6 	字符串
     */
//    public final static int DP_TYPE_BYTE = 0;
//    public final static int DP_TYPE_SHORT = 1;
//    public final static int DP_TYPE_USHORT = 2;
//    public final static int DP_TYPE_INT = 3;
//    public final static int DP_TYPE_UINT = 4;
//    public final static int DP_TYPE_LONG = 5;
//    public final static int DP_TYPE_ULONG = 6;
//    public final static int DP_TYPE_FLOAT = 7;
//    public final static int DP_TYPE_DOUBLE = 8;
//    public final static int DP_TYPE_STRING = 9;


    public final static int DP_TYPE_BOOL = 1;
    public final static int DP_TYPE_BYTE = 2;
    public final static int DP_TYPE_SHORT = 3;
    public final static int DP_TYPE_INT = 4;
    public final static int DP_TYPE_FLOAT = 5;
    public final static int DP_TYPE_STRING = 6;
    public final static int DP_TYPE_BYTEARRAY=7;


    public final static int DEVICE_CHANGED_CONNECTING = -1;
    public final static int DEVICE_CHANGED_OFFLINE = -2;
    public final static int DEVICE_CHANGED_CONNECT_SUCCEED = -3;

    public final static int WPS_NETWORD_UNAVAILABLE = 1;
    public final static int WPS_CONNECT_GW_TIMEOUT = 2;
    public final static int WPS_OPEN_FAIL = 3;

    // /*------------------------广播常量---------------------------*/
    // /**
    // * 当设备端点发生改变时，广播的Action
    // */
    // public static String DEVICE_UPDATA_DATAPOINT = "DEVICE_DATAPOINT";
    // /**
    // * 当设备名称发生改变时，广播的Action
    // */
    // public static String DEVICE_UPDATA_NAME = "DEVICE_NAME";
    // /**
    // * 当设备添加时，广播的Action
    // */
    // public static String DEVICE_ADD = "DEVICE_ADD";
    // /**
    // * 当设备有pipe1数据时，广播的Action
    // */
    // public static String DEVICE_PIPE1 = "DEVICE_PIPE1";
    // /**
    // * 当设备有pipe2数据时，广播的Action
    // */
    // public static String DEVICE_PIPE2 = "DEVICE_PIPE2";
    // /**
    // * 当设备状态发现变化时，广播的Action
    // */
    // public static String DEVICE_UPDATA_STATUS = "DEVICE_STATUS";
    //
    // /**
    // * 广播携带的设备mac地址
    // */
    // public static String KEY_DEVICE_MACADDRESS = "KEY_DEVICE_MACADDRESS";
    // /**
    // * 如果是设备状态变化广播时，用此key 获取设备状态。
    // */
    // public static String KEY_DEVICE_STATUS = "KEY_DEVICE_STATUS";
    // /**
    // * 如果是设备名称变化广播时，用此key 获取设备名称。
    // */
    // public static String KEY_DEVICE_NAME = "KEY_DEVICE_NAME";
    // /**
    // * 如果是设备端点改变广播时，用此key 获取{@link DataPoint}
    // */
    // public static String KEY_DEVICE_DATAPOINT = "KEY_DEVICE_DATAPOINT";
    // /**
    // * 如果是收到设备pipe数据时，用此key 获取pipe 标志
    // */
    // public static String KEY_DEVICE_FLAG = "KEY_DEVICE_FLAG";
    // /**
    // * 如果是收到设备pipe数据时，用此key 获取pipe数据;
    // */
    // public static String KEY_DEVICE_PIPE = "KEY_DEVICE_PIPE";
    //
    // /*---------------------------公网通讯Code码----------------------*/
    //
    // /**
    // * 发送成功
    // */
    // public static final int SERVER_CODE_SUCCEED = 0;
    // /**
    // * 无效参数
    // */
    // public static final int SERVER_CODE_INVALID_PARAM = 1;
    // /**
    // * 非法访问
    // */
    // public static final int SERVER_CODE_INVALID_KEY = 2;
    // /**
    // * 不可用的ID
    // */
    // public static final int SERVER_CODE_UNAVAILABLE_ID = 3;
    // /**
    // * 服务器内部错误
    // */
    // public static final int SERVER_CODE_SERVER_ERROR = 4;
    // /**
    // * 消息没授权，由于订阅关系不正确引起
    // */
    // public static final int CODE_UNAUTHORIZED = 5;
    // /*----------------------------网络类型----------------------*/
    // /**
    // * {@link XlinkNetListener #onConnectedNetwork(type)} 当网络变化的时候 返回类型是wifi
    // */
    // public static final int TYPE_WIFI = ConnectivityManager.TYPE_WIFI;
    // /**
    // * {@link XlinkNetListener #onConnectedNetwork(type)} 当网络变化的时候 返回类型移动网络
    // */
    // public static final int TYPE_MOBILE = ConnectivityManager.TYPE_MOBILE;
    //
    // /*
    // * -------------------------设备状态类型
    // */
    // /**
    // * {@link XDevice#getState()} 当设备内网环境下在线
    // */
    // public static final int DEVICE_STATE_INNER = 11;
    // /**
    // * {@link XDevice#getState()} 当设备公网环境下在线
    // */
    // public static final int DEVICE_STATE_OUTER = 12;
    // /**
    // * {@link XDevice#getState()} 当设备不在线
    // */
    // public static final int DEVICE_STATE_OFFLINE = 10;
    // /*----------------------数据包错误类型定义--------------------*/
    // /**
    // * {@link ReceiveResponse#code} 设备未找到
    // */
    // public static final int DEVICE_NOT_FOUND = 31;
    // /**
    // * {@link ReceiveResponse#code}通讯服务未开启
    // */
    // public static final int SERVER_NOT_OPEN = 32;
    // /**
    // * {@link ReceiveResponse#code}设备不在线，不能控制。
    // */
    // public static final int DEVICE_OFFLINE = 33;
    //
    // /**
    // * {@link ReceiveResponse#code}重复登录
    // */
    // public static final int LOGIN_REPETITON = 34;
    // /**
    // * {@link ReceiveResponse#code}数据发送超时
    // */
    // public static final int PACKET_TIMEOUT = 35;
    //
    // /**
    // * {@link ReceiveResponse#code}设置设备名称 长度错误.
    // */
    // public static final int NAME_LENGTH_ERROR = 36;
    // /**
    // * {@link ReceiveResponse#code}控制设备端口值未找到
    // */
    // public static final int POINT_NOT_FOUND = 37;
    // /**
    // * {@link ReceiveResponse#code}控制设备端口值错误
    // */
    // public static final int POINT_ERROR = 38;
    // /**
    // * {@link ReceiveResponse#code}订阅设备失败
    // */
    // public static final int SUB_FAILUR = 39; // 订阅失败
    // /**
    // * {@link ReceiveResponse#code}订阅设备 内网成功.
    // */
    // public static final int SUB_INNER_SUCCEED = 40;// 内网订阅成功，没有在公网订阅成功。
    // /**
    // * {@link ReceiveResponse#code}订阅设备公网订阅成功，内网也订阅成功
    // */
    // public static final int SUB_All_SUCCEED = 41;// 内网，公网都订阅成功。
    // /**
    // * {@link ReceiveResponse#code}反订阅设备成功。
    // */
    // public static final int UNSUB_SUCCEED = 42;
    // /**
    // * {@link ReceiveResponse#code}反订阅设备失败。
    // */
    // public static final int UNSUB_FAIL = 43;
    // /**
    // * 未在Manifest 配置 ge 平台的access id 和 secret ke，而使用公网服务。
    // */
    // public static final int ACCESS_ID_ERR = 44;
    // /*----------------------HTTP数据包错误类型定义--------------------*/
    //
    // /**
    // * HTTP链接网络问题导致的失败
    // */
    // public static final int HTTP_NETWORK_ERR = 41;
    // /**
    // * HTTP请求成功
    // */
    // public static final int HTTP_SUCCEED = 42;
    // /**
    // * HTTP请求失败
    // */
    // public static final int HTTP_FAILURE = 43;
    //
    // /*-------------------------这里是连接网络的错误code码---------------------------------
    // */
    // /**
    // * 网络错误导致连接服务器失败
    // */
    // public static final int NETWORK_CONNECT_ERR = 51; // 网络错误，无网络连接
    //
    // /* ------------------------ 这是公网连接失败Code码 --------------------- */
    // /**
    // * 公网连接CLOUD异常
    // */
    // public static final int CLOUD_CONNECT_ERR = 52; // 公网连接CLOUD异常
    // /**
    // * 公网CLOUD连接成功后，服务器拒绝登录
    // */
    // public static final int CLOUD_LOGIN_ERR = 53; // 公网CLOUD连接成功后，登录异常
    // /**
    // * 公网CLOUD连接成功，登录服务器超时
    // */
    // public static final int CLOUD_LOGIN_TIMEOUT = 57; // 公网CLOUD连接成功后，登录超时
    //
    // /*--------------------------这里是内网连接失败的Code码----------------*/
    // /**
    // * 内网绑定端口异常
    // */
    // public static final int UPD_CONNECT_ERR = 54; // 内网绑定端口异常
    // /**
    // * 无wifi网络不能绑定LOCAL端口
    // */
    // public static final int LOCAL_NOT_WIFINET = 55; // 无wifi网络而去连接内网
    //
    // /*-------------------------这里是断开错误Code----------------*/
    // /**
    // * 网络服务被关闭了
    // */
    // public static final int SERVICE_KILL = 60; //
    // /**
    // * 网络环境异常导致的断开
    // */
    // public static final int NETWORK_ERR_DISCONNECT = 61;// 网络环境异常导致的断开
    //
    // /*-------------------------这里是公网断开错误Code----------------*/
    // /**
    // * 心跳超时，断开CLOUD 可能原因，网络不稳定.
    // */
    // public static final int CLOUD_KEEPALIVE_ERR = 62; //
    // /**
    // * socket断开
    // */
    // public static final int CLOUD_SOCKET_DISCONNECT_ERR = 63; // CLOUD
    //
    // /**
    // * 服务器主动断开
    // */
    // public static final int CLOUD_SERVICE_DISCONNECT_ERR = 64; // 公网服务器主动断开
    // /**
    // * 内部网络socket断开
    // */
    // public static final int LOCAL_SOCKET_DISCONNECT_ERR = 66;// 内网socket断开

}
