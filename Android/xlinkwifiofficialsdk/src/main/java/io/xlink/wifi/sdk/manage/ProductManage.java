package io.xlink.wifi.sdk.manage;

import android.util.SparseArray;

import java.util.HashMap;

import io.xlink.wifi.sdk.bean.DataPoint;

/**
 * 管理数据模版
 *
 * @author Liuxy
 * @2015年5月6日上午10:37:48 </br>
 * @explain
 */
public class ProductManage {
    private static ProductManage instance;

    public static ProductManage getInstance() {
        if (instance == null) {
            instance = new ProductManage();
        }
        return instance;
    }

    /*
     * 通过产品ID来存储的数据模版
     */
    private static HashMap<String, SparseArray<DataPoint>> pointMap = new HashMap<String, SparseArray<DataPoint>>();

    /*-------------------------数据模版模块---------------------------------  */
    public void addPoint(String productID, SparseArray<DataPoint> points) {
        pointMap.put(productID, points);
    }

    /**
     * 判断该数据模版是否是null的
     *
     * @param productId
     * @return
     */
    public boolean isNull(String productId) {
        return pointMap.get(productId) == null;
    }

    /**
     * 获取该数据端点flags的大小 从1开始
     *
     * @return
     */
    public int getFlagsPointSize(String productId) {
        SparseArray<DataPoint> points = pointMap.get(productId);
        int byteSize;
        if (points == null || points.size() == 0) {
            return 0;
        }
        int size = points.size();
        if (size <= 8) {
            byteSize = 1;
        } else {
            if (size % 8 == 0) {
                byteSize = size / 8;
            } else {
                byteSize = (size / 8) + 1;
            }
        }
        return byteSize;
    }

    public SparseArray<DataPoint> getPoint(String productID) {
        SparseArray<DataPoint> point = pointMap.get(productID);
        if (point == null) {
            return null;
        }
        return point.clone(); // 复制一份给设备用，确保每个设备的数据模版是不同的内存地址
    }

//    public DataPoint verifyDataPoint(XDevice device, int key, Object value) {
//        SparseArray<DataPoint> points = pointMap.get(device.getProductId());
//        if (points != null) {
//            DataPoint point = points.get(key);
//            if (point != null) {
//                return PacketEncoder.ob2value(value, point);
//            }
//        }
//        return null;
//    }

    public void removePoint(String productID) {
        pointMap.remove(productID);
    }

    public void updataPoint(String productID, SparseArray<DataPoint> points) {
        removePoint(productID);
        addPoint(productID, points);
    }

}
