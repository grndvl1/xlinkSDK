//
//  ProbeHeaderPacket.h
//  XLinkSdk
//
//  Created by xtmac02 on 14/12/29.
//  Copyright (c) 2014年 xtmac02. All rights reserved.
//

#import <Foundation/Foundation.h>

@interface ProbeHeaderPacket : NSObject

@property (assign, nonatomic) int16_t   sessionID;
@property (assign, nonatomic) UInt8     flag;

-(instancetype)initWithSessionID:(int16_t)sid withFlag:(UInt8)flag;

-(NSData *)getPacketData;

@end
