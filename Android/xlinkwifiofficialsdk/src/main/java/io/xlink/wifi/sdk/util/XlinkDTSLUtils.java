package io.xlink.wifi.sdk.util;

import android.util.Log;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.bean.DtlsCacheBuffer;
import io.xlink.wifi.sdk.buffer.ReadBuffer;
import io.xlink.wifi.sdk.buffer.WriteBuffer;
import io.xlink.wifi.sdk.decoder.PacketDecoder;
import io.xlink.wifi.sdk.decoder.ReciveTask;
import io.xlink.wifi.sdk.encoder.EncodeBuffer;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.tcp.PacketWriter;

/**
 * Created by tdh-pc on 17/2/16.
 */

public class XlinkDTSLUtils {

    private static XlinkDTSLUtils instance;

    private Thread writerThread;
    private Thread readerThread;

    //当前的加密任务
    private SendTask sendTask;
    //当前的解密任务
    private ReciveTask reciveTask;

    public Boolean done;

    //加密的队列
    private final BlockingQueue<SendTask> encrypt_queue;
    //解密的队列
    private final BlockingQueue<ReciveTask> decrypt_queue;

    private static HashMap<String, List<DtlsCacheBuffer>> noSendDataList = new HashMap<String, List<DtlsCacheBuffer>>();

    private XlinkDTSLUtils() {
        encrypt_queue = new ArrayBlockingQueue<SendTask>(500, true);
        decrypt_queue = new ArrayBlockingQueue<ReciveTask>(500, true);
        startup();
    }

    public synchronized void startup() {
        if (writerThread == null) {
            initWriteThread();
        } else {
            if (writerThread.isAlive()) {

            } else {
                writerThread.interrupt();
                writerThread = null;
                initWriteThread();
            }
        }


        if (readerThread == null) {
            initReadThread();
        } else {
            if (readerThread.isAlive()) {

            } else {
                readerThread.interrupt();
                readerThread = null;
                initReadThread();
            }
        }
    }

    private void initWriteThread() {
        writerThread = new Thread() {
            public void run() {
                writePackets();
            }
        };
        writerThread.setName("XlinkDTSLUtils Writethread");
        writerThread.setDaemon(true);
        done = false;
        writerThread.start();
    }

    private void initReadThread() {
        readerThread = new Thread() {
            public void run() {
                readPackets();
            }
        };
        readerThread.setName("XlinkDTSLUtils Readthread");
        readerThread.setDaemon(true);
        done = false;
        readerThread.start();
    }

    /**
     * 把数据发出去
     */
    private void writePackets() {
        while (!done) {
            Log.e("NDK", "-----------writePackets----------");

            sendTask = _nextWritePacket();
            // 如果任务是空的
            if (sendTask == null) {
                continue;
            }
            // 如果有数据监听，就把任务放到队列里，等待数据返回 回调
            if (sendTask.getListener() != null && sendTask.getMeesagid() != null) {
                Packet.put(sendTask.getMeesagid(), sendTask); // 添加队列
                sendTask.startTime();// 启动定时器,判断数据超时
            }

            EncodeBuffer buffer = sendTask.getEncodeBuff();
            if (buffer == null) {
                Log.e("NDK", "writePackets EncodeBuffer null");
                continue;
            }

            Log.e("NDK", "要进行加密的数据->" + sendTask.getEncodeBuff().getAddress().toString().replace("/", ""));
            Log.e("NDK", "要进行加密的port->" + sendTask.getEncodeBuff().getPort());

            encryptSendData(sendTask.getEncodeBuff().buff.array(),
                    sendTask.getEncodeBuff().getAddress().toString().replace("/", "")
                    , sendTask.getEncodeBuff().getPort());
        }
    }

    /**
     * 获取下一个包
     *
     * @return
     */
    private SendTask _nextWritePacket() {
        SendTask packet = null;
        while (!done && (packet = encrypt_queue.poll()) == null) {
            try {
                synchronized (encrypt_queue) {
                    encrypt_queue.wait();
                }
            } catch (InterruptedException ie) {
            }
        }
        if (packet != null) {
            return packet;
        } else {
            return null;
        }
    }


    /**
     * 解析数据
     */
    private void readPackets() {
        while (!done) {
            reciveTask = _nextReadPacket();
            // 如果任务是空的
            if (reciveTask == null) {
                continue;
            }

            Log.e("NDK", "要进行解密的数据->" + XTUtils.getHexBinString(reciveTask.getData()));
            Log.e("NDK", "要进行解密的ip->"+reciveTask.getReceivePacket().getAddress().toString().replaceAll("/", ""));
            decryptReciveData(reciveTask.getData(), reciveTask.getReceivePacket().getAddress().toString().replaceAll("/", "")
            ,reciveTask.getReceivePacket().getPort());
        }
    }

    /**
     * 获取下一个包
     *
     * @return
     */
    private ReciveTask _nextReadPacket() {
        ReciveTask packet = null;
        while (!done && (packet = decrypt_queue.poll()) == null) {
            try {
                synchronized (decrypt_queue) {
                    decrypt_queue.wait();
                }
            } catch (InterruptedException ie) {
            }
        }
        if (packet != null) {
            return packet;
        } else {
            return null;
        }
    }


    /**
     * Sends the specified packet to the server.
     *
     * @param packet the packet to send.
     */
    public void mainThreadSendPacket(final SendTask packet) {
        XTUtils.postToWorkerThread(new Runnable() {

            @Override
            public void run() {
                putEncryptTask(packet);
            }
        });
    }

    //将加密任务将入队列
    public void putEncryptTask(SendTask packet) {
        // 如果线程还在while
        if (!done) {
            try {
                encrypt_queue.put(packet);
            } catch (InterruptedException ie) {
                ie.printStackTrace();
                return;
            }
            synchronized (encrypt_queue) {
                encrypt_queue.notifyAll();
            }
        }
    }

    //将解密任务将入队列
    public void putDecryptTask(ReciveTask packet) {
        // 如果线程还在while
        if (!done) {
            try {
                decrypt_queue.put(packet);
            } catch (InterruptedException ie) {
                ie.printStackTrace();
                return;
            }
            synchronized (decrypt_queue) {
                decrypt_queue.notifyAll();
            }
        }
    }

    /**
     * 清空消息队列
     */
    public void clearQueue() {
        writerThread = null;
        readerThread=null;
        done = true;
        synchronized (encrypt_queue) {
            encrypt_queue.notifyAll();
            encrypt_queue.clear();
        }
        synchronized (decrypt_queue) {
            decrypt_queue.notifyAll();
            decrypt_queue.clear();
        }
    }

    public static XlinkDTSLUtils getInstance() {
        if (instance == null) {
            instance = new XlinkDTSLUtils();
        }
        return instance;
    }

    static {
        System.loadLibrary("xlinkdtsl");
    }

    /**
     * 进行初始化
     *
     * @param privateKey
     * @param publicKeyX
     * @param publicKeyY
     */
    public native void initDTSL(byte[] privateKey, byte[] publicKeyX, byte[] publicKeyY);

    /**
     * 加密发送数据(数据异步返回)
     *
     * @param data
     */
    public native void encryptSendData(byte[] data, String addr, int port);

    /**
     * 解密收到的数据(数据异步返回)
     *
     * @param data
     * @return
     */
    public native void decryptReciveData(byte[] data, String addr,int port);

    /**
     * 获取连接状态
     *
     * @return
     */
    public native int getState(String addr,int port);

    /**
     * 清除peer
     *
     * @return
     */
    public native void clearPeer(String addr,int port);

    public native String test();


    public void get(byte[] aa) {
        Log.e("NDK", "get->" + XTUtils.getHexBinString(aa));
    };

    /**
     * 加密数据回调
     *
     * @param data
     */
    public void onReceiveEncryptData(byte[] data, byte[] address, byte[] port) {
        String ipAddress = new String(address);
        String _port = new String(port);

        Log.e("NDK", "加密回调->" + XTUtils.getHexBinString(data));
        Log.e("NDK", "加密回调的ip->" + ipAddress);
        Log.e("NDK", "加密回调的port->" + _port);

        //将加密结果封装成sendtask加入队列
        WriteBuffer write = new WriteBuffer(data.length);
        write.writeBytes(data);
        EncodeBuffer buffer = new EncodeBuffer(write);
        try {
            buffer.setAddress(InetAddress.getByName(ipAddress));
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
        buffer.setPort(Integer.parseInt(_port));
        final SendTask task = new SendTask(buffer);
        if(XlinkUdpService.isStopServer) {
            Log.e("NDK", "XlinkDtls isStopServer-------");
            XTUtils.postToWorkerThread(new Runnable() {

                @Override
                public void run() {
                    PacketWriter.getInstance().sendUdpData(task);
                }
            });
        }else{
            PacketWriter.getInstance().mainThreadSendPacket(task);
        }
    }

    public void OnInit() {
    }

    /**
     * 解密数据回调
     *
     * @param data
     */
    public void onReceiveDecryptData(byte[] data, byte[] address, byte[] port) {
        String ipAddress = new String(address);
        String _port = new String(port);

        Log.e("NDK", "解密回调->" + XTUtils.getHexBinString(data));
        Log.e("NDK", "解密回调ip->" + ipAddress);
        Log.e("NDK", "解密回调port->" + _port);

        ReadBuffer readData = new ReadBuffer(data, 0);
        try {
            PacketDecoder.getInstance().dispatchInnerBuff(
                    InetAddress.getByName(ipAddress), readData,
                    Integer.parseInt(_port),
                    new InetSocketAddress(ipAddress, Integer.parseInt(_port)));
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
    }

    /**
     * 缓存未发送的数据
     *
     * @param data
     */
    public void onReceiveNoSendData(byte[] data, byte[] address, byte[] port) {
        String ipAddress = new String(address);
        String _port = new String(port);

        Log.e("NDK", "缓存未发送数据的回调->" + XTUtils.getHexBinString(data));
        Log.e("NDK", "缓存未发送数据的回调ip->" + ipAddress);
        Log.e("NDK", "缓存未发送数据的回调port->" + _port);

        DtlsCacheBuffer buffer=new DtlsCacheBuffer();
        buffer.setIpAddress(ipAddress);
        buffer.setPort(Integer.parseInt(_port));
        buffer.setData(data);

        List<DtlsCacheBuffer> noSendBufferSparseArray=noSendDataList.get(ipAddress);
        if(noSendBufferSparseArray!=null){
            noSendBufferSparseArray.add(buffer);
        }else{
            noSendBufferSparseArray=new ArrayList<DtlsCacheBuffer>();
            noSendBufferSparseArray.add(buffer);
            noSendDataList.put(ipAddress,noSendBufferSparseArray);
        }
    }

    /**
     * 消息通知
     *
     * @param type
     * @param data
     */
    public void onEventNotify(int type, byte[] data,byte[] address) {
        int state=XTUtils.bytesToShort(data);
        String ipAddress = new String(address);
        Log.e("NDK", "onEventNotify->" + state);
        if(state== XlinkProperty.DTLS_CONNECTED){
            //如果判断到连接成功就把该发的数据发出去
            List<DtlsCacheBuffer> noSendBufferSparseArray=noSendDataList.get(ipAddress);
            if(noSendBufferSparseArray!=null){
                for(int i=0;i<noSendBufferSparseArray.size();i++){
                    encryptSendData(noSendBufferSparseArray.get(i).getData(),
                            noSendBufferSparseArray.get(i).getIpAddress()
                            ,noSendBufferSparseArray.get(i).getPort());
                }
                noSendDataList.remove(ipAddress);
            }
        }
    }
}
