//
//  ProbeHeaderPacket.m
//  XLinkSdk
//
//  Created by xtmac02 on 14/12/29.
//  Copyright (c) 2014年 xtmac02. All rights reserved.
//

#import "ProbeHeaderPacket.h"

@implementation ProbeHeaderPacket

-(instancetype)initWithSessionID:(int16_t)sid withFlag:(UInt8)flag{
    if (self = [super init]) {
        _sessionID = sid;
        _flag = flag;
    }
    return self;
}

-(NSData *)getPacketData{
    NSMutableData *data = [NSMutableData data];
    
    int16_t sid = htons(_sessionID);
    [data appendBytes:&sid length:2];
    [data appendBytes:&_flag length:1];
    
    return [NSData dataWithData:data];
}

@end
