package io.xlink.wifi.sdk;

import android.annotation.TargetApi;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.Date;
import java.util.Timer;
import java.util.TimerTask;

import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.event.XlinkNetDispatcher;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.manage.XDeviceManage;
import io.xlink.wifi.sdk.tcp.PacketWriter;
import io.xlink.wifi.sdk.udp.UdpPacketReader;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;
import io.xlink.wifi.sdk.util.XlinkDTSLUtils;

/**
 * 维护和本地UDP功能的服务 (主要使用该服务的生命周期管理UDP绑定)
 *
 * @author Liuxy
 * @2015年1月23日上午11:52:24
 * @explain
 */
@android.support.annotation.RequiresApi(api = Build.VERSION_CODES.LOLLIPOP)
public final class XlinkUdpService extends JobService {
    // 全局 socket
    private DatagramSocket socket;

    public String getKeepFilterName() {
        if (XTUtils.mContext != null) {
            return XTUtils.mContext.getPackageName() + "-upd-keep";
        } else {
            return "-upd-keep";
        }
    }

    public static boolean isConnected() {
        if (XlinkUdpService.getInstance() == null) {
            return false;
        }
        return XlinkUdpService.getInstance().connected;

    }

    private static XlinkUdpService srvice;

    public UdpPacketReader reader;

    // 是否开启连接
    private boolean connected = false;

    /**
     * 是否正在连接中
     */
    public static boolean connecting = false;
    /**
     * 是否停止服务
     */
    public static boolean isStopServer = false;

    public static XlinkUdpService getInstance() {
        return srvice;
    }

    private JobParameters jobParameters;

    @Override
    public boolean onStartJob(JobParameters params) {
        Log("onStartJob");
        srvice = this;
        jobParameters = params;
        keepAliveTimer = new Timer();

        if (!connected) {
            connect();
        }

        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        Log("onStopJob");
        shutdown(true, XlinkCode.LOCAL_SERVICE_KILL);
        // 注册广播
        if (mReceiver != null) {
            try {
                unregisterReceiver(mReceiver);
            } catch (Exception e) {
            }
        }
        if (keepAliveTimer != null) {
            keepAliveTimer.cancel();
            keepAliveTimer = null;
        }
        Log("upd service onDestroy");
        if (!isStopServer) {
            Intent service = new Intent(this, XlinkUdpService.class);
            XTUtils.mContext.stopService(service);
            Log("upd RestartService... on onDestroy");
        }
        return false;
    }

    /**
     * 停止服务
     */
    public void stopJobService() {
        Log("XlinkUdpService stopJobService! ");
        jobFinished(jobParameters, false);
    }


    PendingIntent keep_pi;
    public long lastActive;
    private boolean isStartKeepAlive = false;
    public Timer keepAliveTimer;
    private long lastAction;

    public boolean isStartKeepAlive() {
        if (System.currentTimeMillis() - lastAction > 15000) {
            isStartKeepAlive = false;
        }
        return isStartKeepAlive;
    }

    public void startKeepAlive() {
        if (isStartKeepAlive()) {
            return;
        }
        isStartKeepAlive = true;
        lastActive = System.currentTimeMillis();

        if (heartbeatTask != null) {
            heartbeatTask.cancel();
            heartbeatTask = null;
        }
        lastAction = System.currentTimeMillis();
        heartbeatTask = new TimerTask() {

            @Override
            public void run() {
                // Log("local check heartbeat");
                // 这里遍历设备表，判断是否发送设备心跳
                XDeviceManage.getInstance().checkKeepAlive();
                lastAction = System.currentTimeMillis();
            }
        };

        keepAliveTimer.schedule(heartbeatTask, 10000, 10000);

    }

    private TimerTask heartbeatTask;
    private BroadcastReceiver mReceiver = new BroadcastReceiver() {

        @Override
        public void onReceive(Context context, Intent intent) {
            // TODO Auto-generated method stub
            String action = intent.getAction();
            MyLog.e(LOG_TAG,
                    "UDP mReceiver " + new Date() + "  "
                            + System.currentTimeMillis());
            if (action.equals(getKeepFilterName())) {
                // 这里遍历设备表，判断是否发送设备心跳
                XDeviceManage.getInstance().checkKeepAlive();
            }
        }
    };

    public void stopKeepAlive() {
        Log.v("UDPService", "stopKeepAlive()");
        if (heartbeatTask != null) {
            heartbeatTask.cancel();
            heartbeatTask = null;
        }
    }

    // 连接服务
    public void connect() {
        if (connecting || connected) {
            Log("upd connecting bind ...return ");
            return;
        }
        connecting = true;

        XTUtils.postToWorkerThread(new Runnable() {
            @Override
            public void run() {
                try {
                    Log("bind udp ...");

                    socket = new DatagramSocket(null);
                    socket.setBroadcast(true);
                    socket.bind(new InetSocketAddress(0));

                    initConnect();
                    XlinkProperty.APP_PORT = socket.getLocalPort();
                    Log("bind udp prot:" + XlinkProperty.APP_PORT);
                } catch (SocketException e) {
                    e.printStackTrace();
                    // 这里监听 UDP端口失败.
                    Log("bind udp  fail ");
                    XlinkNetDispatcher.dispatchNetEvent(
                            SdkConstants.UDP_BIND_FAIL,
                            XlinkCode.LOCAL_CONNECT_ERROR);
                } finally {
                    connecting = false;
                }
            }
        });
    }

    // socket连接成功 初始化连接
    public void initConnect() {
        if (!PacketWriter.getInstance().isRun()) {
            PacketWriter.getInstance().startup();
        }
        PacketWriter.getInstance().initUdpServer(this, socket);
        reader = new UdpPacketReader(srvice, socket);
        reader.startup();
        connected = true;
        Log("udp bind succeed");
        XlinkNetDispatcher.dispatchNetEvent(SdkConstants.UDP_BIND_SUCCEED,
                XlinkCode.SUCCEED);
    }

    private final String LOG_TAG = "UDPService";

    public void Log(String log) {
        MyLog.e(LOG_TAG, log);
    }

    /**
     * 断开连接
     *
     * @param isDispatch 是否需要通知外部。
     */
    public void shutdown(boolean isDispatch, int code) {
        if (connected) {
            connected = false;
            if (socket != null) {
                socket.close();
            }
            if (reader != null) {
                reader.shutdown();
            }
            if (isDispatch) {
                // 通知外部，连接已断开
                Log("upd bind close");
                XlinkNetDispatcher.dispatchNetEvent(
                        SdkConstants.UDP_DISCONNECT, code);
            }
        }
    }


    /**
     * 发送数据包
     *
     * @param task
     */
    public void sendPacket(SendTask task) {
        //扫描包不加密
        if (XlinkAgent.getInstance().getUseDTLS() && !task.getEncodeBuff().isProduct_scan
                && !task.getEncodeBuff().isMac_scan) {
            XlinkDTSLUtils.getInstance().mainThreadSendPacket(task);
        } else {
            PacketWriter.getInstance().mainThreadSendPacket(task);
        }
    }

    public void sendPacketFront(SendTask task) {
        PacketWriter.getInstance().mainThreadSendPacketFront(task);
    }
}
