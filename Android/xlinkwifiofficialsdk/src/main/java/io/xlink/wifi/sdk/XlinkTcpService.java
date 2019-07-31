package io.xlink.wifi.sdk;

import android.annotation.TargetApi;
import android.app.ActivityManager;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.IBinder;
import android.text.TextUtils;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.security.KeyStore;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

import io.xlink.wifi.sdk.encoder.EncodeBuffer;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.PacketEncoder;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.event.XlinkNetDispatcher;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.manage.NetworkManage;
import io.xlink.wifi.sdk.tcp.PacketWriter;
import io.xlink.wifi.sdk.tcp.TcpPacketReader;
import io.xlink.wifi.sdk.tcp.TcpSendPacket;
import io.xlink.wifi.sdk.util.DNSLookupThread;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.SharedPreferencesUtil;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 维护和云端链接的服务 (主要使用该服务的生命周期管理云端链接)<br>
 * （需要在AndroidManifest注册）
 *
 * @author 刘欣怡
 * @2014-5-29上午11:48:30
 */
@TargetApi(Build.VERSION_CODES.LOLLIPOP)
public class XlinkTcpService extends JobService {

    private final String LOG_TAG = "TCPService";

    private static XlinkTcpService INSTANCE;

    /**
     * 收数据包
     */
    public TcpPacketReader packetReader;
    /**
     * socket唯一
     */
    private Socket clientSocket;

    /**
     * 是否连接
     */
    private boolean connected;
    /**
     * 是否正在连接中
     */
    public static boolean connecting = false;

    private boolean isLogin;

    public int sendHeartPackCount = 0;

    PendingIntent keep_pi;
    PendingIntent reconnect_pi;
    public long lastActive;
    public final Timer keepAliveTimer = new Timer();

    private boolean isStartKeepAlive = false;
    /**
     * 是否停止服务
     */
    public static boolean isStopServer = false;

    private JobParameters jobParameters;

    private boolean mReceiverTag = false;   //广播接受者标识

    /**
     * 获取对象实例
     *
     * @return
     */
    public static XlinkTcpService getInstance() {

        return INSTANCE;
    }

    public String getKeepFilterName() {
        if (XTUtils.mContext != null) {
            return XTUtils.mContext.getPackageName() + "-tcp-keep";
        } else {
            return "-tcp-keep";
        }
    }

    public String getReconnectFilterName() {
        if (XTUtils.mContext != null) {
            return XTUtils.mContext.getPackageName() + "-tcp-reconnect";
        } else {
            return "-tcp-reconnect";
        }
    }


    @Override
    public boolean onStartJob(JobParameters params) {
        Log("XlinkTcpService onStartJob()");
        INSTANCE = this;
        jobParameters = params;
        if (!mReceiverTag) {     //在注册广播接受者的时候 判断是否已被注册,避免重复多次注册广播
            IntentFilter myIntentFilter = new IntentFilter();
            myIntentFilter.addAction(getKeepFilterName());
            myIntentFilter.addAction(getReconnectFilterName());
            myIntentFilter.addAction(Intent.ACTION_TIME_TICK);
            // 注册广播
            registerReceiver(mReceiver, myIntentFilter);
            mReceiverTag = true;    //标识值 赋值为 true 表示广播已被注册
        }
        startConnect();
        return true;
    }

    public void startConnect() {
        Log("XlinkTcpService startConnect()");
        if (SharedPreferencesUtil.queryIntValue(SdkConstants.APP_ID) == 0 || TextUtils.isEmpty(SharedPreferencesUtil.queryValue(SdkConstants.APP_KEY))) {
            Log("appid ==0 ||keys==null return onStartCommand");
        }
        if (!isConnected()) {
            currentType = XlinkProperty.TCP_TYPE;
            switch (XlinkProperty.TCP_TYPE) {
                case XlinkProperty.TCP_TYPE_AUTO:
                    connect();
                    break;
                case XlinkProperty.TCP_TYPE_NORMAL:
                    connect();
                    break;
                case XlinkProperty.TCP_TYPE_HTTP:
                    connect();
                    break;
                case XlinkProperty.TCP_TYPE_SSL:
                    connectInSSL();
                    break;
                default:
                    break;
            }
        } else {
            Log("onStart do login succeed ");
        }
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        if (mReceiverTag) {   //判断广播是否注册
            mReceiverTag = false;   //Tag值 赋值为false 表示该广播已被注销
            unregisterReceiver(mReceiver);
        }
        Log("XlinkTcpService onStopJob()");
        XlinkNetDispatcher.removeListener("XTService");
        shutdown(true, XlinkCode.CLOUD_SERVICE_KILL, false);
        stopReconnect();

        if (!isStopServer) {
            Intent service = new Intent(this, XlinkTcpService.class);
            XTUtils.mContext.stopService(service);
        }

        return false;
    }


    /**
     * 停止服务
     */
    public void stopJobService() {
        Log("XlinkTcpService stopJobService()");
        jobFinished(jobParameters, false);
    }


    public boolean isLogin() {
        if (connected && isLogin && SharedPreferencesUtil.queryIntValue(SdkConstants.APP_ID) != 0) {
            return true;
        }
        return false;
    }

    public static boolean isConnected() {
        if (XlinkTcpService.getInstance() == null) {
            return false;
        }
        return XlinkTcpService.getInstance().isLogin();
    }

    private BroadcastReceiver mReceiver = new BroadcastReceiver() {

        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            // 如果是心跳action
            MyLog.e(LOG_TAG,
                    "TCP mReceiver " + new Date() + "  "
                            + System.currentTimeMillis());
            if (action.equals(getKeepFilterName())) {
                // 判断是否正在连接
                if (!isConnected()) {
                    stopKeepAlive();
                    return;
                }
                long d = (System.currentTimeMillis() - lastActive) / 1000;
                if (sendHeartPackCount > 3) {
                    Log("tcp 3次心跳超时"
                            + d
                            + " cloud service 3 times not response ping app logout ");
                    stopKeepAlive();
                    shutdown(true, XlinkCode.CLOUD_KEEPALIVE_ERROR, true);
                    return;
                }
                long currentTimeMillis = System.currentTimeMillis();
                long differenceTime = currentTimeMillis - lastActive;
                if (sendHeartPackCount != 0
                        || differenceTime >= ((XlinkProperty.KEEPALIVE_SERVER_TIMEOUT / 2) - 3) * 1000) {
                    sendHeartPackCount++;
                    TcpPacketReader.read_count = 0;
                    SendTask task = TcpSendPacket.getInstance().sendPing();
                    sendPacket(task);
                    // Log("tcp send keep alive packet ");
                    lastActive = System.currentTimeMillis();
                }
                // reconnect action
            } else if (action.equals(getReconnectFilterName())) {
                connect();
            } else if (intent.getAction().equals(Intent.ACTION_TIME_TICK)) {
                //检查Service状态
                if (!XlinkTcpService.isConnected()) {
                    JobScheduler mJobScheduler = (JobScheduler) XTUtils.mContext.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                    JobInfo.Builder builder = new JobInfo.Builder(XlinkAgent.getTcpJobID(),
                            new ComponentName(XTUtils.mContext,
                                    XlinkTcpService.class));
                    builder.setMinimumLatency(0);
                    builder.setPersisted(false);
                    int result = mJobScheduler.schedule(builder.build());
                    Log("startOuterNetService result:" + result);
                }
            }
        }
    };


    public void startKeepAlive() {
        MyLog.e(LOG_TAG, "cloud start KeepAlive ");
        if ((System.currentTimeMillis() - lastActive) > XlinkProperty.KEEPALIVE_SERVER_TIMEOUT * 1000) {
            isStartKeepAlive = false;
        }
        if (isStartKeepAlive) {
            return;
        }
        lastActive = System.currentTimeMillis();
        int offset = (XlinkProperty.KEEPALIVE_SERVER_TIMEOUT / 3) - 2;
        if (heartbeatTask != null) {
            heartbeatTask.cancel();
            heartbeatTask = null;
        }

        heartbeatTask = new TimerTask() {

            @Override
            public void run() {
                // 判断是否正在连接
                if (!isConnected()) {
                    stopKeepAlive();
                    return;
                }
                long d = (System.currentTimeMillis() - lastActive) / 1000;
                if (sendHeartPackCount > 3) {
                    Log("tcp 3次心跳超时"
                            + d
                            + " cloud service 3 times not response ping app logout ");
                    stopKeepAlive();
                    shutdown(true, XlinkCode.CLOUD_KEEPALIVE_ERROR, true);
                    return;
                }
                long currentTimeMillis = System.currentTimeMillis();
                long differenceTime = currentTimeMillis - lastActive;
                sendHeartPackCount++;
                TcpPacketReader.read_count = 0;
                SendTask task = TcpSendPacket.getInstance().sendPing();
                sendPacket(task);
                lastActive = System.currentTimeMillis();
            }
        };
        keepAliveTimer.schedule(heartbeatTask, offset * 1000, offset * 1000);
        isStartKeepAlive = true;
    }

    private TimerTask heartbeatTask;
    int reconnect_code = 0;

    /**
     * 驱动10秒后重连服务器 ,当连接5次失败后，就会停止重连。
     */
    private void startReconnectServer() {
        if (XlinkTcpService.isStopServer) return;
        reconnect_code++;
        if (reconnect_code > 3) {
            reconnect_code = 0;
            Log("reconnect tcp server 3 time,dispatchEvent code -1");
            XlinkNetDispatcher.dispatchNetEvent(
                    SdkConstants.TCP_CONNECT_FAIL,
                    XlinkCode.CLOUD_CONNECT_ERROR);
            return;
        }
        Log("start reconnect tcp server");
        isStopReconnect = false;
        keepAliveTimer.schedule(new TimerTask() {

            @Override
            public void run() {
                // TODO Auto-generated method stub
                if (isStopReconnect) {
                    return;
                }
                connect();
            }
        }, 10000);
    }

    private void stopKeepAlive() {
        if (heartbeatTask != null) {
            heartbeatTask.cancel();
            keepAliveTimer.purge();
            heartbeatTask = null;
        }
        isStartKeepAlive = false;
    }

    boolean isStopReconnect = false;

    private void stopReconnect() {
        isStopReconnect = true;
    }


    private InputStream reader;
    private OutputStream writer;

    private static String KEYSTOREPASSWORD = "123456"; // 密钥库密码
    private static final String KEYSTOREPATH_CLIENT = "xlink_kclient.bks"; // 本地密钥库
    private static String KEYSTOREPATH_TRUST = "xlink_tclient.bks"; // 信任密钥库


    public static void setKeystorepathTrust(String trust) {
        KEYSTOREPATH_TRUST = trust;
    }

    public static void setKEYSTOREPASSWORD(String password) {
        KEYSTOREPASSWORD = password;
    }
    // private String ip = "42.121.122.23";

    /**
     * 采用SSL 加密通道连接服务器。
     */
    private void connectInSSL() {

        if (connecting) {
            Log("connectInSSL ，return...connecting is true");
            return;
        }
        if (isConnected()) {
            Log("connectInSSL---return isConnected is true");
            return;
        }

        Thread thread = new Thread() {
            @Override
            public void run() {
                // TODO Auto-generated method stub
                super.run();

                // TODO Auto-generated method stub

                if (isConnected()) {
                    Log("isConnected is true  --return connectInSSL()");
                    return;
                }
                // 42.121.122.23:1883
                try {
                    if (address == null) {
                        address = InetAddress.getByName(XlinkProperty.ADDRESS);
                    }
                    // 取得TLS协议的SSLContext实例
                    SSLContext sslContext = SSLContext.getInstance("SSL");
                    // 取得BKS类型的本地密钥库实例，这里特别注意：手机只支持BKS密钥库，不支持Java默认的JKS密钥库
                    KeyStore clientkeyStore = KeyStore.getInstance("BKS");
                    // 这里必须注意..调用sdk的 app 资源文件里面
                    // 不能有xlink_kclient.bks和xlink_tclient.bks

                    // 打包发布需要把assets文件夹一起打包
//                    InputStream clienkey_in = getResources().getAssets().open(
//                            KEYSTOREPATH_CLIENT);
                    InputStream trustkey_in = getResources().getAssets().open(
                            KEYSTOREPATH_TRUST);
                    // 初始化
//                    clientkeyStore.load(clienkey_in,
//                            KEYSTOREPASSWORD.toCharArray());
                    KeyStore trustkeyStore = KeyStore.getInstance("BKS");

                    trustkeyStore.load(trustkey_in,
                            KEYSTOREPASSWORD.toCharArray());
                    // 获得X509密钥库管理实例
                    KeyManagerFactory keyManagerFactory = KeyManagerFactory
                            .getInstance("X509");
                    keyManagerFactory.init(clientkeyStore,
                            KEYSTOREPASSWORD.toCharArray());

                    TrustManagerFactory trustManagerFactory = TrustManagerFactory
                            .getInstance("X509");
                    trustManagerFactory.init(trustkeyStore);
                    // 初始化SSLContext实例
                    sslContext.init(keyManagerFactory.getKeyManagers(),
                            trustManagerFactory.getTrustManagers(), null);

                    Log("SSLContext initialize succeed");
                    // 以下两步获得SSLSocket实例
                    SSLSocketFactory sslSocketFactory = sslContext
                            .getSocketFactory();
                    // String ip = "192.168.36.234";
                    clientSocket = (SSLSocket) sslSocketFactory.createSocket(
                            address, XlinkProperty.TCP_PORT);

                    initConnection(clientSocket);
                } catch (UnknownHostException e) {
                    startReconnectServer();
                    connecting = false;
                    Log("UnknownHostException connect SSL tcp error...");
                    XlinkNetDispatcher.dispatchNetEvent(
                            SdkConstants.TCP_CONNECT_FAIL,
                            XlinkCode.CLOUD_CONNECT_ERROR);

                } catch (IOException e1) {
                    e1.printStackTrace();
                    startReconnectServer();
                    connecting = false;
                    Log("connect SSL tcp IOException...");
                    XlinkNetDispatcher.dispatchNetEvent(
                            SdkConstants.TCP_CONNECT_FAIL,
                            XlinkCode.CLOUD_CONNECT_ERROR);
                } catch (Exception e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                    startReconnectServer();
                    connecting = false;
                    Log("connect SSL tcp Exception...");
                    XlinkNetDispatcher.dispatchNetEvent(
                            SdkConstants.TCP_CONNECT_FAIL,
                            XlinkCode.CLOUD_CONNECT_ERROR);
                } finally {
                    connecting = false;
                }

            }
        };
        thread.start();
        connecting = true;
        Log("cloud connectSSL main thread done");

    }

    private InetAddress address;

    /**
     * 连接服务器 普通方式连接
     */
    private void connect() {

        if (connecting) {
            Log("connecting is true  intercept connect() method");
            return;
        }
        if (isConnected()) {
            Log("isConnected is true  intercept connect() method");
            return;
        }
        if (!NetworkManage.getInstance().isAvailable()) {
            Log("connect tcp  network is not available");
            XlinkNetDispatcher.dispatchNetEvent(SdkConstants.TCP_CONNECT_FAIL, XlinkCode.CLOUD_CONNECT_NO_NETWORK);
            return;
        }
        stopReconnect();
        connecting = true;

        Thread thread = new Thread() {
            @Override
            public void run() {
                super.run();

                // TODO Auto-generated method stub

                if (isConnected()) {
                    Log("isConnected is true  intercept work thread connect() method");
                    return;
                }
                if (connected && SharedPreferencesUtil.queryIntValue(SdkConstants.APP_ID) != 0) {
                    Log("tcp connect succeed dolonig。。。");
                    doLogin();
                    return;
                }
                try {
                    Log("DNS: " + XlinkProperty.ADDRESS);
                    if (address == null) {
                        DNSLookupThread dnsTh = new DNSLookupThread(
                                XlinkProperty.ADDRESS);
                        dnsTh.start();
                        try {
                            dnsTh.join(XlinkProperty.TCP_CONNECT_TIMEOUT);
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                        address = dnsTh.getInetAddress();
                    }
                    if (address == null) {
                        throw new UnknownHostException("DNS "
                                + XlinkProperty.ADDRESS + " fail");
                    }
                    if (clientSocket != null) {
                        try {
                            clientSocket.close();
                        } catch (Exception e) {
                            /* ignore */
                        }
                        clientSocket = null;
                    }
                    clientSocket = new Socket();
                    if (XlinkProperty.TCP_TYPE == XlinkProperty.TCP_TYPE_HTTP
                            || currentType == XlinkProperty.TCP_TYPE_HTTP) {
                        Log(" connect tcp "
                                + address.toString()
                                + " port...TCP_TYPE =HTTP and currentType= HTTP");
                        clientSocket.connect(new InetSocketAddress(address,
                                XlinkProperty.TCP_HTTP_PORT), XlinkProperty.TCP_CONNECT_TIMEOUT);
                    } else {
                        int port = XlinkProperty.TCP_PORT;

                        switch (reconnect_code) {
                            case 0:
                                port = XlinkProperty.TCP_PORT;
                                break;
                            case 1:
                                port = XlinkProperty.TCP_PORT;
                                break;
                            case 2:
                                port = XlinkProperty.TCP_PORT;
                                break;
                            case 3:
                                port = XlinkProperty.TCP_PORT;
                                break;
                        }

                        clientSocket.connect(new InetSocketAddress(address,
                                port), XlinkProperty.TCP_CONNECT_TIMEOUT);

                        Log(" connect tcp " + address.toString()
                                + " ,port=" + port + "   TCP_TYPE_NORMAL.");
                    }
                    initConnection(clientSocket);
                    Log("tcp connect succeed..");
                } catch (UnknownHostException e) {
                    connecting = false;
                    Log("UnknownHostException connect tcp error...");
                    startReconnectServer();
                } catch (IOException e1) {
                    Log("connect tcp IOException..." + e1.getMessage());
                    // 如果tcp连接类型为auto
                    if (XlinkProperty.TCP_TYPE == XlinkProperty.TCP_TYPE_AUTO) {
                        connecting = false;
                        // 如果当前type为auto
                        if (currentType == XlinkProperty.TCP_TYPE_AUTO) {
                            // 把当前的type指向 http ，然后递归自己
                            Log("connect NORMAL fail--attempt http port");
                            currentType = XlinkProperty.TCP_TYPE_HTTP;
                            connect();
                            return;
                            // 如果是http
                        } else if (currentType == XlinkProperty.TCP_TYPE_HTTP) {
                            Log("connect http port fail --attempt ssl port");
                            // 指向 ssl, 然后调用ssl连接
                            currentType = XlinkProperty.TCP_TYPE_SSL;
                            connectInSSL();
                            return;
                        } else {
                            Log("connect tcp IOException...");
                            startReconnectServer();
                            connecting = false;
                        }

                    } else {
                        connecting = false;
                        startReconnectServer();
                    }
                } catch (Exception e) {
                    //未知错误，发起重新连接
                    connecting = false;
                    Log("UnknownHostException connect tcp error...");
                    startReconnectServer();
                }
            }

        };
        thread.start();
        Log("connect tcp main thread done.");
    }

    private void Log(String text) {
        MyLog.e(LOG_TAG, text);
    }

    /**
     * 登录到TCP公网模块
     */
    private void doLogin() {

        TcpSendPacket.getInstance().doLogin(SharedPreferencesUtil.queryIntValue(SdkConstants.APP_ID), SharedPreferencesUtil.queryValue(SdkConstants.APP_KEY),
                new BaseListener() {

                    @Override
                    public void onResponse(Packet packet) {
                        connecting = false;
                        switch (packet.code) {
                            case SdkConstants.SERVER_CODE_SUCCEED:
                                Log("login - - connect tcp succeed");
                                isLogin = true;
                                XlinkNetDispatcher.dispatchNetEvent(
                                        SdkConstants.TCP_CONNECT_SUCCEED,
                                        XlinkCode.SUCCEED);
                                startKeepAlive();
                                break;
                            case XlinkCode.TIMEOUT:
                                Log("login fail service not response packet timeout ! ");
                                // shutdown(false, -1);
                                shutdown(false, -1, true);
                                startReconnectServer();
                                break;

                            default:
                                Log("login fail code ::" + packet.code);
                                // shutdown(false, -1);
                                XlinkNetDispatcher.dispatchNetEvent(
                                        SdkConstants.TCP_CONNECT_FAIL, packet.code);
                                break;
                        }
                    }
                }, 15);
        //从之前的6秒超时改为15秒超时
    }

    public static int currentType;

    /**
     * 初始化连接
     *
     * @throws IOException
     */
    private void initConnection(Socket socket) throws IOException {

        boolean isFirstInitialization = packetReader == null;
        try {
            reader = socket.getInputStream();
            writer = socket.getOutputStream();
            if (isFirstInitialization) {
                packetReader = new TcpPacketReader(this, reader);
            } else {
                packetReader.init(reader);
            }

            if (!PacketWriter.getInstance().isRun()) {
                PacketWriter.getInstance().startup();
            }
            PacketWriter.getInstance().initTcpServer(this, writer);
            packetReader.startup();
            connected = true;

            if (XlinkProperty.TCP_TYPE == XlinkProperty.TCP_TYPE_HTTP
                    || currentType == XlinkProperty.TCP_TYPE_HTTP) {

                Log("send http prot head");
                BaseListener listener = new BaseListener() {

                    @Override
                    public void onResponse(Packet packet) {
                        // TODO Auto-generated method stub
                        if (packet.code == SdkConstants.SERVER_CODE_SUCCEED) {
                            Log("http prot head succeed  send login packet");
                            doLogin();
                        } else {
                            Log("http prot head timeout  connect tcp error");
                            connected = false;
                            XlinkNetDispatcher.dispatchNetEvent(
                                    SdkConstants.TCP_CONNECT_FAIL,
                                    XlinkCode.CLOUD_CONNECT_ERROR);
                            shutdown(false, -1, true);
                        }
                    }
                };
                EncodeBuffer encodeBuffer = PacketEncoder.getInstance()
                        .sendHttpHead(listener);
                SendTask task = new SendTask(encodeBuffer, listener, 3);
                PacketWriter.getInstance().workerThreadSendPacket(task);
                // packetWriter.sendPacket(task);
            } else {
                doLogin(); // 连接成功执行登录
            }
            reconnect_code = 0;
        } catch (IOException ex) {
            if (packetReader != null) {
                try {
                    packetReader.shutdown();
                } catch (Throwable ignore) {
                }
                packetReader = null;
            }
            if (reader != null) {
                try {
                    reader.close();
                } catch (Throwable ignore) { /* ignore */
                }
                reader = null;
            }
            if (writer != null) {
                try {
                    writer.close();
                } catch (Throwable ignore) { /* ignore */
                }
                writer = null;
            }
            if (socket != null) {
                try {
                    socket.close();
                } catch (Exception e) { /* ignore */
                }
                socket = null;
            }
            connected = false;
            throw ex; // Everything stoppped. Now throw the exception.
        }
    }

    /**
     * 关闭tcp连接
     *
     * @param isDispatch 是否需要通知给外部知道
     */
    public void shutdown(boolean isDispatch, int code, boolean isReConnect) {
        sendHeartPackCount = 0;
        // 如果未登录，就不需要通知给外围公网TCP断开,
        // 因为他们压根都不知道TCP连接上了。只有登录成功才表示连接成功
        if (!isLogin) {
            isDispatch = false; // 未登录都不通知断开
        }
        isLogin = false;
        if (connected) {
            connected = false;
            Log("disconnect shutdown isDispatch :" + isDispatch + " code :"
                    + code);
            if (packetReader != null) {
                packetReader.shutdown();
            }
            if (reader != null) {
                try {
                    reader.close();
                } catch (Throwable ignore) { /* ignore */
                }
                reader = null;
            }
            if (writer != null) {
                try {
                    writer.close();
                } catch (Throwable ignore) { /* ignore */
                }
                writer = null;
            }
            try {
                clientSocket.close();
            } catch (Exception e) {
            }
            if (isDispatch) {
                if (isReConnect) {
                    startReconnectServer();
                }
                Log("dispatch NetEvent cloud disconnect");
                XlinkNetDispatcher.dispatchNetEvent(
                        SdkConstants.TCP_DISCONNECT, code);
            }
        }

    }

    public void sendPacket(final SendTask packet) {
        PacketWriter.getInstance().mainThreadSendPacket(packet);
    }
}