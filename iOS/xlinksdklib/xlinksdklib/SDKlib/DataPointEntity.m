//
//  DataPointEntity.m
//  xlinksdklib
//
//  Created by 黄 庆超 on 16/7/5.
//  Copyright © 2016年 xtmac02. All rights reserved.
//

#import "DataPointEntity.h"

@implementation DataPointEntity{
    UInt8   _t;
}

/*
 1	布尔类型
 2	单字节(无符号)
 3	16位短整型（有符号）
 4	32位整型（有符号）
 5	浮点
 6	字符串
 7	字节数组
 8	16位短整型（无符号）
 9	32位整型（无符号
 */

-(void)setType:(uint8_t)type{
    _type = type;
    if (type == 1) {
        _t = 0;
    }else if (type == 2) {
        _t = 0;
    }else if (type == 3) {
        _t = 1;
    }else if (type == 4) {
        _t = 3;
    }else if (type == 5) {
        _t = 7;
    }else if (type == 6) {
        _t = 9;
    }else if (type == 7) {
        _t = 10;
    }else if (type == 8) {
        _t = 2;
    }else if (type == 9) {
        _t = 4;
    }
}

-(void)setValueData:(NSData *)data{
    if (_t == 0) {
        Byte temp = 0;
        [data getBytes:&temp length:1];
        _value = @(temp);
    }else if (_t == 1){
        int16_t temp = 0;
        [data getBytes:&temp length:2];
        _value = @(htons(temp));
    }else if (_t == 2){
        uint16_t temp = 0;
        [data getBytes:&temp length:2];
        _value = @(htons(temp));
    }else if (_t == 3){
        int32_t temp = 0;
        [data getBytes:&temp length:4];
        _value = @(htonl(temp));
    }else if (_t == 4){
        uint32_t temp = 0;
        [data getBytes:&temp length:4];
        _value = @(htonl(temp));
    }else if (_t == 5){
        int64_t temp = 0;
        [data getBytes:&temp length:8];
        _value = @(htonl(temp));
    }else if (_t == 6){
        uint64_t temp = 0;
        [data getBytes:&temp length:8];
        _value = @(htonl(temp));
    }else if (_t == 7){
        float temp = 0.0;
        [data getBytes:&temp length:4];
        _value = @(htons(temp));
    }else if (_t == 8){
        //Double 未实现
    }else if (_t == 9){
        if (data.length) {
            _value = [NSString stringWithUTF8String:data.bytes];
        }else{
            _value = @"";
        }
    }else if (_t == 10){
        _value = data;
    }
}

-(NSData *)getDataPointData{
    NSMutableData *data = [NSMutableData data];
    [data appendBytes:&_index length:1];
    uint16_t temp = htons(_t << 12 | _len);
    [data appendBytes:&temp length:2];
    if (_t == 0) {
        //Byte | Bool
        uint8_t value = [_value unsignedCharValue];
        [data appendBytes:&value length:1];
    }else if (_t == 1){
        //int16
        int16_t value = htons([_value shortValue]);
        [data appendBytes:&value length:2];
    }else if (_t == 2){
        //uint16
        uint16_t value = htons([_value unsignedShortValue]);
        [data appendBytes:&value length:2];
    }else if (_t == 3){
        //int32
        int32_t value = htonl([_value intValue]);
        [data appendBytes:&value length:4];
    }else if (_t == 4){
        //uint32
        uint32_t value = htonl([_value unsignedIntegerValue]);
        [data appendBytes:&value length:4];
    }else if (_t == 5){
        //int64
        int64_t value = htonll([_value longLongValue]);
        [data appendBytes:&value length:8];
    }else if (_t == 6){
        //uint64
        uint64_t value = htonll([_value unsignedLongLongValue]);
        [data appendBytes:&value length:8];
    }else if (_t == 7){
        //Float 未实现
    }else if (_t == 8){
        //Double 未实现
    }else if (_t == 9){
        //String
        [data appendBytes:[_value UTF8String] length:_len];
    }else if (_t == 10){
        [data appendData:_value];
    }
    return [NSData dataWithData:data];
}

@end
