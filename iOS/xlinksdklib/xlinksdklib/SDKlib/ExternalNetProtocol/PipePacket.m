//
//  PipePacket.m
//  XLinkSdk
//
//  Created by xtmac02 on 15/1/6.
//  Copyright (c) 2015年 xtmac02. All rights reserved.
//

#import "PipePacket.h"

@implementation PipePacket

-(instancetype)initWithDeviceID:(UInt32)deviceID withMessageID:(UInt16)msgID withFlag:(UInt8)flag withSendData:(NSData *)sendData{
    if (self = [super init]) {
        _deviceID = deviceID;
        _msgID = msgID;
        _flag = flag;
        _sendData = sendData;
    }
    return self;
}

-(instancetype)initWithData:(NSData *)data{
    if (self = [super init]) {
        [data getBytes:&_deviceID range:NSMakeRange(0, 4)];
        _deviceID = htonl(_deviceID);
        
        [data getBytes:&_msgID range:NSMakeRange(4, 2)];
        _msgID = htons(_msgID);
        
        [data getBytes:&_flag range:NSMakeRange(6, 1)];
        
        _sendData = [data subdataWithRange:NSMakeRange(7, data.length - 7)];
    }
    return self;
}

-(NSData *)getPacketData{
    NSMutableData *data = [NSMutableData data];
    
    UInt32 deviceID = htonl(_deviceID);
    [data appendBytes:&deviceID length:4];
    
    UInt16 msgID = htons(_msgID);
    [data appendBytes:&msgID length:2];
    
    [data appendBytes:&_flag length:1];
    [data appendData:_sendData];
    
    return [NSData dataWithData:data];
}

@end
