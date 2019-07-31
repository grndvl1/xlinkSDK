//
//  ExtFixHeader.h
//  XLinkSdk
//
//  Created by xtmac02 on 15/1/12.
//  Copyright (c) 2015年 xtmac02. All rights reserved.
//

#import <Foundation/Foundation.h>

@interface ExtFixHeader : NSObject

@property (assign, nonatomic) UInt8 version;
@property (assign, nonatomic) UInt8 headerInfo;
@property (strong, nonatomic) NSData *data;

-(instancetype)initWithVersion:(UInt8)version withHeaderInfo:(UInt8)headerInfo withData:(NSData *)data;

-(NSData *)getPacketData;

@end
