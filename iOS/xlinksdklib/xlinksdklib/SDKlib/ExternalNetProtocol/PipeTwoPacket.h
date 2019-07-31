//
//  PipeTwoPacket.h
//  xlinksdklib
//
//  Created by xtmac02 on 15/3/5.
//  Copyright (c) 2015年 xtmac02. All rights reserved.
//

#import <Foundation/Foundation.h>

@interface PipeTwoPacket : NSObject

@property (assign, nonatomic) uint32_t  deviceID;
@property (assign, nonatomic) uint16_t  msgID;
@property (assign, nonatomic) uint8_t   flag;

@property (strong, nonatomic) NSData    *data;

-(instancetype)initWithData:(NSData *)data;

@end
