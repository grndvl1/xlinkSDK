package io.xlink.wifi.sdk.bean;

import java.io.Serializable;
import java.util.Arrays;

/**
 * Created by MYFLY on 2016/1/21.
 */

/**
 * notyfyFlags:
 *  bit0:来自server的事件
 *  bit1:来自其他device的事件
 *  bit2:来自其他APP的事件
 *  bit3:收到事件后要不要应答, 默认都不需要应答
 *  bit4-7:预留 Reserved
 * formId :发送者ID 如果是服务端发送的消息, id为0
 * messageType:
 *  1:设备端点变化发送的通知JSON{”index" : 0,”value" : 100,“msg”: 管理台设置的报警内容}
 *  2:设备端点变化引起的警报JSON{"index" : 0,"value" : 100,“msg”: 管理台设置的报警内容}
 *  3:设备管理员推送的分享消息JSON{“device_id” : 123457,”invite_code” : 12345,“type”:0/1/2/3}type:0 分享请求;1 接受分享;2 拒绝分享;3 分享被取消
 *  4:厂商推送的消息广播 JSON{"msg_type": "txt","action_type": "url/command","url": "http://xxxx.xxx.xxx","command": "xxxx","title": "xxxx","content": "xxxxx"}
 *  参数：msg_type：消息类型，暂时只有txtaction_type：url/command
 *  url: 打开链接  command：用户自定义动作  url：如果action_type是url时的参数  command：如果action_type是command时的参数； title：消息标题，UTF-8content：消息内容，UTF-8
 *  5:设备属性变化通知JSON{"device_id" : 123456789,"type" : "info/prop"}type:info 设备基本属性变化 prop 设备扩展属性变化
 *  6:用户和设备订阅关系发生变化通知JSON{"device_id" : 123456789,"sub" : 0/1}sub：0 订阅关系取消 1 订阅关系建立
 *  7:设备在线状态变化引发的通知 JSON{"device_id" : 123456789,"state" : 0 / 1}state: 0 离线 1 上线
 *  8:设备在线状态变化引发的告警 JSON{"device_id" : 123456789,"state" : 0 / 1}state:0 离线 1 上线
 */
public class EventNotify implements Serializable {
    public byte notyfyFlags;
    public int formId;
    public int messageId;
    public int messageType;
    public byte[] notifyData;

    @Override
    public String toString() {
        return "EventNotify{" +
                "notyfyFlags=" + notyfyFlags +
                ", formId=" + formId +
                ", messageId=" + messageId +
                ", messageType=" + messageType +
                ", notifyData=" + Arrays.toString(notifyData) +
                '}';
    }
}
