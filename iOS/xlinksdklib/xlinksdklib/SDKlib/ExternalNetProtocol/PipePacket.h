//
//  PipePacket.h
//  XLinkSdk
//
//  Created by xtmac02 on 15/1/6.
//  Copyright (c) 2015年 xtmac02. All rights reserved.
//

#import <Foundation/Foundation.h>
#import "ExtHeader.h"


@interface PipePacket : NSObject

@property (assign, nonatomic) UInt32 deviceID;
@property (assign, nonatomic) UInt16 msgID;
@property (assign, nonatomic) UInt8 flag;

@property (strong ,nonatomic) NSData *sendData;

-(instancetype)initWithDeviceID:(UInt32)deviceID withMessageID:(UInt16)msgID withFlag:(UInt8)flag withSendData:(NSData *)sendData;

-(instancetype)initWithData:(NSData *)data;

-(NSData *)getPacketData;

@end
