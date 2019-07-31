package io.xlink.wifi.sdk.encoder;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import io.xlink.wifi.sdk.DeviceAgent;
import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.buffer.WriteBuffer;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.manage.XDeviceManage;
import io.xlink.wifi.sdk.util.MyLog;

/**
 * 构建一个任务<br>
 * 流程如下 {@link WriteBuffer} → {@link EncodeBuffer} → {@link SendTask}<br>
 * <p/>
 * 该类负责 监听器回调 控制监听器时间,超时管理。
 *
 * @author 刘欣怡
 * @2014-5-29上午11:51:49 </br>
 */
public class SendTask {
    /**
     * 任务容器
     */
    public final static ScheduledExecutorService timer = Executors
            .newSingleThreadScheduledExecutor();
    // 装载数据的容器
    private EncodeBuffer encode;
    public static int PIPE_COUNT;

    /**
     * 获取二进制数据
     *
     * @return
     */
    public WriteBuffer getBuff() {
        // udp的包
        if (encode.getChannel_type() == SdkConstants.PACKET_TYPE_UDP) {
            switch (encode.getType()) {
                case SdkConstants.TYPE_LOCAL_PIPE:
                    if (getDevice() != null) {
                        XDeviceManage.getInstance().setPipeCountAdd(
                                getDevice().getMacAddress());
                    }
                    break;
                default:
                    break;
            }
        }
        return encode.buff;
    }

    public XDevice getDevice() {
        return encode.getDevice();
    }

    public EncodeBuffer getEncodeBuff() {
        return encode;
    }

    /**
     * 监听器
     */
    private BaseListener listener;
    /**
     * 默认10秒超时
     */
    private int timeCount = 10;

    /**
     * @param buffer     发送数据包
     * @param listener  监听器
     * @param timeCount 延时超时 ，默认10秒
     */
    public SendTask(EncodeBuffer buffer, BaseListener listener, int timeCount) {
        this.encode = buffer;
        this.listener = listener;
        this.timeCount = timeCount;

    }

    /**
     * @param buffer    发送数据包
     * @param listener 监听器
     */
    public SendTask(EncodeBuffer buffer, BaseListener listener) {
        this(buffer, listener, 10);
    }

    public SendTask(EncodeBuffer buffer) {
        this(buffer, null, 0);
    }

    /**
     *
     * @param msg
     *            数据
     * @param listener
     *            监听器
     * @param timeCount
     *            超时时间
     * @param custom_pid
     *            自定义 pid
     */
    // public SendTask(EncodeBuffer buffer, BaseListener listener, int
    // timeCount) {}

    /**
     * 销毁及取消
     */
    public void stopTime() {
        // 超时,或者回包成功都remove掉
        Packet.removeTask(getMeesagid());
        cancelTimer();
    }

    public void cancelTimer() {
        if (future != null) {
            future.cancel(true);
            future = null;
        }
    }

    /**
     * 超时回调
     */
    private Runnable packetTask;

    /**
     * 启动监听
     */
    public void startTime() {
        if (getListener() == null) {
            return;
        }
        if (timeCount == 0) {
            return;
        }
        // 防止调用2次，而产生2个 task相同任务
        if (future != null) {
            future.cancel(true);
            future = null;
        }
        packetTask = new Runnable() {

            @Override
            public void run() {
                stopTime(); // 回调超时
                Packet packet = Packet.Instance(XlinkCode.TIMEOUT);
                packet.device = encode.getDevice();
                packet.messageId = encode.getIntMeeesagId();
                getListener().onResponse(packet);// 这里是子线程
                //如果是UDP发送超时进行处理
                if (encode.getChannel_type() == SdkConstants.PACKET_TYPE_UDP) {
                    switch (encode.getType()) {

                        case SdkConstants.TYPE_LOCAL_PIPE:
                            int timeoutCount = XDeviceManage.getInstance()
                                    .getDevice(encode.getDevice().getMacAddress()).timeoutCount;
                            if (timeoutCount >= 5) {
                                encode.getDevice().timeoutCount = 0;
                                MyLog.e("TIMEOUT",
                                        "TYPE_LOCAL_PIPE::timeoutCount:>5 reconnectDevice");
                                // UDP 发送pipe超时了重连设备
                                DeviceAgent.getInstance().reconnectDevice(encode.getDevice());
                            } else {
                                encode.getDevice().timeoutCount++;
                                MyLog.e("TIMEOUT", "TYPE_LOCAL_PIPE::timeoutCount:"
                                        + timeoutCount);
                            }
                            break;
                        default:
                            break;
                    }
                }
            }
        };
        // timer.schedule(packetTask, timeCount * 1000);
        //timerOut时间之后执行packetTask进行超时处理
        future = timer.schedule(packetTask, timeCount, TimeUnit.SECONDS);
    }

    private ScheduledFuture<?> future;

    public String getMeesagid() {
        return encode.getMeesagId();
    }

    public void setMeesagid(String id) {
        encode.setMeesagId(id);
    }

    // 获取监听器，
    public BaseListener getListener() {
        return listener;
    }

    public int getTimeCount() {
        return timeCount;
    }

}
