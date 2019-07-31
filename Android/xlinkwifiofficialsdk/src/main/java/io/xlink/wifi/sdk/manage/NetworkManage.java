package io.xlink.wifi.sdk.manage;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.text.TextUtils;

import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkTcpService;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.SharedPreferencesUtil;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * @author LiuXinYi
 * @version 1.0.0
 * @Date 2015年5月9日 上午10:29:27
 * @Description [监听网络变化]
 */
public class NetworkManage {
    public static final String CONNECTIVITY_CHANGE_ACTION = "android.net.conn.CONNECTIVITY_CHANGE";
    private static NetworkManage instance;

    public static NetworkManage getInstance() {
        if (instance == null) {
            instance = new NetworkManage();
        }
        return instance;
    }

    boolean isDestroy = true;

    public void init() {
        if (!isDestroy) {
            return;
        }
        isDestroy = false;
        registerDateTransReceiver();
    }

    private void registerDateTransReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(CONNECTIVITY_CHANGE_ACTION);
        filter.setPriority(1000);
        XTUtils.mContext.registerReceiver(receiver, filter);
    }

    /**
     * 网络发送改变,当wifi打开的时候会自动启动UDP服务,并启动tcp连接,如果是手机网络打开则停止UDP连接,开启TCP连接
     */
    BroadcastReceiver receiver = new BroadcastReceiver() {

        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();

            if (TextUtils.equals(action, CONNECTIVITY_CHANGE_ACTION)) {// 网络变化的时候会发送通知

                NetworkInfo info = getNetWorkChange();
                if (info != null && info.isAvailable()) {
                    switch (info.getType()) {
                        case ConnectivityManager.TYPE_WIFI:
                            if (!XlinkUdpService.isConnected()) {
                                if (XlinkUdpService.getInstance() != null) {
                                    JobScheduler mJobScheduler = (JobScheduler) XTUtils.mContext.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                                    JobInfo.Builder builder = new JobInfo.Builder(XlinkAgent.getUdpJobID(),
                                            new ComponentName(XTUtils.mContext,
                                                    XlinkUdpService.class));
                                    builder.setMinimumLatency(0);
                                    builder.setPersisted(false);
                                    mJobScheduler.schedule(builder.build());
                                }
                            }
                            break;
                        case ConnectivityManager.TYPE_MOBILE:
                            XDeviceManage.getInstance().setAllDeviceSsid();
                            if (XlinkUdpService.getInstance() != null) {
                                XlinkUdpService.getInstance().shutdown(false, 0);
                            }
                            // XlinkAgent.getInstance().login(TcpSendPacket.id,
                            // TcpSendPacket.keys);
                            break;
                        default:
                            // XlinkAgent.getInstance().login(TcpSendPacket.id,
                            // TcpSendPacket.keys);
                            break;
                    }
                    if (!XlinkTcpService.isConnected()) {
                        XlinkAgent.getInstance().login(SharedPreferencesUtil.queryIntValue(SdkConstants.APP_ID),
                                SharedPreferencesUtil.queryValue(SdkConstants.APP_KEY));
                    }
                }
                XDeviceManage.getInstance().setAllDeviceSsid();

            }
        }
    };

    public NetworkInfo getNetWorkChange() {
        ConnectivityManager mConnMgr = (ConnectivityManager) XTUtils.mContext
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo aActiveInfo = mConnMgr.getActiveNetworkInfo();
        return aActiveInfo;
        // aActiveInfo.isAvailable()
    }

    public boolean isAvailable() {
        NetworkInfo info = getNetWorkChange();
        if (info == null) {
            return false;
        }
        return info.isAvailable();
    }

    public void destroy() {
        if (!isDestroy) {
            isDestroy = true;
            XTUtils.mContext.unregisterReceiver(receiver);
        }
    }

}
