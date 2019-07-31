package io.xlink.wifi.sdk.util;

import android.app.ActivityManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Random;

import io.xlink.wifi.sdk.global.XlinkProperty;

/**
 * 各大实用工具
 *
 * @author Liuxy
 * @2015年1月15日下午4:55:46 </br>
 * @explain
 */
public final class XTUtils {

    public static Context mContext;// 全局实例

    public static String API_KEY;
    // 数据编码类型(固定)
    public static final String ENCODING = "UTF-8";
    private static Handler workHandler = null;
    private static Handler mainHandler = null;
    private static HandlerThread bgThread = null;

    private static int jobId = 0;

    public static Handler getMainHandler() {
        return mainHandler;
    }

    public static void initHandler() {
        bgThread = new HandlerThread("Xlink Worker Thread",
                android.os.Process.THREAD_PRIORITY_BACKGROUND);
        bgThread.start();
        workHandler = new Handler(bgThread.getLooper());
        mainHandler = new Handler();
    }

    /**
     * Map转换为 字符串
     *
     * @param map
     * @return
     */
    public static String getString(HashMap<String, Object> map) {
        JSONObject jo = new JSONObject();
        Iterator<Entry<String, Object>> iter = map.entrySet().iterator();
        while (iter.hasNext()) {
            Entry<String, Object> entry = iter.next();
            try {
                jo.put(entry.getKey(), entry.getValue());
            } catch (JSONException e) {
                e.printStackTrace();
                MyLog.e("JsonPut", " serializable ... " + map.toString());
            }
        }
        return jo.toString();

    }

    public static String getHexBinString(byte[] bs) {
        StringBuffer log = new StringBuffer();
        for (int i = 0; i < bs.length; i++) {
            log.append("0x" + String.format("%02X", (byte) bs[i]) + ",");
        }
        return log.toString();
    }

    /**
     * Map 转换为json
     *
     * @param map
     * @return
     */
    public static JSONObject getJsonObject(Map<String, Object> map) {
        JSONObject jo = new JSONObject();
        Iterator<Entry<String, Object>> iter = map.entrySet().iterator();
        while (iter.hasNext()) {
            Entry<String, Object> entry = iter.next();
            try {
                jo.put(entry.getKey(), entry.getValue());
            } catch (JSONException e) {
                e.printStackTrace();
                MyLog.e("JsonPut", "serializable..map =" + map.toString());
            }
        }
        return jo;

    }

    /**
     * 执行在主线程任务
     *
     * @param runnable
     */
    public static void postToMainThread(Runnable runnable) {
        mainHandler.post(runnable);
    }

    // /**
    // * 延迟执行 在主线程的任务
    // *
    // * @param runnable
    // * @param delayMillis
    // * 时间
    // */
    // public static void postToMainThread(Runnable runnable, long delayMillis)
    // {
    // mainHandler.postDelayed(runnable, delayMillis);
    // }

    public final static String MD5(String s) {
        char hexDigits[] = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
                'A', 'B', 'C', 'D', 'E', 'F'};
        try {
            byte[] btInput = s.getBytes();
            // 获得MD5摘要算法的 MessageDigest 对象
            MessageDigest mdInst = MessageDigest.getInstance("MD5");
            // 使用指定的字节更新摘要
            mdInst.update(btInput);
            // 获得密文
            byte[] md = mdInst.digest();
            // 把密文转换成十六进制的字符串形式
            int j = md.length;
            char str[] = new char[j * 2];
            int k = 0;
            for (int i = 0; i < j; i++) {
                byte byte0 = md[i];
                str[k++] = hexDigits[byte0 >>> 4 & 0xf];
                str[k++] = hexDigits[byte0 & 0xf];
            }
            return new String(str);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public final static byte[] MD5byte(String text) {
        // char hexDigits[] = { '0', '1', '2', '3', '4', '5', '6', '7', '8',
        // '9',
        // 'A', 'B', 'C', 'D', 'E', 'F' };
        try {
            byte[] btInput = text.getBytes();
            // 获得MD5摘要算法的 MessageDigest 对象
            MessageDigest mdInst = MessageDigest.getInstance("MD5");
            // 使用指定的字节更新摘要
            mdInst.update(btInput);
            // 获得密文
            byte[] md = mdInst.digest();
            // 把密文转换成十六进制的字符串形式
            // int j = md.length;
            // char str[] = new char[j * 2];
            // int k = 0;
            // for (int i = 0; i < j; i++) {
            // byte byte0 = md[i];
            // str[k++] = hexDigits[byte0 >>> 4 & 0xf];
            // str[k++] = hexDigits[byte0 & 0xf];
            // }
            return md;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }


    public final static byte[] MD5byte(int integer) {
        // char hexDigits[] = { '0', '1', '2', '3', '4', '5', '6', '7', '8',
        // '9',
        // 'A', 'B', 'C', 'D', 'E', 'F' };
        try {
            byte[] btInput = intToByteArray2(integer);
            // 获得MD5摘要算法的 MessageDigest 对象
            MessageDigest mdInst = MessageDigest.getInstance("MD5");
            // 使用指定的字节更新摘要
            mdInst.update(btInput);
            // 获得密文
            byte[] md = mdInst.digest();
            // 把密文转换成十六进制的字符串形式
            // int j = md.length;
            // char str[] = new char[j * 2];
            // int k = 0;
            // for (int i = 0; i < j; i++) {
            // byte byte0 = md[i];
            // str[k++] = hexDigits[byte0 >>> 4 & 0xf];
            // str[k++] = hexDigits[byte0 & 0xf];
            // }
            return md;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 把密钥加密
     *
     * @param password
     * @return
     */
    public static byte[] hashAuth(String password) {
        byte[] md5 = MD5byte(password);
        int len = md5.length;
        for (int i = 0; i < len; i++) {
            md5[i] = (byte) (md5[i] ^ 53);
        }
        return md5;
    }

    protected static void postToWorkerThread(Runnable runnable,
                                             Boolean postAtFrontOfQueue, long delayMillis) {

        if (postAtFrontOfQueue.booleanValue()) {
            workHandler.postAtFrontOfQueue(runnable);
            return;
        }

        if (delayMillis != 0L) {
            workHandler.postDelayed(runnable, delayMillis);
        } else {
            workHandler.post(runnable);
        }
    }

    /**
     * 执行在工作线程的任务
     *
     * @param runnable
     */
    public static void postToWorkerThread(Runnable runnable) {
        postToWorkerThread(runnable, Boolean.valueOf(false), 0L);
    }

    public static void postToWorkerThread(Runnable runnable, long delayMillis) {
        postToWorkerThread(runnable, Boolean.valueOf(false), delayMillis);
    }

    protected void postToWorkerThread(Runnable runnable,
                                      Boolean postAtFrontOfQueue) {
        postToWorkerThread(runnable, postAtFrontOfQueue, 0L);
    }

    /**
     * 根据byte获取头部类型
     *
     * @param byte0
     * @return
     */
    public static int getHeaderType(byte byte0) {
        int intValue = 0;
        intValue |= (byte0 >> 4) & 0x0F;
        return intValue;
    }

    /**
     * byte[] 转int 高位在前，低位在后
     *
     * @param src
     * @return
     */
    public static int bytesToInt2(byte[] src) {
        int value;
        value = (int) (((src[0] & 0xFF) << 24) | ((src[0 + 1] & 0xFF) << 16)
                | ((src[0 + 2] & 0xFF) << 8) | (src[0 + 3] & 0xFF));
        return value;
    }

    /**
     * 将16位的short转换成byte数组
     *
     * @param s short
     * @return byte[] 长度为2
     */
    public static byte[] shortToByteArray(short s) {
        byte[] targets = new byte[2];
        for (int i = 0; i < 2; i++) {
            int offset = (targets.length - 1 - i) * 8;
            targets[i] = (byte) ((s >>> offset) & 0xff);
        }
        return targets;
    }

    /**
     * 将32位整数转换成长度为4的byte数组
     *
     * @param s int
     * @return byte[]
     */
    public static byte[] intToByteArray(int i) {
        byte[] result = new byte[4];
        result[0] = (byte) ((i >> 24) & 0xFF);
        result[1] = (byte) ((i >> 16) & 0xFF);
        result[2] = (byte) ((i >> 8) & 0xFF);
        result[3] = (byte) (i & 0xFF);
        return result;
    }


    public static byte[] longToByteArray(long number) {
        long temp = number;
        byte[] b = new byte[8];
        for (int i = 0; i < b.length; i++) {
            b[i] = new Long(temp & 0xff).byteValue();// 将最低位保存在最低位
            temp = temp >> 8; // 向右移8位
        }
        return b;
    }


    public static byte[] intToByteArray2(int i) {
        byte[] result = new byte[4];
        result[3] = (byte) ((i >> 24) & 0xFF);
        result[2] = (byte) ((i >> 16) & 0xFF);
        result[1] = (byte) ((i >> 8) & 0xFF);
        result[0] = (byte) (i & 0xFF);
        return result;
    }

    /**
     * 把byte转化成 二进制.
     *
     * @param aByte
     * @return
     */
    public static String getBinString(byte aByte) {
        String out = "";
        int i = 0;
        for (i = 0; i < 8; i++) {
            int v = (aByte << i) & 0x80;
            v = (v >> 7) & 1;
            out += v;
        }
        return out;
    }

    // /**
    // * 把6位byte转化成 String 类型的mac
    // *
    // * @param mac
    // * @return
    // */
    // public static String bytesToMac(byte[] mac) {
    // String ret = String.format("%2X:%2X:%2X:%2X:%2X:%2X", mac[0], mac[1],
    // mac[2], mac[3], mac[4], mac[5]);
    // return ret;
    // }

    /**
     * 字符串mac地址转6个byte
     *
     * @param hexString
     * @return
     */
    public static byte[] MacToByteArray(String hexString) {
        if (hexString.isEmpty() || hexString.length() % 2 != 0)
            return null;
        hexString.replaceAll(":", "");
        hexString = hexString.toLowerCase();
        final byte[] byteArray = new byte[hexString.length() / 2];
        int k = 0;
        for (int i = 0; i < byteArray.length; i++) {
            // 因为是16进制，最多只会占用4位，转换成字节需要两个16进制的字符，高位在先
            byte high = (byte) (Character.digit(hexString.charAt(k), 16) & 0xff);
            byte low = (byte) (Character.digit(hexString.charAt(k + 1), 16) & 0xff);
            byteArray[i] = (byte) (high << 4 | low);
            k += 2;
        }
        return byteArray;
    }

    static private final int bitValue0 = 0x01; // 0000 0001
    static private final int bitValue1 = 0x02; // 0000 0010
    static private final int bitValue2 = 0x04; // 0000 0100
    static private final int bitValue3 = 0x08; // 0000 1000
    static private final int bitValue4 = 0x10; // 0001 0000
    static private final int bitValue5 = 0x20; // 0010 0000
    static private final int bitValue6 = 0x40; // 0100 0000
    static private final int bitValue7 = 0x80; // 1000 0000

    /**
     * 设置flags
     *
     * @param index 第几个bit，从零开始排
     * @param value byte值
     * @return
     */
    public static byte setByteBit(int index, byte value) {
        if (index > 7) {
            throw new IllegalAccessError("setByteBit error index>7!!! ");
        }
        byte ret = value;
        if (index == 0) {
            ret |= bitValue0;
        } else if (index == 1) {
            ret |= bitValue1;
        } else if (index == 2) {
            ret |= bitValue2;
        } else if (index == 3) {
            ret |= bitValue3;
        } else if (index == 4) {
            ret |= bitValue4;
        } else if (index == 5) {
            ret |= bitValue5;
        } else if (index == 6) {
            ret |= bitValue6;
        } else if (index == 7) {
            ret |= bitValue7;
        }
        return ret;
    }

    /**
     * buf转 String
     *
     * @param buf
     * @return
     */
    public static String buf2String(byte[] buf) {
        return new String(buf, Charset.forName(ENCODING));
    }

    /**
     * String 转 buf
     *
     * @param buf
     * @return
     */
    public static byte[] string2buf(String text) {

        return text.getBytes(Charset.forName(ENCODING));
    }

    /**
     * 截取 byte
     *
     * @param src 源数据
     * @param off 偏移量
     * @param len 长度
     * @return
     */
    public static byte[] subBytes(byte[] bytes, int offset, int len) {
        byte[] b = new byte[len - offset];
        System.arraycopy(bytes, offset, b, 0, len);
        return b;
    }

    // /**
    // * 读short类型 ，如果有符号，需要通过这方法来转换.
    // *
    // * @param buf
    // * @return
    // */
    // public static int readUnsignedShort(ReadBuffer buf) {
    // int ret = buf.readShort();
    // if (ret < 0) {
    // ret = 65536 + ret;
    // }
    // return ret;
    // }

    /**
     * 无符号的short
     *
     * @param s
     * @return
     */
    public static int UnsignedShort(int s) {
        if (s < 0) {
            s = 65536 + s;
        }
        return s;
    }

    /**
     * 转换 mac
     *
     * @param byteMac
     * @return
     */
    public static String mac2String(byte[] byteMac) {

        StringBuffer sb = new StringBuffer(byteMac.length);
        String sTemp;
        for (int i = 0; i < byteMac.length; i++) {
            sTemp = Integer.toHexString(0xFF & byteMac[i]);
            if (sTemp.length() < 2)
                sb.append(0);
            sb.append(sTemp.toUpperCase());
        }
        return sb.toString();

//        return String.format("%02X%02X%02X%02X%02X%02X", byteMac[0],
//                byteMac[1], byteMac[2], byteMac[3], byteMac[4], byteMac[5]);
    }

    /**
     * 新建个广播地址 255.
     *
     * @return
     */
    public static InetAddress newBroadcastInetAddress() {
        InetAddress address = null;
        try {
            //临时改为组播
            //address = InetAddress.getByName("239.5.9.87");
            address = InetAddress.getByName("255.255.255.255");
            // address =InetAddress.getByAddress(ipAddress)
            // WifiManager my_wifiManager = ((WifiManager) mContext
            // .getSystemService(Context.WIFI_SERVICE));
            // int ip = my_wifiManager.getDhcpInfo().ipAddress;
            // int ip = my_wifiManager.getDhcpInfo().netmask;

        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
        return address;
    }

    /**
     * ip转换成 udp地址
     *
     * @param ip
     * @return
     */
    public static InetAddress Ip2InetAddress(String ip) {
        InetAddress address = null;
        try {
            address = InetAddress.getByName(ip);
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
        return address;
    }

    /**
     * 协议头
     *
     * @param messageType
     * @param response
     * @return
     */
    public static byte makeProtcol(int messageType, int response) {
        byte resp = 0;
        resp = (byte) (messageType << 4);
        resp |= (byte) ((response << 3) & 0x8);
        resp |= XlinkProperty.VERSION;

        return resp;

    }

    /**
     * 读取 flags 里的小bit
     *
     * @param anByte
     * @param index
     * @return
     */
    public static boolean readFlagsBit(byte anByte, int index) {
        if (index > 7) {
            throw new IllegalAccessError("readFlagsBit error index>7!!! ");
        }
        int temp = anByte << (7 - index);
        temp = temp >> 7;
        temp &= 0x01;
        return temp == 1; // 如果bit有值，则为true
        // if () {
        // return true;
        // }
        // // if((anByte & (01<<index)) !=0){
        // // return true;
        // // }
        // return false;
    }

    /**
     * int转4位byte
     *
     * @param v
     * @param buf
     * @return
     */
    public static byte[] intToBytes(int v, byte[] buf) {

        buf[3] = (byte) (v & 0x000000FF);
        buf[2] = (byte) ((v & 0x0000FF00) >> 8);
        buf[1] = (byte) ((v & 0x00FF0000) >> 16);
        buf[0] = (byte) ((v & 0xFF000000) >> 24);
        return buf;
    }

    /**
     * 4位byte转int
     *
     * @param bytes
     * @return
     */
    public static int bytesToInt(byte[] bytes) {
        int length = 4;
        int intValue = 0;
        for (int i = length - 1; i >= 0; i--) {
            int offset = i * 8; // 24, 16, 8
            intValue |= (bytes[i] & 0xFF) << offset;
        }
        return intValue;
    }

    /**
     * 将byte[2]转换成short
     *
     * @param b
     * @return
     */
    public static short byte2Short(byte[] b) {
        return (short) (((b[0] & 0xff) << 8) | (b[1] & 0xff));
    }

    /**
     * 将byte[2]转换成short
     *
     * @param b
     * @param offset
     * @return
     */
    public static short byte2Short(byte[] b, int offset) {
        return (short) (((b[offset] & 0xff) << 8) | (b[offset + 1] & 0xff));
    }

    private static int pid = 0;

    /**
     * 获取随机 message id
     *
     * @return
     */
    public static int getPacketid() {
        if (pid == 0 || pid > 64000) {
            pid = getRandomPid();
        }
        return pid++;
    }

    /**
     * 获取随机数(message id用)ֵ
     *
     * @return
     */
    private static int getRandomPid() {
        int max = 64000;
        int min = 1000;
        Random random = new Random();
        int s = random.nextInt(max) % (max - min + 1) + min;
        return s;
    }

    public static ArrayList<InetAddress> getIpList() {
        ArrayList<String> ipList = new ArrayList<String>();
        String localIpAddress = getLocAddress();
        if (localIpAddress != null && localIpAddress.lastIndexOf(".") > 0) {
            // int last_ip = Integer.valueOf(localIpAddress
            // .substring(localIpAddress.lastIndexOf(".") + 1));
            String Por_Ip = localIpAddress.substring(0,
                    localIpAddress.lastIndexOf(".") + 1);
            int IP_temp = 1;
            // for (int i = last_ip - 1; i > 0; i--) {
            // ipList.add(Por_Ip + i);
            // }
            while (++IP_temp < 256) {
                ipList.add(Por_Ip + IP_temp);
            }
        }
        ArrayList<InetAddress> inenAdd = new ArrayList<InetAddress>();
        for (String ip : ipList) {
            inenAdd.add(XTUtils.Ip2InetAddress(ip));
        }
        return inenAdd;
    }

    public static Map<String, String> Get_IPMap(String localIpAddress) {
        Map<String, String> ip_adress = new HashMap<String, String>();
        if (localIpAddress.lastIndexOf(".") <= 0) {
            return null;
        }
        int last_ip = Integer.valueOf(localIpAddress.substring(localIpAddress
                .lastIndexOf(".") + 1));
        String Por_Ip = localIpAddress.substring(0,
                localIpAddress.lastIndexOf(".") + 1);
        int IP_temp = last_ip;
        int temp = 0;
        for (int i = last_ip - 1; i > 0; i--) {
            ip_adress.put(String.valueOf(++temp), Por_Ip + i);
            if (++IP_temp < 256) {
                ip_adress.put(String.valueOf(++temp), Por_Ip + IP_temp);
            }
        }
        while (++IP_temp < 256) {
            ip_adress.put(String.valueOf(++temp), Por_Ip + IP_temp);
        }
        // ���Լ���ip����
        ip_adress.put("0", "127.0.0.1");
        return ip_adress;
    }

    private static String intToIp(int i) {

        return (i & 0xFF) + "." + ((i >> 8) & 0xFF) + "." + ((i >> 16) & 0xFF)
                + "." + (i >> 24 & 0xFF);
    }

    // ��ȡ����ip��ַ
    public static String getLocAddress() {
        // 获取wifi服务
        WifiManager wifiManager = (WifiManager) XTUtils.mContext
                .getSystemService(Context.WIFI_SERVICE);
        // 判断wifi是否开启
        if (!wifiManager.isWifiEnabled()) {
            return null;
        }
        WifiInfo wifiInfo = wifiManager.getConnectionInfo();
        int ipAddress = wifiInfo.getIpAddress();
        String ip = intToIp(ipAddress);
        return ip;
    }

    // 判断当前是否使用的是 WIFI网络
    public static boolean isWifiActive() {
        ConnectivityManager connectivity = (ConnectivityManager) XTUtils.mContext
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo[] info;
        if (connectivity != null) {
            info = connectivity.getAllNetworkInfo();
            if (info != null) {
                for (int i = 0; i < info.length; i++) {
                    if (info[i].getTypeName().equals("WIFI")
                            && info[i].isConnected()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }


    //=========================================================
    public static short bytesToShort(byte[] s) {
        short n = 0;
        for (int i = 0; i < (s.length < 2 ? s.length : 2); i++) {
            n <<= 8;
            n |= s[i] & 0xff;
        }
        return n;
    }

    public static int bytesToInt3(byte[] s) {
        int n = 0;
        for (int i = 0; i < (s.length < 4 ? s.length : 4); i++) {
            n <<= 8;
            n |= s[i] & 0xff;
        }
        return n;
    }

    public static long bytesToLong(byte[] s) {
        long n = 0;
        for (int i = 0; i < (s.length < 8 ? s.length : 8); i++) {
            n <<= 8;
            n |= s[i] & 0xff;
        }
        return n;
    }

    /**
     * 浮点转换为字节
     *
     * @param f
     * @return
     */
    public static byte[] floatToBytes(float f) {

        // 把float转换为byte[]
        int fbit = Float.floatToIntBits(f);

        byte[] b = new byte[4];
        for (int i = 0; i < 4; i++) {
            b[i] = (byte) (fbit >> (24 - i * 8));
        }

        // 翻转数组
        int len = b.length;
        // 建立一个与源数组元素类型相同的数组
        byte[] dest = new byte[len];
        // 为了防止修改源数组，将源数组拷贝一份副本
        System.arraycopy(b, 0, dest, 0, len);
        byte temp;
        // 将顺位第i个与倒数第i个交换
        for (int i = 0; i < len / 2; ++i) {
            temp = dest[i];
            dest[i] = dest[len - i - 1];
            dest[len - i - 1] = temp;
        }

        return dest;

    }

    /**
     * 字节转换为浮点
     *
     * @param b 字节（至少4个字节）
     * @return
     */
    public static float byteToFloat(byte[] b) {
        int index = 0;
        int l;
        l = b[index + 0];
        l &= 0xff;
        l |= ((long) b[index + 1] << 8);
        l &= 0xffff;
        l |= ((long) b[index + 2] << 16);
        l &= 0xffffff;
        l |= ((long) b[index + 3] << 24);
        return Float.intBitsToFloat(l);
    }

    public static boolean isBackground(Context context) {
        ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningAppProcessInfo> appProcesses = activityManager.getRunningAppProcesses();
        for (ActivityManager.RunningAppProcessInfo appProcess : appProcesses) {
            if (appProcess.processName.equals(context.getPackageName())) {
                if (appProcess.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_BACKGROUND) {
                    Log.i("后台", appProcess.processName);
                    return true;
                } else {
                    Log.i("前台", appProcess.processName);
                    return false;
                }
            }
        }
        return false;
    }

    public static int generateJobId() {
        return jobId++;
    }
}
