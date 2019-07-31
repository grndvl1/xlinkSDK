//
//  SetLocalDeviceNamePacket.h
//  xlinksdklib
//
//  Created by 黄 庆超 on 2016/11/20.
//  Copyright © 2016年 xtmac02. All rights reserved.
//

#import <Foundation/Foundation.h>

@interface SetLocalDeviceNamePacket : NSObject

@property (assign, nonatomic) uint16_t  sessionID;
@property (assign, nonatomic) uint16_t  msgID;
@property (nonatomic, strong) NSString  *name;

-(instancetype)initWithSessionID:(uint16_t)sessionID withName:(NSString *)name withMessageID:(uint16_t)msgID;

-(NSData *)getPacketData;

@end
