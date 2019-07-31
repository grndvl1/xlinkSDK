package io.xlink.wifi.sdk.encoder;

import java.util.HashMap;

import io.xlink.wifi.sdk.XDevice;

public class Packet {
    //
    private final static HashMap<String, SendTask> tasks = new HashMap<String, SendTask>();

    public static void removeTask(String key) {
        tasks.remove(key);
    }

    public static void put(String key, SendTask task) {
        tasks.put(key, task);
    }

    public static SendTask getTask(String key) {
        return tasks.get(key);
    }

    public static void put(int key, SendTask task) {
        tasks.put(key + "", task);
    }

    public static void removeTask(int key) {
        tasks.remove(key + "");
    }

    public static SendTask getTask(int key) {
        return tasks.get(key + "");
    }

    public static Packet Instance(int code) {
        return new Packet(code);
    }

    public Packet(int code) {
        this.code = code;
    }

    public XDevice device;
    public int code;
    public int messageId;

}
