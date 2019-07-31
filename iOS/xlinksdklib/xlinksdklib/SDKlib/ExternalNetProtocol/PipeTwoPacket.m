//
//  PipeTwoPacket.m
//  xlinksdklib
//
//  Created by xtmac02 on 15/3/5.
//  Copyright (c) 2015年 xtmac02. All rights reserved.
//

#import "PipeTwoPacket.h"

@implementation PipeTwoPacket

-(instancetype)initWithData:(NSData *)data{
    if (self = [super init]) {
        [data getBytes:&_deviceID range:NSMakeRange(0, 4)];
        _deviceID = htonl(_deviceID);
        
        [data getBytes:&_msgID range:NSMakeRange(4, 2)];
        _msgID = htonl(_msgID);
        
        [data getBytes:&_flag range:NSMakeRange(6, 1)];
        
        _data = [data subdataWithRange:NSMakeRange(7, data.length - 7)];
    }
    return self;
}

@end
