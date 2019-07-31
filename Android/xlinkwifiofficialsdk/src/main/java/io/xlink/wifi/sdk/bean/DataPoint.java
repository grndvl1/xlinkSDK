package io.xlink.wifi.sdk.bean;

import java.io.Serializable;

import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.buffer.WriteBuffer;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 设备数据端点
 *
 * @author Liuxy
 * @2015年1月23日上午11:51:05 </br>
 * @explain
 */
public class DataPoint implements Serializable {


//    public enum DataPointType {
//        BYTE(0),
//        SHORT(1),
//        USHORT(2),
//        INT(3),
//        UINT(4),
//        LONG(5),
//        ULONG(6),
//        FLOAT(7),
//        DOUBLE(8),
//        STRING(9);
//
//        private int value;
//
//        DataPointType(Integer value) {
//            this.value = value;
//        }
//
//        public int getValue() {
//            return value;
//        }
//
//        DataPointType(int value) {
//            this.value = value;
//        }
//    }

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

    private static final long serialVersionUID = 1L;
    private int index;
    private Object value;
    private int type;

    private int min;
    private int max;
    private String symbol;
    private String description;
    private String name;

    @Override
    public String toString() {
        if (type == 7) {
            return "index :" + index + " type:" + type + " value:" + getHexBinString((byte[]) value);
        } else {
            return "index :" + index + " type:" + type + " value:" + value;
        }
    }


    private DataPoint() {

    }

    /**
     * @param index 索引
     * @param type  索引值类型
     */
    public DataPoint(int index, int type) {
        this.index = index;
        this.type = type;

        switch (type) {
            case XlinkCode.DP_TYPE_BOOL:
                value = false;
                break;
            case XlinkCode.DP_TYPE_BYTE:
                value = (byte) 0;
                break;
            case XlinkCode.DP_TYPE_SHORT:
                value = (short) 0;
                break;
            case XlinkCode.DP_TYPE_INT:
                value = (int) 0;
                break;
            case XlinkCode.DP_TYPE_FLOAT:
                value = (float) 0.0f;
                break;
            case XlinkCode.DP_TYPE_STRING:
                value = "";
                break;
            case XlinkCode.DP_TYPE_BYTEARRAY://初始化默认值为长度为1的字节数组
                byte[] defaultBytes = new byte[1];
                defaultBytes[0] = 0;
                value = defaultBytes;
                break;
        }
    }

    /**
     * 获取该端点值 index(索引)
     *
     * @return
     */
    public int getIndex() {
        return index;
    }


    public Object getValue() {
        return value;
    }

    public Object getValueOfUnsigned() {
        switch (type) {
            case XlinkCode.DP_TYPE_BOOL:
                return value;
            case XlinkCode.DP_TYPE_BYTE:
                return ((Byte) value) & 0xff;
            case XlinkCode.DP_TYPE_SHORT:
                return ((Short) value) & 0xffff;
            case XlinkCode.DP_TYPE_INT:
                return ((Integer) value) & 0xffffffff;
            case XlinkCode.DP_TYPE_FLOAT:
                return value;
            case XlinkCode.DP_TYPE_STRING:
                return value;
            case XlinkCode.DP_TYPE_BYTEARRAY:
                return value;
        }
        return null;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public int getMax() {
        return max;
    }

    public void setMax(int max) {
        this.max = max;
    }

    public int getMin() {
        return min;
    }

    public void setMin(int min) {
        this.min = min;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public static long getSerialVersionUID() {
        return serialVersionUID;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public void setType(int type) {
        this.type = type;
    }


    /**
     * 获取该数据端点类型.
     *
     * @return
     */
    public int getType() {
        return type;
    }

//    /**
//     * 设置数据端点值
//     *
//     * @param value 数据端点值
//     */
//    public void setValue(Object value) {
//        switch (type) {
//            case XlinkCode.DP_TYPE_BYTE:
//                if (value instanceof Byte) {
//                    this.value = value;
//                } else if (value instanceof Integer) {
//                    this.value = ((Integer) value).byteValue();
//                } else if (value instanceof Integer) {
//                    this.value = ((Short) value).byteValue();
//                }
//                break;
//            case XlinkCode.DP_TYPE_SHORT:
//            case XlinkCode.DP_TYPE_USHORT:
//                if ((value instanceof Short) || (value instanceof Integer)) {
//                    this.value = value;
//                }
//                break;
//            case XlinkCode.DP_TYPE_INT:
//            case XlinkCode.DP_TYPE_UINT:
//                if (value instanceof Integer) {
//                    this.value = value;
//                }
//                break;
//            case XlinkCode.DP_TYPE_LONG:
//            case XlinkCode.DP_TYPE_ULONG:
//                if ((value instanceof Long) || (value instanceof Integer)) {
//                    this.value = value;
//                }
//                break;
//            case XlinkCode.DP_TYPE_FLOAT:
//                if (value instanceof Float) {
//                    this.value = value;
//                }
//                break;
//            case XlinkCode.DP_TYPE_DOUBLE:
//                if (value instanceof Double) {
//                    this.value = value;
//                }
//                break;
//            case XlinkCode.DP_TYPE_STRING:
//                if (value instanceof String) {
//
//                    this.value = value;
//                }
//                break;
//        }
//    }

    public static DataPoint parseDataPoint(int index, int type, byte[] data) {
        DataPoint dataPoint = new DataPoint(index, type);
        switch (type) {
            case XlinkCode.DP_TYPE_BOOL:
                dataPoint.setValueOfBool(data[0] == 0x00 ? false : true);
                break;
            case XlinkCode.DP_TYPE_BYTE:
                dataPoint.setValueOfByte(data[0]);
                break;
            case XlinkCode.DP_TYPE_SHORT:
                dataPoint.setValueOfShort(XTUtils.bytesToShort(data));
                break;
            case XlinkCode.DP_TYPE_INT:
                dataPoint.setValueOfInt(XTUtils.bytesToInt3(data));
                break;
            case XlinkCode.DP_TYPE_FLOAT:
                dataPoint.setValueOfFloat(XTUtils.byteToFloat(data));
                break;
            case XlinkCode.DP_TYPE_STRING:
                dataPoint.setValueOfString(new String(data));
                break;
            case XlinkCode.DP_TYPE_BYTEARRAY:
                dataPoint.setValueOfByteArray(data);
        }
        return dataPoint;
    }


    public byte[] getByteValue() {
        WriteBuffer writeBuffer = new WriteBuffer(1000);
        writeBuffer.writeByte(index);

        short flag = 0;
        switch (type) {
            case XlinkCode.DP_TYPE_BOOL:
                if (value instanceof Boolean) {
                    flag = 0;
                    flag = (short) ((flag << 12) + 1);
                    writeBuffer.writeShort(flag);
                    writeBuffer.writeByte((Boolean) value ? 0x01 : 0x00);
                }
                break;
            case XlinkCode.DP_TYPE_BYTE:
                if (value instanceof Byte) {
                    flag = 0;
                    flag = (short) ((flag << 12) + 1);
                    writeBuffer.writeShort(flag);
                    writeBuffer.writeByte((Byte) value);
                }
                break;
            case XlinkCode.DP_TYPE_SHORT:
                if (value instanceof Short) {
                    flag = 2;
                    flag = (short) ((flag << 12) + 2);
                    writeBuffer.writeShort(flag);
                    writeBuffer.writeShort((Short) value);
                }
                break;
            case XlinkCode.DP_TYPE_INT:
                if (value instanceof Integer) {
                    flag = 4;
                    flag = (short) ((flag << 12) + 4);
                    writeBuffer.writeShort(flag);
                    writeBuffer.writeInt((Integer) value);
                }
                break;
            case XlinkCode.DP_TYPE_FLOAT:
                if (value instanceof Float) {
                    flag = 7;
                    flag = (short) ((flag << 12) + 4);
                    writeBuffer.writeShort(flag);
                    writeBuffer.writeFloat((Float) value);
                }
                break;
            case XlinkCode.DP_TYPE_STRING:
                if (value instanceof String) {
                    flag = 9;
                    flag = (short) ((flag << 12) + ((String) value).getBytes().length);
                    writeBuffer.writeShort(flag);
                    writeBuffer.writeBytes(((String) value).getBytes());
                }
                break;
            case XlinkCode.DP_TYPE_BYTEARRAY://新增字节数组类型
                if (value instanceof byte[]) {
                    flag = 0x0A;
                    flag = (short) ((flag << 12) + ((byte[]) value).length);
                    writeBuffer.writeShort(flag);
                    writeBuffer.writeBytes((byte[]) value);
                }
                break;
        }

        byte[] data = new byte[writeBuffer.getIndex()];
        System.arraycopy(writeBuffer.array(), 0, data, 0, writeBuffer.getIndex());
        return data;
    }


    public void setValueOfByte(byte data) {
        if (type == XlinkCode.DP_TYPE_BYTE) {
            value = data;
        }
    }

    public void setValueOfBool(boolean data) {
        if (type == XlinkCode.DP_TYPE_BOOL) {
            value = data;
        }
    }

    public void setValueOfShort(short data) {
        if (type == XlinkCode.DP_TYPE_SHORT) {
            value = data;
        }
    }

    public void setValueOfInt(int data) {
        if (type == XlinkCode.DP_TYPE_INT) {
            value = data;
        }
    }

    public void setValueOfFloat(float data) {
        if (type == XlinkCode.DP_TYPE_FLOAT) {
            value = data;
        }
    }

    public void setValueOfString(String data) {
        if (type == XlinkCode.DP_TYPE_STRING) {
            value = data;
        }
    }

    public void setValueOfByteArray(byte[] bytes) {
        if (type == XlinkCode.DP_TYPE_BYTEARRAY) {
            value = bytes;
        }
    }

    public void setValue(Object object) {
        switch (type) {
            case XlinkCode.DP_TYPE_BOOL:
                if (object instanceof Boolean) {
                    setValueOfBool((Boolean) object);
                }
                if (object instanceof Byte) {
                    setValueOfBool((Byte) object != 0x00);
                }
                break;
            case XlinkCode.DP_TYPE_BYTE:
                if (object instanceof Byte) {
                    setValueOfByte((Byte) object);
                }
                break;
            case XlinkCode.DP_TYPE_SHORT:
                if (object instanceof Short) {
                    setValueOfShort((Short) object);
                }
                break;
            case XlinkCode.DP_TYPE_INT:
                if (object instanceof Integer) {
                    setValueOfInt((Integer) object);
                }
                break;
            case XlinkCode.DP_TYPE_FLOAT:
                if (object instanceof Float) {
                    setValueOfFloat((Float) object);
                }
                break;
            case XlinkCode.DP_TYPE_STRING:
                if (object instanceof String) {
                    setValueOfString((String) object);
                }
                break;
            case XlinkCode.DP_TYPE_BYTEARRAY:
                if (object instanceof byte[]) {
                    setValueOfByteArray((byte[]) object);
                }
                break;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        DataPoint dataPoint = (DataPoint) o;

        return index == dataPoint.index;

    }

    public static String getHexBinString(byte[] bs) {
        StringBuffer log = new StringBuffer();
        for (int i = 0; i < bs.length; i++) {
            log.append(String.format("%02X", (byte) bs[i]) + " ");
        }
        return log.toString();
    }

}
