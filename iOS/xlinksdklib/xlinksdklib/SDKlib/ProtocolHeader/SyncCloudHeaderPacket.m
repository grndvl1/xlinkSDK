//
//  SyncHeaderPacket.m
//  XLinkSdk
//
//  Created by xtmac02 on 14/12/29.
//  Copyright (c) 2014年 xtmac02. All rights reserved.
//

#import "SyncCloudHeaderPacket.h"
#import "DataPointEntity.h"

#define PACKETSIZE  7

/*
 *@discussion
 *  同步包头
 */
@implementation SyncCloudHeaderPacket

-(id)initWithData:(NSData *)data{
    if (self = [super init]) {
        
        [data getBytes:&_deviceID range:NSMakeRange(0, 4)];
        _deviceID = htonl(_deviceID);
        
        [data getBytes:&_msgID range:NSMakeRange(4, 2)];
        _msgID = htons(_msgID);
        
        [data getBytes:&_flag range:NSMakeRange(6, 1)];
        
        NSUInteger offset = 7;
        
        if (_flag & 0b00000001) {
            NSUInteger len;
            [data getBytes:&len range:NSMakeRange(offset, 2)];
            len = htons(len);
            offset+=2;
            
            _name = [[NSString alloc] initWithData:[data subdataWithRange:NSMakeRange(offset, len)] encoding:NSUTF8StringEncoding];
            offset+=len;
        }
        
        if (_flag & 0b00000110) {
            _dataPoint = [data subdataWithRange:NSMakeRange(offset, data.length - offset)];
        }
        
    }
    
    return self;
}

-(NSArray<DataPointEntity *> *)getDataPointArr{
    if (!_dataPoint.length) {
        return nil;
    }
    NSMutableArray *dataPoint = [NSMutableArray array];
    NSData *dataPointData = _dataPoint;
    while (dataPointData.length) {
        
        if (dataPointData.length < 3) {
            NSLog(@"DataPoint数据解析错误");
            break;
        }
        
        DataPointEntity *dataPointEntity = [[DataPointEntity alloc] init];
        uint8_t  index;
        uint16_t temp;
        uint8_t  type;
        uint16_t len;
        [dataPointData getBytes:&index range:NSMakeRange(0, 1)];
        [dataPointData getBytes:&temp range:NSMakeRange(1, 2)];
        temp = htons(temp);
        type = temp >> 12 & 0b1111;
        len = temp & 0b0000111111111111;
        
        if (dataPointData.length < 3 + len) {
            NSLog(@"DataPoint数据解析错误");
            break;
        }
        
        dataPointEntity.index = index;
        dataPointEntity.type = [self getSevTypeFromDevType:type];
        dataPointEntity.len = len;
        [dataPointEntity setValueData:[dataPointData subdataWithRange:NSMakeRange(3, len)]];
        [dataPoint addObject:dataPointEntity];
        dataPointData = [dataPointData subdataWithRange:NSMakeRange(3 + len, dataPointData.length - 3 - len)];
    }
    return [NSArray arrayWithArray:dataPoint];
    
}

-(UInt8)getSevTypeFromDevType:(UInt8)type{
    UInt8 t = 0;
    if (type == 0) {
        t = 2;
    }else if (type == 1){
        t = 3;
    }else if (type == 2){
        t = 8;
    }else if (type == 3){
        t = 4;
    }else if (type == 4){
        t = 9;
    }else if (type == 5){
        //int64
    }else if (type == 6){
        //uint64
    }else if (type == 7){
        t = 5;
    }else if (type == 8){
        //double
    }else if (type == 9){
        t = 6;
    }else if (type == 10){
        t = 7;
    }
    return t;
}

@end
