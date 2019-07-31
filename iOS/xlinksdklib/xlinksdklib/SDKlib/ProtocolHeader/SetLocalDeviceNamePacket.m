//
//  SetLocalDeviceNamePacket.m
//  xlinksdklib
//
//  Created by 黄 庆超 on 2016/11/20.
//  Copyright © 2016年 xtmac02. All rights reserved.
//

#import "SetLocalDeviceNamePacket.h"

@implementation SetLocalDeviceNamePacket

-(instancetype)initWithSessionID:(uint16_t)sessionID withName:(NSString *)name withMessageID:(uint16_t)msgID{
    if (self = [super init]) {
        _sessionID = sessionID;
        _name = name;
        _msgID = msgID;
    }
    return self;
}

-(NSData *)getPacketData{
    NSMutableData *data = [NSMutableData data];
    
    uint16_t sessionID = htons(_sessionID);
    [data appendBytes:&sessionID length:2];
    
    uint16_t msgID = htons(_msgID);
    [data appendBytes:&msgID length:2];
    
    uint8_t flag = 0b00000001;
    [data appendBytes:&flag length:1];
    
    [data appendData:[_name dataUsingEncoding:NSUTF8StringEncoding]];
    
    return [NSData dataWithData:data];
}

@end
